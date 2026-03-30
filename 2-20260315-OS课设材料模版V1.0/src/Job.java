import java.util.List;

/**
 * 作业类，表示用户提交的一个作业
 * 包含作业ID、到达时间、优先级、指令列表等信息
 */
public class Job {
    private int jobId;               // 作业的唯一标识符
    private int inTime;              // 作业进入系统的时间（秒）
    private int instructionCount;    // 作业包含的指令数量
    private int priority;            // 优先级，数字越大优先权越小；二级反馈队列时Priority=0
    private List<Instruction> instructions; // 与作业关联的指令列表
    private boolean admitted;        // 是否已被调度进入系统

    public Job(int jobId, int inTime, int instructionCount) {
        this.jobId = jobId;
        this.inTime = inTime;
        this.instructionCount = instructionCount;
        this.priority = 0;
        this.admitted = false;
    }

    public int getJobId() {
        return jobId;
    }

    public int getInTime() {
        return inTime;
    }

    public int getInstructionCount() {
        return instructionCount;
    }

    public void setInstructionCount(int count) {
        this.instructionCount = count;
    }

    public void decInstructionCount() {
        this.instructionCount--;
    }

    public int getPriority() {
        return priority;
    }

    public void setPriority(int priority) {
        this.priority = priority;
    }

    public List<Instruction> getInstructions() {
        return instructions;
    }

    public void setInstructions(List<Instruction> instructions) {
        this.instructions = instructions;
        this.instructionCount = instructions.size();
    }

    public boolean isAdmitted() {
        return admitted;
    }

    public void setAdmitted(boolean admitted) {
        this.admitted = admitted;
    }

    /**
     * 计算该作业中计算类指令(type=0)的数量
     */
    public int getComputeInstructionCount() {
        if (instructions == null) return 0;
        int count = 0;
        for (Instruction instr : instructions) {
            if (instr.getState() == 0) count++;
        }
        return count;
    }

    /**
     * 计算该作业所需内存大小 = 计算类指令数 * 20B
     */
    public int getMemoryRequired() {
        return getComputeInstructionCount() * 20;
    }

    @Override
    public String toString() {
        return jobId + "," + inTime + "," + instructionCount;
    }
}