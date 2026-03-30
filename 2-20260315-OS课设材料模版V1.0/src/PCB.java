import java.util.ArrayList;
import java.util.List;

public class PCB extends Job {

    private int pid;
    private int pc;
    private int ir;
    private int state; // 0=READY, 1=RUNNING, 2=BLOCKED, 3=TERMINATED

    private int memorySize;
    private int baseAddress;

    private int queueLevel;
    private int remainingTimeSlice;
    private int createTime;
    private int endTime;
    private int totalRunTime;

    private int computeInstrCount;
    private int[] computeInstructionOffsets;

    private List<int[]> readyQueueHistory;
    private List<int[]> inputBlockHistory;
    private List<int[]> outputBlockHistory;
    private List<int[]> runHistory;

    private int savedIR;
    private int savedState;

    public PCB(int jobId, int inTime, int instructionCount, int pid) {
        super(jobId, inTime, instructionCount);
        this.pid = pid;
        this.pc = 0;
        this.ir = 0;
        this.state = 0;
        this.queueLevel = 1;
        this.remainingTimeSlice = 1;

        this.computeInstrCount = 0;
        this.computeInstructionOffsets = new int[0];
        this.memorySize = 0;
        this.baseAddress = -1;

        this.createTime = 0;
        this.endTime = -1;
        this.totalRunTime = 0;

        this.readyQueueHistory = new ArrayList<>();
        this.inputBlockHistory = new ArrayList<>();
        this.outputBlockHistory = new ArrayList<>();
        this.runHistory = new ArrayList<>();
    }

    public void calculateMemorySize() {
        List<Instruction> instructions = getInstructions();
        if (instructions == null) {
            computeInstrCount = 0;
            computeInstructionOffsets = new int[0];
            memorySize = 0;
            return;
        }

        computeInstructionOffsets = new int[instructions.size()];
        computeInstrCount = 0;
        int offset = 0;
        for (int i = 0; i < instructions.size(); i++) {
            Instruction instruction = instructions.get(i);
            if (instruction.getState() == 0) {
                computeInstructionOffsets[i] = offset;
                offset += 20;
                computeInstrCount++;
            } else {
                computeInstructionOffsets[i] = -1;
            }
        }

        memorySize = offset;
        if (memorySize == 0) {
            memorySize = 100;
        }
    }

    public int getPid() {
        return pid;
    }

    public int getPc() {
        return pc;
    }

    public void setPc(int pc) {
        this.pc = pc;
    }

    public int getIr() {
        return ir;
    }

    public void setIr(int ir) {
        this.ir = ir;
    }

    public int getMemorySize() {
        return memorySize;
    }

    public void setMemorySize(int memorySize) {
        this.memorySize = memorySize;
    }

    public void setBaseAddress(int baseAddress) {
        this.baseAddress = baseAddress;
    }

    public int getBaseAddress() {
        return baseAddress;
    }

    public void setState(int state) {
        this.state = state;
    }

    public int getState() {
        return state;
    }

    public int getQueueLevel() {
        return queueLevel;
    }

    public void setQueueLevel(int level) {
        this.queueLevel = level;
    }

    public int getRemainingTimeSlice() {
        return remainingTimeSlice;
    }

    public void setRemainingTimeSlice(int ts) {
        this.remainingTimeSlice = ts;
    }

    public int getCreateTime() {
        return createTime;
    }

    public void setCreateTime(int t) {
        this.createTime = t;
    }

    public int getEndTime() {
        return endTime;
    }

    public void setEndTime(int t) {
        this.endTime = t;
    }

    public int getTotalRunTime() {
        return totalRunTime;
    }

    public void addRunTime(int t) {
        this.totalRunTime += t;
    }

    public int getComputeInstrCount() {
        return computeInstrCount;
    }

    public Instruction getCurrentInstruction() {
        if (getInstructions() != null && pc < getInstructions().size()) {
            return getInstructions().get(pc);
        }
        return null;
    }

    public int getRemainingInstructions() {
        if (getInstructions() == null) {
            return 0;
        }
        return getInstructions().size() - pc;
    }

    public boolean isFinished() {
        return getInstructions() != null && pc >= getInstructions().size();
    }

    public void addReadyRecord(int time, int level) {
        readyQueueHistory.add(new int[] { time, level });
    }

    public void addInputBlockRecord(int enterTime) {
        inputBlockHistory.add(new int[] { enterTime, -1 });
    }

    public void updateLastInputBlockWakeTime(int wakeTime) {
        if (!inputBlockHistory.isEmpty()) {
            inputBlockHistory.get(inputBlockHistory.size() - 1)[1] = wakeTime;
        }
    }

    public void addOutputBlockRecord(int enterTime) {
        outputBlockHistory.add(new int[] { enterTime, -1 });
    }

    public void updateLastOutputBlockWakeTime(int wakeTime) {
        if (!outputBlockHistory.isEmpty()) {
            outputBlockHistory.get(outputBlockHistory.size() - 1)[1] = wakeTime;
        }
    }

    public void addRunRecord(int startTime, int duration) {
        runHistory.add(new int[] { startTime, duration });
    }

    public List<int[]> getReadyQueueHistory() {
        return readyQueueHistory;
    }

    public List<int[]> getInputBlockHistory() {
        return inputBlockHistory;
    }

    public List<int[]> getOutputBlockHistory() {
        return outputBlockHistory;
    }

    public List<int[]> getRunHistory() {
        return runHistory;
    }

    public void saveContext() {
        savedIR = ir;
        savedState = state;
    }

    public void restoreContext() {
        ir = savedIR;
    }

    public int translateAddress(int logicalAddr) {
        List<Instruction> instructions = getInstructions();
        if (baseAddress < 0 || instructions == null) {
            return -1;
        }

        int instructionIndex = logicalAddr - 1;
        if (instructionIndex < 0 || instructionIndex >= instructions.size()) {
            OSKernel.lastMmuLog = "进程" + pid + " 的指令" + logicalAddr + " 超出地址变换范围";
            return -1;
        }

        if (computeInstructionOffsets == null || computeInstructionOffsets.length != instructions.size()) {
            calculateMemorySize();
        }

        int offset = computeInstructionOffsets[instructionIndex];
        if (offset < 0) {
            OSKernel.lastMmuLog = "进程" + pid + " 的指令" + logicalAddr + " 为I/O系统调用，不占用用户区地址";
            return -1;
        }

        int physicalAddress = baseAddress + offset;
        if (physicalAddress >= baseAddress + memorySize) {
            OSKernel.lastMmuLog = "进程" + pid + " 的指令" + logicalAddr + " 地址变换越界";
            return -1;
        }

        OSKernel.lastMmuLog = "进程" + pid + " 的计算指令" + logicalAddr + ": 逻辑偏移 " + offset
                + " + 基址 " + baseAddress + " -> 物理地址 " + physicalAddress;
        return physicalAddress;
    }

    public String getStateString() {
        switch (state) {
            case 0:
                return "就绪";
            case 1:
                return "运行";
            case 2:
                return "阻塞";
            case 3:
                return "终止";
            default:
                return "未知";
        }
    }
}
