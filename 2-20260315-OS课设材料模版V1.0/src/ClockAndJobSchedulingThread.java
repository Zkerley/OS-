public class ClockAndJobSchedulingThread extends Thread {

    private static final Object timeLock = new Object();

    public static volatile int simulationTime = 0;
    public static int milliseconds = 1000;

    @Override
    public void run() {
        while (SyncManager.running) {
            SyncManager.checkPause();
            if (!SyncManager.running) {
                break;
            }

            simulateTimePassing(milliseconds);
            System.out.println(getCurrentTime() + ":[CLK]");

            SyncManager.clkandjstlock.lock();
            try {
                jobScheduling();
                checkSystemFinished();
                if (!SyncManager.running) {
                    break;
                }

                SyncManager.pstlock.lock();
                try {
                    SyncManager.pstCondition.signal();
                } finally {
                    SyncManager.pstlock.unlock();
                }

                SyncManager.clkandjstCondition.await();
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                break;
            } finally {
                SyncManager.clkandjstlock.unlock();
            }
        }
        System.out.println("时钟作业调度线程结束");
    }

    public static int getCurrentTime() {
        synchronized (timeLock) {
            return simulationTime;
        }
    }

    public static void simulateTimePassing(int milliseconds) {
        try {
            Thread.sleep(milliseconds);
            synchronized (timeLock) {
                simulationTime++;
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    public static void resetClock() {
        synchronized (timeLock) {
            simulationTime = 0;
        }
    }

    public void jobScheduling() {
        synchronized (OSKernel.scheduleLock) {
            int currentTime = getCurrentTime();

            if (currentTime % 2 == 0) {
                for (Job job : OSKernel.allJobs) {
                    if (!job.isAdmitted() && job.getInTime() <= currentTime) {
                        OSKernel.backupQueue.add(job);
                        job.setAdmitted(true);
                        OSKernel.eventLog.logNewJob(currentTime, job.getJobId(),
                                job.getInTime(), job.getInstructionCount());
                        System.out.println(currentTime + ":[新增作业]:作业" + job.getJobId());
                    }
                }
            }

            java.util.Iterator<Job> it = OSKernel.backupQueue.iterator();
            while (it.hasNext()) {
                Job job = it.next();
                if (OSKernel.getActiveProcessCount() >= OSKernel.MAX_CONCURRENT_PROCESSES) {
                    break;
                }

                int memRequired = job.getMemoryRequired();
                if (memRequired == 0) {
                    memRequired = 100;
                }

                if (!OSKernel.memory.canAllocate(memRequired)) {
                    continue;
                }

                int baseAddr = OSKernel.memory.allocate(memRequired, job.getJobId());
                if (baseAddr < 0) {
                    continue;
                }

                OSKernel.processIdCounter++;
                int pid = OSKernel.processIdCounter;
                PCB pcb = new PCB(job.getJobId(), job.getInTime(), job.getInstructionCount(), pid);
                pcb.setInstructions(job.getInstructions());
                pcb.setPriority(job.getPriority());
                pcb.calculateMemorySize();
                pcb.setBaseAddress(baseAddr);
                pcb.setMemorySize(memRequired);
                pcb.setCreateTime(currentTime);
                pcb.setQueueLevel(1);
                pcb.setRemainingTimeSlice(1);
                pcb.setState(0);

                OSKernel.readyQueue1.add(pcb);
                OSKernel.allProcesses.add(pcb);
                pcb.addReadyRecord(currentTime, 1);

                OSKernel.readyQueue1History.add(new String[] {
                    String.valueOf(currentTime),
                    String.valueOf(job.getJobId()),
                    String.valueOf(pid),
                    String.valueOf(pcb.getRemainingInstructions())
                });

                OSKernel.eventLog.logCreateProcess(currentTime, job.getJobId(), pid, baseAddr, memRequired);
                OSKernel.eventLog.logEnterReady(currentTime, job.getJobId(), pid, pcb.getRemainingInstructions());
                System.out.println(currentTime + ":[创建进程]:作业" + job.getJobId() + ",进程" + pid
                        + ",基址" + baseAddr + ",内存" + memRequired + "B");
                it.remove();
            }
        }
    }

    private void checkSystemFinished() {
        synchronized (OSKernel.scheduleLock) {
            boolean allAdmitted = true;
            for (Job job : OSKernel.allJobs) {
                if (!job.isAdmitted()) {
                    allAdmitted = false;
                    break;
                }
            }

            if (allAdmitted && OSKernel.backupQueue.isEmpty()) {
                boolean allTerminated = true;
                for (PCB pcb : OSKernel.allProcesses) {
                    if (pcb.getState() != 3) {
                        allTerminated = false;
                        break;
                    }
                }
                if (allTerminated && !OSKernel.allProcesses.isEmpty()) {
                    SyncManager.stopSimulation(true);
                    System.out.println(getCurrentTime() + ": 所有作业和进程已完成！");
                }
            }
        }
    }
}
