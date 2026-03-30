import javax.swing.*;
import javax.swing.table.*;
import java.awt.*;
import java.awt.event.*;
import java.io.*;
import java.util.*;
import java.util.List;

/**
 * 主界面类 - Swing GUI
 * 4个按钮(执行/暂停/保存/实时) + 6个区域
 * 时钟显示区、作业请求区、用户内存区、进程就绪区、进程运行区、进程阻塞区
 */
public class MainGUI extends JFrame {

    // 按钮
    private JButton btnExecute, btnPause, btnSave, btnRealtime;

    // 时钟和MMU显示
    private JLabel clockLabel;
    private JLabel mmuLabel;

    // 表格模型
    private DefaultTableModel jobTableModel;        // 作业请求区
    private DefaultTableModel ready1TableModel;     // 一级就绪队列
    private DefaultTableModel ready2TableModel;     // 二级就绪队列
    private DefaultTableModel runTableModel;        // 进程运行区
    private DefaultTableModel inputBlockTableModel; // 输入阻塞区
    private DefaultTableModel outputBlockTableModel;// 输出阻塞区

    // 内存面板
    private MemoryPanel memoryPanel;

    // 刷新定时器
    private javax.swing.Timer refreshTimer;

    // 实时作业计数
    private int realtimeJobCounter = 100;

    public MainGUI() {
        setTitle("操作系统仿真 - B级 (二级反馈队列)");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1400, 900);
        setLocationRelativeTo(null);
        setLayout(new BorderLayout());

