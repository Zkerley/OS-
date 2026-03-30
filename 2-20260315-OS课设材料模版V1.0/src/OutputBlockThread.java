public class OutputBlockThread extends Thread {

    public OutputBlockThread() {
        setDaemon(true);
        setName("OutputBlockThread");
    }

    @Override
    public void run() {
        while (SyncManager.running || !SyncManager.systemFinished) {
            try {
                PCB pcb = null;

                SyncManager.ioLock.lock();
                try {
                    while (true) {
                        synchronized (OSKernel.scheduleLock) {
                            if (!OSKernel.outputBlockQueue.isEmpty()) {
                                pcb = OSKernel.outputBlockQueue.poll();
                                break;
                            }
                        }
                        if (!SyncManager.running && SyncManager.systemFinished) {
                            return;
                        }
                        SyncManager.outputBlockCondition.await();
                        if (!SyncManager.running && SyncManager.systemFinished) {
                            return;
                        }
                    }
                } finally {
                    SyncManager.ioLock.unlock();
                }

                if (pcb == null) {
                    continue;
                }

                SyncManager.checkPause();
                occupyDeviceB();
                System.out.println("[OutputBlockThread] 处理进程" + pcb.getPid() + "的屏幕输出,需要2s");

                ALL_IO();

                synchronized (OSKernel.scheduleLock) {
                    OSKernel.deviceB = 1;
                    int wakeTime = ClockAndJobSchedulingThread.getCurrentTime();
                    pcb.setState(0);
                    pcb.setQueueLevel(1);
                    pcb.setRemainingTimeSlice(1);
                    pcb.updateLastOutputBlockWakeTime(wakeTime);
                    pcb.addReadyRecord(wakeTime, 1);
                    OSKernel.readyQueue1.add(pcb);

                    OSKernel.outputBlockHistory.add(new String[] {
                        String.valueOf(wakeTime),
                        String.valueOf(pcb.getJobId()),
                        String.valueOf(pcb.getPid()),
                        String.valueOf(pcb.getRemainingInstructions()),
                        "唤醒"
                    });
                    OSKernel.readyQueue1History.add(new String[] {
                        String.valueOf(wakeTime),
                        String.valueOf(pcb.getJobId()),
                        String.valueOf(pcb.getPid()),
                        String.valueOf(pcb.getRemainingInstructions())
                    });

                    OSKernel.eventLog.logWakeProcess(wakeTime, pcb.getJobId(), pcb.getPid());
                    OSKernel.eventLog.logEnterReady(wakeTime, pcb.getJobId(),
                            pcb.getPid(), pcb.getRemainingInstructions());
                    System.out.println(wakeTime + ":[唤醒进程]:进程" + pcb.getPid() + "(屏幕输出完成)");
                }

            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                break;
            }
        }
        System.out.println("OutputBlockThread结束");
    }

    private void ALL_IO() throws InterruptedException {
        int startTime = ClockAndJobSchedulingThread.getCurrentTime();
        int wakeTime = startTime + 2;
        while (SyncManager.running) {
            SyncManager.checkPause();
            if (!SyncManager.running) {
                break;
            }
            if (ClockAndJobSchedulingThread.getCurrentTime() >= wakeTime) {
                break;
            }
            Thread.sleep(50);
        }
    }

    private void occupyDeviceB() {
        synchronized (OSKernel.scheduleLock) {
            OSKernel.deviceB = 0;
        }
    }
}
