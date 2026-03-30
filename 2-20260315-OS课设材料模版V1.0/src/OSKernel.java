import java.util.Queue;
import java.util.LinkedList;
import java.util.List;
import java.util.ArrayList;

/**
 * 操作系统内核类
 * 管理后备队列、二级就绪队列、阻塞队列、内存、外设、事件日志
 */
public class OSKernel {

    // 同步锁对象，保护所有共享数据
    public static final Object scheduleLock = new Object();

    // 后备队列（等待进入系统的作业）
    public static Queue<Job> backupQueue = new LinkedList<>();

    // 二级就绪队列
    public static LinkedList<PCB> readyQueue1 = new LinkedList<>(); // 一级就绪队列(时间片=1s)
    public static LinkedList<PCB> readyQueue2 = new LinkedList<>(); // 二级就绪队列(时间片=2s)

    // 阻塞队列
    public static LinkedList<PCB> inputBlockQueue = new LinkedList<>();  // 键盘输入阻塞队列
    public static LinkedList<PCB> outputBlockQueue = new LinkedList<>(); // 屏幕显示输出阻塞队列

    // 内存管理 (5000B)
    public static Memory memory = new Memory(5000);

    // 外部设备: A=键盘输入(1台), B=屏幕显示输出(1台)
    public static int deviceA = 1; // 可用键盘输入设备数
    public static int deviceB = 1; // 可用屏幕显示输出设备数

    // CPU
    public static CPU cpu = CPU.getInstance();

    // 当前运行的进程
    public static PCB runningProcess = null;

    // 最新MMU变换日志
    public static volatile String lastMmuLog = "等待进程运行...";

    // 进程ID计数器
    public static int processIdCounter = 0;

    // 所有预加载的作业列表（从文件读取）
    public static List<Job> allJobs = new ArrayList<>();

    // 所有已创建的PCB列表（含历史，供GUI显示）
    public static List<PCB> allProcesses = new ArrayList<>();

    // 事件日志
    public static EventLog eventLog = new EventLog();

    // 系统空白PCB表（最大12个并发进程）
    public static final int MAX_CONCURRENT_PROCESSES = 12;

    // 就绪队列历史记录（供GUI显示，包含历史信息）
    public static List<String[]> readyQueue1History = new ArrayList<>();
    public static List<String[]> readyQueue2History = new ArrayList<>();
    public static List<String[]> runHistory = new ArrayList<>();
    public static List<String[]> inputBlockHistory = new ArrayList<>();
    public static List<String[]> outputBlockHistory = new ArrayList<>();

    /**
     * 获取当前活跃进程数
     */
    public static int getActiveProcessCount() {
        int count = 0;
        for (PCB pcb : allProcesses) {
            if (pcb.getState() != 3) count++; // 非终止
        }
        return count;
    }

    /**
     * 重置所有内核状态
     */
    public static void reset() {
        synchronized (scheduleLock) {
            backupQueue.clear();
            readyQueue1.clear();
            readyQueue2.clear();
            inputBlockQueue.clear();
            outputBlockQueue.clear();
            memory = new Memory(5000);
            deviceA = 1;
            deviceB = 1;
            runningProcess = null;
            lastMmuLog = "等待进程运行...";
            processIdCounter = 0;
            allProcesses.clear();
            eventLog.clear();
            readyQueue1History.clear();
            readyQueue2History.clear();
            runHistory.clear();
            inputBlockHistory.clear();
            outputBlockHistory.clear();
            cpu.reset();
        }
    }
}
