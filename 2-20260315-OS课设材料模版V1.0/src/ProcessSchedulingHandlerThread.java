public class ProcessSchedulingHandlerThread extends Thread {

    public static int timeSlice = 0;

    @Override
    public void run() {
        SyncManager.pstlock.lock();
        try {
            SyncManager.processThreadReady = true;
            SyncManager.pstCondition.signal();
        } finally {
            SyncManager.pstlock.unlock();
        }

        while (SyncManager.running || !SyncManager.processThreadReady) {
            SyncManager.pstlock.lock();
            try {
                SyncManager.pstCondition.await();

                SyncManager.checkPause();
                if (!SyncManager.running) {
                    SyncManager.clkandjstlock.lock();
                    try {
                        SyncManager.clkandjstCondition.signal();
                    } finally {
                        SyncManager.clkandjstlock.unlock();
                    }
                    break;
                }

                processScheduling();

                SyncManager.clkandjstlock.lock();
                try {
                    SyncManager.clkandjstCondition.signal();
                } finally {
                    SyncManager.clkandjstlock.unlock();
                }

            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                break;
            } finally {
                SyncManager.pstlock.unlock();
            }
        }
        System.out.println("进程调度线程结束");
    }

    private void processScheduling() {
        synchronized (OSKernel.scheduleLock) {
            int currentTime = ClockAndJobSchedulingThread.getCurrentTime();

            if (OSKernel.runningProcess != null
                    && OSKernel.runningProcess.getQueueLevel() == 2
                    && !OSKernel.readyQueue1.isEmpty()) {
                PCB preempted = OSKernel.runningProcess;
                preempted.setState(0);
                preempted.saveContext();
                OSKernel.readyQueue2.add(preempted);
                preempted.addReadyRecord(currentTime, 2);
                OSKernel.readyQueue2History.add(new String[] {
                    String.valueOf(currentTime),
                    String.valueOf(preempted.getJobId()),
                    String.valueOf(preempted.getPid()),
                    String.valueOf(preempted.getRemainingInstructions())
                });
                OSKernel.eventLog.logPreempt(currentTime, preempted.getPid(), OSKernel.readyQueue1.peek().getPid());
                OSKernel.eventLog.logReenterReady(currentTime,
                        String.valueOf(preempted.getPid()),
                        String.valueOf(preempted.getRemainingInstructions()));
                System.out.println(currentTime + ":[抢占]:进程" + preempted.getPid());
                OSKernel.runningProcess = null;
                CPU.currentProcess = null;
            }

            if (OSKernel.runningProcess != null && OSKernel.runningProcess.getRemainingTimeSlice() <= 0) {
                PCB expired = OSKernel.runningProcess;
                if (!expired.isFinished()) {
                    expired.setState(0);
                    expired.saveContext();
                    expired.setQueueLevel(2);
                    expired.setRemainingTimeSlice(2);
                    OSKernel.readyQueue2.add(expired);
                    expired.addReadyRecord(currentTime, 2);
                    OSKernel.readyQueue2History.add(new String[] {
                        String.valueOf(currentTime),
                        String.valueOf(expired.getJobId()),
                        String.valueOf(expired.getPid()),
                        String.valueOf(expired.getRemainingInstructions())
                    });
                    OSKernel.eventLog.logTimeSliceExpired(currentTime, expired.getJobId(),
                            expired.getPid(), expired.getQueueLevel());
                    OSKernel.eventLog.logReenterReady(currentTime,
                            String.valueOf(expired.getPid()),
                            String.valueOf(expired.getRemainingInstructions()));
                    System.out.println(currentTime + ":[时间片到期]:进程" + expired.getPid());
                }
                OSKernel.runningProcess = null;
                CPU.currentProcess = null;
            }

            if (OSKernel.runningProcess == null) {
                PCB selected = null;
                if (!OSKernel.readyQueue1.isEmpty()) {
                    selected = OSKernel.readyQueue1.poll();
                    selected.setQueueLevel(1);
                    selected.setRemainingTimeSlice(1);
                } else if (!OSKernel.readyQueue2.isEmpty()) {
                    selected = OSKernel.readyQueue2.poll();
                    selected.setQueueLevel(2);
                    if (selected.getRemainingTimeSlice() <= 0) {
                        selected.setRemainingTimeSlice(2);
                    }
                }

                if (selected != null) {
                    selected.setState(1);
                    OSKernel.runningProcess = selected;
                    OSKernel.cpu.switchProcess(selected);
                } else {
                    OSKernel.eventLog.logCPUIdle(currentTime);
                    System.out.println(currentTime + ":[CPU空闲]");
                    return;
                }
            }

            PCB running = OSKernel.runningProcess;
            if (running == null) {
                return;
            }

            Instruction instr = running.getCurrentInstruction();
            if (instr == null) {
                terminateProcess(running, currentTime);
                return;
            }

            int instrType = OSKernel.cpu.executeInstruction();
            int physAddr = running.translateAddress(instr.getId());
            String physAddrText = physAddr >= 0 ? String.valueOf(physAddr) : "-";
            String dataSizeText = instrType == 0 ? "20" : "0";
            String instrTypeStr = instr.getStateDescription();
            int currentPC = running.getPc();

            running.addRunTime(1);
            running.addRunRecord(currentTime, 1);
            OSKernel.runHistory.add(new String[] {
                String.valueOf(currentTime),
                String.valueOf(running.getJobId()),
                String.valueOf(running.getPid()),
                String.valueOf(instr.getId()),
                instrTypeStr,
                physAddrText,
                dataSizeText
            });

            OSKernel.eventLog.logRunProcess(currentTime, running.getJobId(), running.getPid(),
                    instr.getId(), instrTypeStr, physAddrText, dataSizeText);
            System.out.println(currentTime + ":[运行进程]:作业" + running.getJobId() + ",进程"
                    + running.getPid() + ":指令" + instr.getId() + "(" + instrTypeStr + ") PC:"
                    + currentPC + "→" + (currentPC + 1));

            running.setPc(running.getPc() + 1);

            if (instrType == 0) {
                running.setRemainingTimeSlice(running.getRemainingTimeSlice() - 1);
            } else if (instrType == 1) {
                blockProcess(running, 1, currentTime);
                return;
            } else if (instrType == 2) {
                blockProcess(running, 2, currentTime);
                return;
            }

            if (running.isFinished()) {
                terminateProcess(running, currentTime);
            }
        }
    }

    private void blockProcess(PCB pcb, int blockType, int time) {
        pcb.setState(2);
        pcb.saveContext();
        OSKernel.runningProcess = null;
        CPU.currentProcess = null;

        if (blockType == 1) {
            pcb.addInputBlockRecord(time);
            OSKernel.inputBlockQueue.add(pcb);
            OSKernel.inputBlockHistory.add(new String[] {
                String.valueOf(time),
                String.valueOf(pcb.getJobId()),
                String.valueOf(pcb.getPid()),
                String.valueOf(pcb.getRemainingInstructions()),
                "阻塞"
            });
            OSKernel.eventLog.logBlockProcess(time, "1", "进程" + pcb.getPid());

            SyncManager.ioLock.lock();
            try {
                SyncManager.inputBlockCondition.signal();
            } finally {
                SyncManager.ioLock.unlock();
            }
        } else {
            pcb.addOutputBlockRecord(time);
            OSKernel.outputBlockQueue.add(pcb);
            OSKernel.outputBlockHistory.add(new String[] {
                String.valueOf(time),
                String.valueOf(pcb.getJobId()),
                String.valueOf(pcb.getPid()),
                String.valueOf(pcb.getRemainingInstructions()),
                "阻塞"
            });
            OSKernel.eventLog.logBlockProcess(time, "2", "进程" + pcb.getPid());

            SyncManager.ioLock.lock();
            try {
                SyncManager.outputBlockCondition.signal();
            } finally {
                SyncManager.ioLock.unlock();
            }
        }

        System.out.println(time + ":[阻塞进程]:进程" + pcb.getPid() + ",阻塞队列" + blockType);
    }

    private void terminateProcess(PCB pcb, int time) {
        pcb.setState(3);
        pcb.setEndTime(time);
        OSKernel.runningProcess = null;
        CPU.currentProcess = null;
        OSKernel.memory.free(pcb.getJobId());

        OSKernel.eventLog.logTerminateProcess(time, pcb.getPid());
        OSKernel.eventLog.addProcessStatistic(time, pcb.getPid(),
                pcb.getInTime(), pcb.getCreateTime(), pcb.getTotalRunTime());

        System.out.println(time + ":[终止进程]:进程" + pcb.getPid()
                + ",作业" + pcb.getJobId() + ",运行时间" + pcb.getTotalRunTime() + "s");
    }
}
