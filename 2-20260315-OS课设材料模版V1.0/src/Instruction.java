
import java.util.HashMap;
import java.util.Map;

/**
 * Instruction类表示一个指令，包含其ID和状态。
 * 状态描述通过静态映射进行管理。
 * 指令类型: 0=用户态计算操作(占20B), 1=键盘输入变量, 2=屏幕显示输出
 */
public class Instruction {
    private int id;                    // 指令的唯一标识符（逻辑地址）
    private int state;                 // 指令的状态/类型
    private static final Map<Integer, String> stateDescriptions = new HashMap<>(); // 状态描述的静态映射

    // 静态代码块，用于初始化状态描述映射
    static {
        stateDescriptions.put(0, "计算");           // 状态0: 用户态计算操作指令, 占20B, 执行1s
        stateDescriptions.put(1, "键盘输入");       // 状态1: 键盘输入变量指令, 系统调用, 阻塞2s
        stateDescriptions.put(2, "屏幕显示输出");   // 状态2: 屏幕显示输出指令, 系统调用, 阻塞2s
    }

    /**
     * 构造一个Instruction对象
     * @param id    指令编号（也是逻辑地址）
     * @param state 指令类型 (0=计算, 1=键盘输入, 2=屏幕显示输出)
     */
    public Instruction(int id, int state) {
        this.id = id;
        this.state = state;
    }

    public int getId() {
        return id;
    }

    public int getState() {
        return state;
    }

    /**
     * 获取该指令占用的内存大小（字节）
     * 只有计算类指令(type=0)占用20B
     */
    public int getMemorySize() {
        return (state == 0) ? 20 : 0;
    }

    public String getStateDescription() {
        return stateDescriptions.getOrDefault(state, "未知状态");
    }

    @Override
    public String toString() {
        return id + "," + getStateDescription();
    }
}
