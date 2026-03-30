import java.io.FileWriter;
import java.io.IOException;
import java.io.PrintWriter;
import java.util.ArrayList;
import java.util.List;

public class EventLog {

    private List<String> events;
    private List<String> statistics;

    public EventLog() {
        events = new ArrayList<>();
        statistics = new ArrayList<>();
    }

    public synchronized void logNewJob(int time, int jobId, int requestTime, int instrCount) {
        events.add(time + ":[新增作业]:" + jobId + "," + requestTime + "," + instrCount);
    }

    public synchronized void logCreateProcess(int time, int jobId, int pid, int baseAddr, int memSize) {
        events.add(time + ":[创建进程]:作业" + jobId + ",进程" + pid + "," + baseAddr + "," + memSize);
    }

    public synchronized void logEnterReady(int time, int jobId, int pid, int remaining) {
        events.add(time + ":[进入就绪队列]:作业" + jobId + ",进程" + pid + ":待执行指令数" + remaining);
    }

    public synchronized void logRunProcess(int time, int jobId, int pid, int instrId,
                                           String instrType, String physAddr, String dataSize) {
        events.add(time + ":[运行进程]:作业" + jobId + ",进程" + pid + ":指令" + instrId
                + "," + instrType + "," + physAddr + "," + dataSize);
    }

    public synchronized void logBlockProcess(int time, String queueNum, String pidList) {
        events.add(time + ":[阻塞进程]:阻塞队列" + queueNum + "," + pidList);
    }

    public synchronized void logReenterReady(int time, String pidList, String remainList) {
        events.add(time + ":[重新进入就绪队列]:" + pidList + "," + remainList);
    }

    public synchronized void logWakeProcess(int time, int jobId, int pid) {
        events.add(time + ":[唤醒进程]:作业" + jobId + ",进程" + pid);
    }

    public synchronized void logCPUIdle(int time) {
        events.add(time + ":[CPU空闲]");
    }

    public synchronized void logTerminateProcess(int time, int pid) {
        events.add(time + ":[终止进程" + pid + "]");
    }

    public synchronized void logTimeSliceExpired(int time, int jobId, int pid, int level) {
        events.add(time + ":[时间片到期]:作业" + jobId + ",进程" + pid + ",队列级别" + level);
    }

    public synchronized void logPreempt(int time, int preemptedPid, int newPid) {
        events.add(time + ":[抢占]:进程" + preemptedPid + "被进程" + newPid + "抢占");
    }

    public synchronized void addProcessStatistic(int endTime, int pid, int requestTime,
                                                 int createTime, int totalRunTime) {
        statistics.add(endTime + ":[进程" + pid + ":" + requestTime + "+" + createTime + "+" + totalRunTime + "]");
    }

    public synchronized void addBlockQueueStat(String queueType, String details) {
        statistics.add(queueType + ":" + details);
    }

    public synchronized void saveToFile(String filePath) {
        try (PrintWriter writer = new PrintWriter(new FileWriter(filePath))) {
            writer.println("===== 作业/进程调度事件 =====");
            for (String event : events) {
                writer.println(event);
            }
            writer.println();
            writer.println("===== 进程状态统计信息 =====");
            for (String stat : statistics) {
                writer.println(stat);
            }
            System.out.println("日志已保存到: " + filePath);
        } catch (IOException e) {
            System.err.println("保存日志失败: " + e.getMessage());
            e.printStackTrace();
        }
    }

    public List<String> getEvents() {
        return events;
    }

    public List<String> getStatistics() {
        return statistics;
    }

    public synchronized void clear() {
        events.clear();
        statistics.clear();
    }
}
