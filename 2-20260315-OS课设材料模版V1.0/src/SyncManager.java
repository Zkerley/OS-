import java.util.concurrent.locks.Condition;
import java.util.concurrent.locks.Lock;
import java.util.concurrent.locks.ReentrantLock;

/**
 * 同步管理类，包含锁、条件变量和全局控制标志
 */
public class SyncManager {
    // 时钟作业调度线程的锁和条件变量
    public static final Lock clkandjstlock = new ReentrantLock();
    public static final Condition clkandjstCondition = clkandjstlock.newCondition();

    // 进程调度线程的锁和条件变量
    public static final Lock pstlock = new ReentrantLock();
    public static final Condition pstCondition = pstlock.newCondition();

    // 进程调度线程就绪标志
    public static boolean processThreadReady = false;

    // I/O阻塞线程的锁和条件变量
    public static final Lock ioLock = new ReentrantLock();
    public static final Condition inputBlockCondition = ioLock.newCondition();
    public static final Condition outputBlockCondition = ioLock.newCondition();

    // 全局控制标志
    public static volatile boolean paused = false;   // 暂停标志
    public static volatile boolean running = false;   // 运行标志
    public static volatile boolean systemFinished = false; // 系统结束标志

    // 暂停控制的锁
    public static final Object pauseLock = new Object();

    /**
     * 检查暂停状态，如果暂停则阻塞等待
     */
    public static void checkPause() {
        synchronized (pauseLock) {
            while (paused && running) {
                try {
                    pauseLock.wait();
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            }
        }
    }

    /**
     * 恢复所有暂停的线程
     */
    public static void resumeAll() {
        synchronized (pauseLock) {
            paused = false;
            pauseLock.notifyAll();
        }
    }

    /**
     * 重置同步状态
     */
    public static void stopSimulation(boolean finished) {
        running = false;
        if (finished) {
            systemFinished = true;
        }
        resumeAll();

        pstlock.lock();
        try {
            pstCondition.signalAll();
        } finally {
            pstlock.unlock();
        }

        clkandjstlock.lock();
        try {
            clkandjstCondition.signalAll();
        } finally {
            clkandjstlock.unlock();
        }

        ioLock.lock();
        try {
            inputBlockCondition.signalAll();
            outputBlockCondition.signalAll();
        } finally {
            ioLock.unlock();
        }
    }

    public static void reset() {
        processThreadReady = false;
        paused = false;
        running = false;
        systemFinished = false;
    }
}
