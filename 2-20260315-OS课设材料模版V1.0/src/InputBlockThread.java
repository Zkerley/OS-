public class InputBlockThread extends Thread {

    public InputBlockThread() {
        setDaemon(true);
        setName("InputBlockThread");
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
                            if (!OSKernel.inputBlockQueue.isEmpty()) {
                                pcb = OSKernel.inputBlockQueue.poll();
                                break;
                            }
                        }
                        if (!SyncManager.running && SyncManager.systemFinished) {
                            return;
                        }
                        SyncManager.inputBlockCondition.await();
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
                occupyDeviceA();
                System.out.println("[InputBlockThread] 处理进程" + pcb.getPid() + "的键盘输入,需要2s");

                ALL_IO();

                synchronized (OSKernel.scheduleLock) {
                    OSKernel.deviceA = 1;
                    int wakeTime = ClockAndJobSchedulingThread.getCurrentTime();
                    pcb.setState(0);
                    pcb.setQueueLevel(1);
                    pcb.setRemainingTimeSlice(1);
                    pcb.updateLastInputBlockWakeTime(wakeTime);
                    pcb.addReadyRecord(wakeTime, 1);
                    OSKernel.readyQueue1.add(pcb);

                    OSKernel.inputBlockHistory.add(new String[] {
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
                    System.out.println(wakeTime + ":[唤醒进程]:进程" + pcb.getPid() + "(键盘输入完成)");
                }

            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                break;
            }
        }
        System.out.println("InputBlockThread结束");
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

    private void occupyDeviceA() {
        synchronized (OSKernel.scheduleLock) {
            OSKernel.deviceA = 0;
        }
    }
}
