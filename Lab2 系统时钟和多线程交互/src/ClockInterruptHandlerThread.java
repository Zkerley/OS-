public class ClockInterruptHandlerThread extends Thread {

    // 共享时间变量，模拟系统的时钟
    public static int simulationTime = 0; // 当前模拟时间
    public static int milliseconds = 1000; // 每次时钟流逝的时间（毫秒）

    @Override
    public void run() {
        // 持续运行线程，模拟时钟的周期性中断
        while (true) {
            // 获取锁，确保线程同步
            SyncManager.lock.lock();

            try {

                // 模拟时间流逝：每次调用模拟时间增加
                simulateTimePassing(milliseconds);

                // 打印当前时间（时钟），格式为：[当前时间]:[CLK]
                System.out.println(getCurrentTime() + ":[CLK]");

                // *** 提示：在这里模拟作业的判定 ***
                // 请在此处检查是否有新的作业到达（本次实验暂不实现）

                // 发出时钟中断通知，通知进程调度线程进行调度
                SyncManager.pstCondition.signal();

                // 等待下一个时钟中断的信号
                SyncManager.clkCondition.await();

            } catch (InterruptedException e) {
                // 捕获异常，如果线程被中断，则打印异常信息
                e.printStackTrace();
            } finally {
                // 释放锁，允许其他线程访问共享资源
                SyncManager.lock.unlock();
            }
        }
    }

    // 获取当前的模拟时间
    // 请在此处返回当前的模拟时间
    public static int getCurrentTime() {
        return simulationTime;
    }

    // 模拟时间流逝
    // 每次流逝 `milliseconds` 毫秒，增加系统的模拟时间
    // 请在此处实现模拟时间流逝的逻辑
    public static void simulateTimePassing(int milliseconds) {
        try {
            // 使当前线程睡眠 `milliseconds` 毫秒，模拟时间的流逝
            Thread.sleep(milliseconds);

            // 每次流逝时间，增加模拟的当前时间
            simulationTime++;
        } catch (InterruptedException e) {
            // 捕获异常，如果线程被中断，则打印异常信息
            e.printStackTrace();
        }
    }
}