        // ===== 顶部按钮栏 =====
        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 5));
        buttonPanel.setBackground(new Color(50, 50, 50));
        btnExecute = createButton("执行", new Color(46, 204, 113));
        btnPause = createButton("暂停", new Color(241, 196, 15));
        btnSave = createButton("保存", new Color(52, 152, 219));
        btnRealtime = createButton("实时", new Color(231, 76, 60));
        btnPause.setEnabled(false);
        btnSave.setEnabled(false);
        btnRealtime.setEnabled(false);
        buttonPanel.add(btnExecute);
        buttonPanel.add(btnPause);
        buttonPanel.add(btnSave);
        buttonPanel.add(btnRealtime);
        add(buttonPanel, BorderLayout.NORTH);

        // ===== 主内容区 =====
        JPanel mainPanel = new JPanel();
        mainPanel.setLayout(new BoxLayout(mainPanel, BoxLayout.Y_AXIS));
        mainPanel.setBackground(new Color(30, 30, 30));

        // 1. 时钟显示区
        clockLabel = new JLabel("时钟: 0 秒", SwingConstants.LEFT);
        clockLabel.setFont(new Font("微软雅黑", Font.BOLD, 24));
        clockLabel.setForeground(Color.WHITE);
        clockLabel.setBackground(Color.BLACK);
        clockLabel.setOpaque(true);
        clockLabel.setBorder(BorderFactory.createEmptyBorder(8, 15, 8, 15));
        JPanel clockPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 15, 5));
        clockPanel.setBackground(Color.BLACK);
        clockPanel.add(clockLabel);
        
        mmuLabel = new JLabel("MMU状态: 等待运行...", SwingConstants.LEFT);
        mmuLabel.setFont(new Font("微软雅黑", Font.BOLD, 14));
        mmuLabel.setForeground(new Color(52, 152, 219));
        clockPanel.add(mmuLabel);

        clockPanel.setMaximumSize(new Dimension(Integer.MAX_VALUE, 50));
        mainPanel.add(clockPanel);

        // 2. 作业请求区
        mainPanel.add(createSectionLabel("作业请求区（后备队列）"));
        jobTableModel = new DefaultTableModel(
                new String[]{"请求时间", "作业ID", "优先级", "指令数量", "所需内存(B)", "状态"}, 0) {
            public boolean isCellEditable(int r, int c) { return false; }
        };
        JTable jobTable = createStyledTable(jobTableModel);
        jobTable.setDefaultRenderer(Object.class, new HighlightRenderer("job"));
        JScrollPane jobScroll = new JScrollPane(jobTable);
        jobScroll.setPreferredSize(new Dimension(0, 100));
        jobScroll.setMaximumSize(new Dimension(Integer.MAX_VALUE, 120));
        mainPanel.add(jobScroll);

        // 3. 用户内存区
        mainPanel.add(createSectionLabel("用户内存区（5000B = 50块×100B, 位示图5行×10列）"));
        memoryPanel = new MemoryPanel();
        memoryPanel.setMaximumSize(new Dimension(Integer.MAX_VALUE, 140));
        memoryPanel.setPreferredSize(new Dimension(0, 140));
        mainPanel.add(memoryPanel);

        // 4. 进程就绪区
        mainPanel.add(createSectionLabel("进程就绪区"));
        JPanel readyPanel = new JPanel(new GridLayout(1, 2, 5, 0));
        readyPanel.setBackground(new Color(30, 30, 30));
        readyPanel.setMaximumSize(new Dimension(Integer.MAX_VALUE, 130));

        // 一级就绪队列
        ready1TableModel = new DefaultTableModel(
                new String[]{"时间", "作业ID", "进程ID", "待执行指令数", "状态"}, 0) {
            public boolean isCellEditable(int r, int c) { return false; }
        };
        JTable ready1Table = createStyledTable(ready1TableModel);
        JScrollPane ready1Scroll = new JScrollPane(ready1Table);
        ready1Scroll.setBorder(BorderFactory.createTitledBorder(
                BorderFactory.createLineBorder(new Color(46, 204, 113)), "一级就绪队列(时间片=1s)",
                0, 0, null, new Color(46, 204, 113)));

        // 二级就绪队列
        ready2TableModel = new DefaultTableModel(
                new String[]{"时间", "作业ID", "进程ID", "待执行指令数", "状态"}, 0) {
            public boolean isCellEditable(int r, int c) { return false; }
        };
        JTable ready2Table = createStyledTable(ready2TableModel);
        JScrollPane ready2Scroll = new JScrollPane(ready2Table);
        ready2Scroll.setBorder(BorderFactory.createTitledBorder(
                BorderFactory.createLineBorder(new Color(241, 196, 15)), "二级就绪队列(时间片=2s)",
                0, 0, null, new Color(241, 196, 15)));

        readyPanel.add(ready1Scroll);
        readyPanel.add(ready2Scroll);
        mainPanel.add(readyPanel);

        // 5. 进程运行区
        mainPanel.add(createSectionLabel("进程运行区"));
        runTableModel = new DefaultTableModel(
                new String[]{"时间", "作业ID", "进程ID", "指令编号", "指令类型", "物理地址", "数据大小"}, 0) {
            public boolean isCellEditable(int r, int c) { return false; }
        };
        JTable runTable = createStyledTable(runTableModel);
        runTable.setDefaultRenderer(Object.class, new HighlightRenderer("run")); // 高亮最后一行
        JScrollPane runScroll = new JScrollPane(runTable);
        runScroll.setPreferredSize(new Dimension(0, 110));
        runScroll.setMaximumSize(new Dimension(Integer.MAX_VALUE, 130));
        mainPanel.add(runScroll);

        // 6. 进程阻塞区
        mainPanel.add(createSectionLabel("进程阻塞区"));
        JPanel blockPanel = new JPanel(new GridLayout(1, 2, 5, 0));
        blockPanel.setBackground(new Color(30, 30, 30));
        blockPanel.setMaximumSize(new Dimension(Integer.MAX_VALUE, 130));

        // 输入阻塞区
        inputBlockTableModel = new DefaultTableModel(
                new String[]{"时间", "作业ID", "进程ID", "待执行指令数", "操作"}, 0) {
            public boolean isCellEditable(int r, int c) { return false; }
        };
        JTable inputBlockTable = createStyledTable(inputBlockTableModel);
        inputBlockTable.setDefaultRenderer(Object.class, new HighlightRenderer("block"));
        JScrollPane inputBlockScroll = new JScrollPane(inputBlockTable);
        inputBlockScroll.setBorder(BorderFactory.createTitledBorder(
                BorderFactory.createLineBorder(new Color(231, 76, 60)), "输入阻塞区(键盘输入)",
                0, 0, null, new Color(231, 76, 60)));

        // 输出阻塞区
        outputBlockTableModel = new DefaultTableModel(
                new String[]{"时间", "作业ID", "进程ID", "待执行指令数", "操作"}, 0) {
            public boolean isCellEditable(int r, int c) { return false; }
        };
        JTable outputBlockTable = createStyledTable(outputBlockTableModel);
        outputBlockTable.setDefaultRenderer(Object.class, new HighlightRenderer("block"));
        JScrollPane outputBlockScroll = new JScrollPane(outputBlockTable);
        outputBlockScroll.setBorder(BorderFactory.createTitledBorder(
                BorderFactory.createLineBorder(new Color(155, 89, 182)), "输出阻塞区(屏幕显示)",
                0, 0, null, new Color(155, 89, 182)));

        blockPanel.add(inputBlockScroll);
        blockPanel.add(outputBlockScroll);
        mainPanel.add(blockPanel);

        JScrollPane mainScroll = new JScrollPane(mainPanel);
        mainScroll.getVerticalScrollBar().setUnitIncrement(16);
        add(mainScroll, BorderLayout.CENTER);

        // ===== 按钮事件 =====
        setupButtonActions();

        // ===== 刷新定时器 =====
        refreshTimer = new javax.swing.Timer(200, e -> refreshUI());

        // 应用高亮渲染器
        HighlightRenderer readyRenderer = new HighlightRenderer("ready");
        ready1Table.setDefaultRenderer(Object.class, readyRenderer);
        ready2Table.setDefaultRenderer(Object.class, readyRenderer);

        setVisible(true);
    }

    /**
     * 自定义表格高亮渲染器
     */
    class HighlightRenderer extends DefaultTableCellRenderer {
        private String mode;
        public HighlightRenderer(String mode) {
            this.mode = mode;
        }

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value,
                boolean isSelected, boolean hasFocus, int row, int column) {
            Component c = super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);

            Color background = table.getBackground();
            Color foreground = table.getForeground();

            if ("run".equals(mode)) {
                if (row == table.getRowCount() - 1) {
                    background = new Color(46, 204, 113);
                    foreground = Color.BLACK;
                }
            } else if ("ready".equals(mode)) {
                String status = String.valueOf(table.getModel().getValueAt(row, table.getColumnCount() - 1));
                if ("★就绪".equals(status)) {
                    background = new Color(46, 204, 113);
                    foreground = Color.BLACK;
                }
            } else if ("job".equals(mode)) {
                String status = String.valueOf(table.getModel().getValueAt(row, table.getColumnCount() - 1));
                if ("★队首".equals(status)) {
                    background = new Color(241, 196, 15);
                    foreground = Color.BLACK;
                }
            } else if ("block".equals(mode)) {
                String action = String.valueOf(table.getModel().getValueAt(row, table.getColumnCount() - 1));
                if ("唤醒".equals(action)) {
                    background = new Color(52, 152, 219);
                    foreground = Color.WHITE;
                } else if ("阻塞".equals(action)) {
                    background = Color.BLACK;
                    foreground = Color.WHITE;
                }
            }

            c.setBackground(background);
            c.setForeground(foreground);

            if (isSelected) {
                c.setBackground(table.getSelectionBackground());
                c.setForeground(table.getSelectionForeground());
            }

            return c;
        }
    }

    /**
     * 创建样式按钮
     */
    private JButton createButton(String text, Color color) {
        JButton btn = new JButton(text);
        btn.setBackground(color);
        btn.setForeground(Color.WHITE);
        btn.setFont(new Font("微软雅黑", Font.BOLD, 14));
        btn.setFocusPainted(false);
        btn.setBorderPainted(false);
        btn.setPreferredSize(new Dimension(100, 35));
        btn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        return btn;
    }

    /**
     * 创建区域标题
     */
    private JLabel createSectionLabel(String text) {
        JLabel label = new JLabel("  " + text);
        label.setFont(new Font("微软雅黑", Font.BOLD, 13));
        label.setForeground(new Color(200, 200, 200));
        label.setMaximumSize(new Dimension(Integer.MAX_VALUE, 22));
        return label;
    }

    /**
     * 创建风格统一的表格
     */
    private JTable createStyledTable(DefaultTableModel model) {
        JTable table = new JTable(model);
        table.setBackground(new Color(40, 40, 40));
        table.setForeground(Color.WHITE);
        table.setGridColor(new Color(60, 60, 60));
        table.setFont(new Font("微软雅黑", Font.PLAIN, 12));
        table.setRowHeight(20);
        table.setSelectionBackground(new Color(70, 130, 180));
        
        // 自定义表头渲染器，避免 Windows LookAndFeel 覆盖背景色导致白字看不清
        DefaultTableCellRenderer headerRenderer = new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable table, Object value,
                    boolean isSelected, boolean hasFocus, int row, int column) {
                JLabel c = (JLabel) super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
                c.setBackground(new Color(60, 60, 60));
                c.setForeground(Color.WHITE);
                c.setFont(new Font("微软雅黑", Font.BOLD, 12));
                c.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 1, new Color(40, 40, 40)));
                c.setHorizontalAlignment(SwingConstants.CENTER);
                return c;
            }
        };
        table.getTableHeader().setDefaultRenderer(headerRenderer);
        table.setAutoResizeMode(JTable.AUTO_RESIZE_ALL_COLUMNS);
        return table;
    }

    /**
     * 设置按钮事件
     */
    private void setupButtonActions() {
        // 执行按钮
        btnExecute.addActionListener(e -> {
            if (!SyncManager.running) {
                startSimulation();
                btnExecute.setEnabled(false);
                btnPause.setEnabled(true);
                btnSave.setEnabled(true);
                btnRealtime.setEnabled(true);
            }
        });

        // 暂停按钮
        btnPause.addActionListener(e -> {
            if (SyncManager.paused) {
                SyncManager.resumeAll();
                btnPause.setText("暂停");
                btnPause.setBackground(new Color(241, 196, 15));
            } else {
                SyncManager.paused = true;
                btnPause.setText("继续");
                btnPause.setBackground(new Color(46, 204, 113));
            }
        });

        // 保存按钮
        btnSave.addActionListener(e -> saveResults());

        // 实时按钮
        btnRealtime.addActionListener(e -> generateRealtimeJob());
    }

    /**
     * 启动仿真
     */
    private void startSimulation() {
        // 重置状态
        OSKernel.reset();
        SyncManager.reset();
        ClockAndJobSchedulingThread.resetClock();

        // 加载作业
        String jobsFilePath = "input2/jobs-input.txt";
        String instructionsFolderPath = "input2/";
        try {
            List<Job> jobs = JobandInstructionLoader.loadAllJobsAndInstructions(jobsFilePath, instructionsFolderPath);
            OSKernel.allJobs = jobs;
            System.out.println("加载了 " + jobs.size() + " 个作业");
        } catch (IOException ex) {
            JOptionPane.showMessageDialog(this, "加载作业失败: " + ex.getMessage());
            return;
        }

        SyncManager.running = true;

        // 启动I/O线程
        new InputBlockThread().start();
        new OutputBlockThread().start();

        // 启动进程调度线程
        Thread pst = new ProcessSchedulingHandlerThread();
        pst.start();

        // 等待进程调度线程就绪
        SyncManager.pstlock.lock();
        try {
            while (!SyncManager.processThreadReady) {
                SyncManager.pstCondition.await();
            }
        } catch (InterruptedException ex) {
            ex.printStackTrace();
        } finally {
            SyncManager.pstlock.unlock();
        }

        // 启动时钟作业调度线程
        Thread cjt = new ClockAndJobSchedulingThread();
        cjt.start();

        // 启动UI刷新
        refreshTimer.start();
    }

    /**
     * 刷新界面
     */
    private void refreshUI() {
        clockLabel.setText("时钟: " + ClockAndJobSchedulingThread.getCurrentTime() + " 秒");
        mmuLabel.setText("MMU状态: " + OSKernel.lastMmuLog);

        synchronized (OSKernel.scheduleLock) {
            jobTableModel.setRowCount(0);
            Job backupHead = OSKernel.backupQueue.peek();
            for (Job job : OSKernel.allJobs) {
                String status = "未到达";
                if (job.isAdmitted()) {
                    boolean inBackup = false;
                    for (Job bj : OSKernel.backupQueue) {
                        if (bj.getJobId() == job.getJobId()) {
                            inBackup = true;
                            break;
                        }
                    }
                    if (inBackup) {
                        status = (backupHead != null && backupHead.getJobId() == job.getJobId())
                                ? "★队首" : "后备队列";
                    } else {
                        status = "已调度";
                    }
                } else if (job.getInTime() <= ClockAndJobSchedulingThread.getCurrentTime()) {
                    status = "等待检查";
                }
                jobTableModel.addRow(new Object[] {
                    job.getInTime(), job.getJobId(), job.getPriority(),
                    job.getInstructionCount(), job.getMemoryRequired(), status
                });
            }

            ready1TableModel.setRowCount(0);
            for (String[] record : OSKernel.readyQueue1History) {
                boolean isCurrent = false;
                for (PCB pcb : OSKernel.readyQueue1) {
                    if (String.valueOf(pcb.getPid()).equals(record[2]) && pcb.getState() == 0) {
                        isCurrent = true;
                        break;
                    }
                }
                ready1TableModel.addRow(new Object[] {
                    record[0], record[1], record[2], record[3],
                    isCurrent ? "★就绪" : "历史"
                });
            }

            ready2TableModel.setRowCount(0);
            for (String[] record : OSKernel.readyQueue2History) {
                boolean isCurrent = false;
                for (PCB pcb : OSKernel.readyQueue2) {
                    if (String.valueOf(pcb.getPid()).equals(record[2]) && pcb.getState() == 0) {
                        isCurrent = true;
                        break;
                    }
                }
                ready2TableModel.addRow(new Object[] {
                    record[0], record[1], record[2], record[3],
                    isCurrent ? "★就绪" : "历史"
                });
            }

            runTableModel.setRowCount(0);
            for (String[] record : OSKernel.runHistory) {
                runTableModel.addRow(record);
            }

            inputBlockTableModel.setRowCount(0);
            for (String[] record : OSKernel.inputBlockHistory) {
                inputBlockTableModel.addRow(record);
            }

            outputBlockTableModel.setRowCount(0);
            for (String[] record : OSKernel.outputBlockHistory) {
                outputBlockTableModel.addRow(record);
            }
        }

        memoryPanel.repaint();

        if (SyncManager.systemFinished) {
            refreshTimer.stop();
            btnPause.setEnabled(false);
            btnRealtime.setEnabled(false);
            JOptionPane.showMessageDialog(this,
                    "所有作业和进程执行完毕！总时间: " + ClockAndJobSchedulingThread.getCurrentTime() + "秒",
                    "仿真完成", JOptionPane.INFORMATION_MESSAGE);
        }
    }

    /**
     * 保存结果到output文件夹
     */
    private void saveResults() {
        int totalTime = ClockAndJobSchedulingThread.getCurrentTime();
        String fileName = "output/ProcessResults-" + totalTime + "-B.txt";
        // 添加阻塞队列统计和进程最终统计
        synchronized (OSKernel.scheduleLock) {
            StringBuilder inputStat = new StringBuilder();
            StringBuilder outputStat = new StringBuilder();
            for (PCB pcb : OSKernel.allProcesses) {
                // 如果未添加终端统计，补上
                boolean hasStat = false;
                for (String stat : OSKernel.eventLog.getStatistics()) {
                    if (stat.contains("[进程" + pcb.getPid() + ":")) {
                        hasStat = true;
                        break;
                    }
                }
                if (!hasStat && pcb.getState() == 3) {
                    OSKernel.eventLog.addProcessStatistic(pcb.getEndTime(), pcb.getPid(), 
                            pcb.getInTime(), pcb.getCreateTime(), pcb.getTotalRunTime());
                }

                for (int[] record : pcb.getInputBlockHistory()) {
                    if (inputStat.length() > 0) inputStat.append(",");
                    inputStat.append("进程").append(pcb.getPid()).append("/")
                            .append(record[0]).append("/").append(record[1]);
                }
                for (int[] record : pcb.getOutputBlockHistory()) {
                    if (outputStat.length() > 0) outputStat.append(",");
                    outputStat.append("进程").append(pcb.getPid()).append("/")
                            .append(record[0]).append("/").append(record[1]);
                }
            }
            if (inputStat.length() > 0)
                OSKernel.eventLog.addBlockQueueStat("A:[阻塞队列1,键盘输入]", inputStat.toString());
            if (outputStat.length() > 0)
                OSKernel.eventLog.addBlockQueueStat("B:[阻塞队列2,屏幕显示]", outputStat.toString());
        }
        OSKernel.eventLog.saveToFile(fileName);
        JOptionPane.showMessageDialog(this, "结果已保存到 " + fileName);
    }

    /**
     * 生成实时作业
     * 20条指令: 15条计算(type=0) + 3条键盘输入(type=1) + 2条屏幕输出(type=2)
     */
    private void generateRealtimeJob() {
        int currentTime = ClockAndJobSchedulingThread.getCurrentTime();
        realtimeJobCounter++;
        int jobId = realtimeJobCounter;

        // 生成20条指令: 合理顺序
        List<Instruction> instructions = new ArrayList<>();
        // 指令顺序: 计算→输入→计算→计算→输入→计算→...→输出→计算→输出→计算
        int[] order = {0, 0, 0, 1, 0, 0, 0, 1, 0, 0, 0, 1, 0, 0, 2, 0, 0, 0, 2, 0};
        for (int i = 0; i < 20; i++) {
            instructions.add(new Instruction(i + 1, order[i]));
        }

        Job job = new Job(jobId, currentTime, 20);
        job.setInstructions(instructions);
        job.setPriority(0);

        synchronized (OSKernel.scheduleLock) {
            OSKernel.allJobs.add(job);
            job.setAdmitted(false); // 让作业调度线程在下次检查时处理
        }

        // 保存实时作业到output
        String fileName = "output/" + currentTime + ".txt";
        try (PrintWriter writer = new PrintWriter(new FileWriter(fileName))) {
            for (Instruction instr : instructions) {
                writer.println(instr.getId() + "," + instr.getState());
            }
            System.out.println("实时作业已保存: " + fileName);
        } catch (IOException ex) {
            ex.printStackTrace();
        }

        OSKernel.eventLog.logNewJob(currentTime, jobId, currentTime, 20);
        JOptionPane.showMessageDialog(this,
                "实时作业 " + jobId + " 已生成(20条指令)，保存到 " + fileName);
    }

    /**
     * 内存位示图绘制面板
     */
    class MemoryPanel extends JPanel {
        public MemoryPanel() {
            setBackground(new Color(30, 30, 30));
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g;
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            int[][] bitmap;
            synchronized (OSKernel.scheduleLock) {
                bitmap = OSKernel.memory.getBitmap();
            }

            int cellW = 80;
            int cellH = 22;
            int startX = 20;
            int startY = 5;

            // 绘制标题
            g2.setColor(new Color(200, 200, 200));
            g2.setFont(new Font("微软雅黑", Font.PLAIN, 11));

            for (int row = 0; row < Memory.ROWS; row++) {
                for (int col = 0; col < Memory.COLS; col++) {
                    int x = startX + col * (cellW + 2);
                    int y = startY + row * (cellH + 2);
                    int jobId = bitmap[row][col];

                    if (jobId == 0) {
                        g2.setColor(Color.WHITE);
                    } else {
                        // 根据作业ID生成颜色
                        g2.setColor(getJobColor(jobId));
                    }
                    g2.fillRect(x, y, cellW, cellH);

                    // 边框
                    g2.setColor(new Color(80, 80, 80));
                    g2.drawRect(x, y, cellW, cellH);

                    // 显示块号和作业ID
                    int blockNum = row * Memory.COLS + col;
                    g2.setColor(jobId == 0 ? Color.GRAY : Color.WHITE);
                    g2.setFont(new Font("微软雅黑", Font.PLAIN, 10));
                    String text = jobId == 0 ? String.valueOf(blockNum) : "J" + jobId + "(" + blockNum + ")";
                    g2.drawString(text, x + 3, y + 15);
                }
            }

            // 内存统计
            g2.setColor(new Color(200, 200, 200));
            g2.setFont(new Font("微软雅黑", Font.PLAIN, 12));
            synchronized (OSKernel.scheduleLock) {
                g2.drawString("已用: " + OSKernel.memory.getUsedMemory() + "B / "
                        + Memory.TOTAL_MEMORY + "B  空闲: " + OSKernel.memory.getFreeMemory() + "B",
                        startX, startY + Memory.ROWS * (cellH + 2) + 15);
            }
        }

        /**
         * 根据作业ID生成非白色的颜色
         */
        private Color getJobColor(int jobId) {
            Random rng = new Random(jobId * 1000 + 7);
            int r = 60 + rng.nextInt(150);
            int g = 60 + rng.nextInt(150);
            int b = 60 + rng.nextInt(150);
            return new Color(r, g, b);
        }
    }
}
