package scheduler;

import model.GanttBlock;
import model.Process;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Implementation of Priority CPU Scheduling.
 * Supports both non-preemptive and preemptive execution.
 * Lower priority integer values denote higher scheduling priority.
 */
public class PriorityScheduler implements Scheduler {
    private final boolean preemptive;

    public PriorityScheduler(boolean preemptive) {
        this.preemptive = preemptive;
    }

    @Override
    public List<GanttBlock> schedule(List<Process> processes) {
        if (preemptive) {
            return schedulePreemptive(processes);
        } else {
            return scheduleNonPreemptive(processes);
        }
    }

    private List<GanttBlock> scheduleNonPreemptive(List<Process> processes) {
        List<GanttBlock> ganttChart = new ArrayList<>();
        if (processes == null || processes.isEmpty()) {
            return ganttChart;
        }

        List<Process> uncompleted = new ArrayList<>(processes);
        int currentTime = 0;

        while (!uncompleted.isEmpty()) {
            List<Process> readyList = new ArrayList<>();
            for (Process p : uncompleted) {
                if (p.getArrivalTime() <= currentTime) {
                    readyList.add(p);
                }
            }

            if (readyList.isEmpty()) {
                int nextArrival = Integer.MAX_VALUE;
                for (Process p : uncompleted) {
                    if (p.getArrivalTime() < nextArrival) {
                        nextArrival = p.getArrivalTime();
                    }
                }
                ganttChart.add(new GanttBlock("Idle", currentTime, nextArrival));
                currentTime = nextArrival;
                continue;
            }

            // Select the process with the highest priority (lowest integer value).
            // Break ties by arrival time, then PID.
            Process nextProcess = readyList.stream().min(
                Comparator.comparingInt(Process::getPriority)
                          .thenComparingInt(Process::getArrivalTime)
                          .thenComparing(Process::getPid)
            ).get();

            uncompleted.remove(nextProcess);

            int startTime = currentTime;
            nextProcess.setResponseTime(startTime - nextProcess.getArrivalTime());

            currentTime += nextProcess.getBurstTime();
            nextProcess.setCompletionTime(currentTime);
            nextProcess.setRemainingTime(0);

            nextProcess.setTurnaroundTime(nextProcess.getCompletionTime() - nextProcess.getArrivalTime());
            nextProcess.setWaitingTime(nextProcess.getTurnaroundTime() - nextProcess.getBurstTime());

            ganttChart.add(new GanttBlock(nextProcess.getPid(), startTime, currentTime));
        }

        return ganttChart;
    }

    private List<GanttBlock> schedulePreemptive(List<Process> processes) {
        List<GanttBlock> ganttChart = new ArrayList<>();
        if (processes == null || processes.isEmpty()) {
            return ganttChart;
        }

        // Clone processes
        List<Process> processList = new ArrayList<>();
        for (Process p : processes) {
            processList.add(new Process(p));
        }

        int totalProcesses = processList.size();
        int completedCount = 0;
        int currentTime = 0;

        Process currentRunning = null;
        int currentBlockStart = 0;

        while (completedCount < totalProcesses) {
            List<Process> readyList = new ArrayList<>();
            for (Process p : processList) {
                if (p.getArrivalTime() <= currentTime && p.getRemainingTime() > 0) {
                    readyList.add(p);
                }
            }

            if (readyList.isEmpty()) {
                if (currentRunning != null) {
                    ganttChart.add(new GanttBlock(currentRunning.getPid(), currentBlockStart, currentTime));
                    currentRunning = null;
                }

                int nextArrival = Integer.MAX_VALUE;
                for (Process p : processList) {
                    if (p.getArrivalTime() > currentTime && p.getRemainingTime() > 0) {
                        nextArrival = Math.min(nextArrival, p.getArrivalTime());
                    }
                }
                if (nextArrival != Integer.MAX_VALUE) {
                    ganttChart.add(new GanttBlock("Idle", currentTime, nextArrival));
                    currentTime = nextArrival;
                } else {
                    break;
                }
                continue;
            }

            // Select highest priority (lowest integer value).
            // Break ties by remaining time, then arrival time, then PID.
            Process bestProcess = readyList.stream().min(
                Comparator.comparingInt(Process::getPriority)
                          .thenComparingInt(Process::getRemainingTime)
                          .thenComparingInt(Process::getArrivalTime)
                          .thenComparing(Process::getPid)
            ).get();

            if (bestProcess != currentRunning) {
                if (currentRunning != null) {
                    ganttChart.add(new GanttBlock(currentRunning.getPid(), currentBlockStart, currentTime));
                }
                currentRunning = bestProcess;
                currentBlockStart = currentTime;

                if (currentRunning.getResponseTime() == -1) {
                    currentRunning.setResponseTime(currentTime - currentRunning.getArrivalTime());
                }
            }

            currentRunning.decrementRemainingTime();
            currentTime++;

            if (currentRunning.getRemainingTime() == 0) {
                currentRunning.setCompletionTime(currentTime);
                currentRunning.setTurnaroundTime(currentTime - currentRunning.getArrivalTime());
                currentRunning.setWaitingTime(currentRunning.getTurnaroundTime() - currentRunning.getBurstTime());

                // Update original reference
                for (Process original : processes) {
                    if (original.getPid().equals(currentRunning.getPid())) {
                        original.setResponseTime(currentRunning.getResponseTime());
                        original.setCompletionTime(currentRunning.getCompletionTime());
                        original.setTurnaroundTime(currentRunning.getTurnaroundTime());
                        original.setWaitingTime(currentRunning.getWaitingTime());
                        original.setRemainingTime(0);
                        break;
                    }
                }

                ganttChart.add(new GanttBlock(currentRunning.getPid(), currentBlockStart, currentTime));
                currentRunning = null;
                completedCount++;
            }
        }

        return ganttChart;
    }

    @Override
    public String getName() {
        return preemptive ? "Priority Scheduling (Preemptive)" : "Priority Scheduling (Non-Preemptive)";
    }
}
