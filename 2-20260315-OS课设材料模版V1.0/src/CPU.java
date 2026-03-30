import java.util.HashMap;
import java.util.Map;

/**
 * CPU仿真类（单例模式）
 * 包含PC、IR、PSW寄存器以及现场保护/恢复操作
 */
public class CPU {
    private int pc; // 程序计数器
    private int ir; // 指令寄存器
    private int psw; // 程序状态字: 0=用户态, 1=核心态
    private Map<String, Integer> registerBackup; // 寄存器备份
    private static CPU instance = null; // 单例模式实例
    public static PCB currentProcess; // 当前正在执行的进程
    public static int instructionPointer; // 当前进程的指令指针

    private CPU() {
        this.pc = 0;
        this.ir = 0;
        this.psw = 0;
        this.registerBackup = new HashMap<>();
        currentProcess = null;
        instructionPointer = 0;
    }

    public static CPU getInstance() {
        if (instance == null) {
            instance = new CPU();
        }
        return instance;
    }

    /**
     * CPU现场保护：将CPU寄存器状态同步并保存到PCB
     */
    private void CPU_PRO() {
        if (currentProcess != null) {
            currentProcess.setPc(pc);
            currentProcess.setIr(ir);
            currentProcess.saveContext();
            
            registerBackup.put("PC", pc);
            registerBackup.put("IR", ir);
            registerBackup.put("PSW", psw);
        }
    }

    /**
     * CPU现场恢复：从PCB读取寄存器状态（不覆盖PCB的PC）
     */
    private void CPU_REC() {
        if (currentProcess != null) {
            pc = currentProcess.getPc();
            ir = currentProcess.getIr();
        }
    }

    /**
     * 切换运行进程
     * @param newProcess 新进程，null表示CPU空闲
     */
    public void switchProcess(PCB newProcess) {
        if (currentProcess != null) {
            CPU_PRO(); // 保护现场
        }
        currentProcess = newProcess;
        if (newProcess != null) {
            CPU_REC(); // 恢复现场
            instructionPointer = pc;
            System.out.println("  [switchProcess] 切换到进程" + newProcess.getPid() + " PC=" + pc + " IR=" + ir);
        } else {
            pc = 0;
            ir = 0;
            instructionPointer = 0;
        }
    }

    /**
     * 执行当前进程的一条指令
     * @return 指令类型: 0=计算, 1=键盘输入, 2=屏幕输出, -1=无指令
     */
    public int executeInstruction() {
        if (currentProcess == null) return -1;

        Instruction instr = currentProcess.getCurrentInstruction();
        if (instr == null) return -1;

        // 设置IR为当前指令编号
        ir = instr.getId();
        currentProcess.setIr(ir);

        int instrType = instr.getState();

        if (instrType == 1 || instrType == 2) {
            // I/O指令：模式切换到核心态
            psw = 1; // 核心态
        } else {
            psw = 0; // 用户态
        }

        // 不在这里推进PC，由调度器统一推进
        return instrType;
    }

    /**
     * 获取当前指令的物理地址
     */
    public int getCurrentPhysicalAddress() {
        if (currentProcess == null) return -1;
        return currentProcess.translateAddress(ir);
    }

    public int getPc() { return pc; }
    public int getIr() { return ir; }
    public int getPsw() { return psw; }
    public PCB getCurrentProcess() { return currentProcess; }

    /**
     * 重置CPU状态
     */
    public void reset() {
        pc = 0;
        ir = 0;
        psw = 0;
        currentProcess = null;
        instructionPointer = 0;
        registerBackup.clear();
    }
}
