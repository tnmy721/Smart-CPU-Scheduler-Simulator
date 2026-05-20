package scheduler;

import model.GanttBlock;
import model.Process;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Implementation of Shortest Job First (SJF) CPU Scheduling.
 * Supports both non-preemptive (SJF) and preemptive (Shortest Remaining Time First - SRTF) modes.
 */
public class SJFScheduler implements Scheduler {
    private final boolean preemptive;

    public SJFScheduler(boolean preemptive) {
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
            // Find all processes that have arrived by the current time
            List<Process> readyList = new ArrayList<>();
            for (Process p : uncompleted) {
                if (p.getArrivalTime() <= currentTime) {
                    readyList.add(p);
                }
            }

            if (readyList.isEmpty()) {
                // If no process has arrived, advance time to the next closest arrival time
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

            // Select the process with the shortest burst time. Break ties by arrival time, then PID.
            Process nextProcess = readyList.stream().min(
                Comparator.comparingInt(Process::getBurstTime)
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

        // Work on a copy of processes
        List<Process> processList = new ArrayList<>();
        for (Process p : processes) {
            processList.add(new Process(p)); // Clone each process
        }

        int totalProcesses = processList.size();
        int completedCount = 0;
        int currentTime = 0;

        Process currentRunning = null;
        int currentBlockStart = 0;

        while (completedCount < totalProcesses) {
            // Find processes that have arrived and are not yet completed
            List<Process> readyList = new ArrayList<>();
            for (Process p : processList) {
                if (p.getArrivalTime() <= currentTime && p.getRemainingTime() > 0) {
                    readyList.add(p);
                }
            }

            if (readyList.isEmpty()) {
                // Close current block if CPU was running a process
                if (currentRunning != null) {
                    ganttChart.add(new GanttBlock(currentRunning.getPid(), currentBlockStart, currentTime));
                    currentRunning = null;
                }

                // CPU is idle, jump to next arrival time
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
                    break; // Safety break
                }
                continue;
            }

            // Select process with minimum remaining time. Break ties by arrival time, then PID.
            Process bestProcess = readyList.stream().min(
                Comparator.comparingInt(Process::getRemainingTime)
                          .thenComparingInt(Process::getArrivalTime)
                          .thenComparing(Process::getPid)
            ).get();

            // Handle context switch
            if (bestProcess != currentRunning) {
                if (currentRunning != null) {
                    ganttChart.add(new GanttBlock(currentRunning.getPid(), currentBlockStart, currentTime));
                }
                currentRunning = bestProcess;
                currentBlockStart = currentTime;

                // If starting for the first time, record response time
                if (currentRunning.getResponseTime() == -1) {
                    currentRunning.setResponseTime(currentTime - currentRunning.getArrivalTime());
                }
            }

            // Run for 1 tick
            currentRunning.decrementRemainingTime();
            currentTime++;

            // Check if process finished
            if (currentRunning.getRemainingTime() == 0) {
                currentRunning.setCompletionTime(currentTime);
                currentRunning.setTurnaroundTime(currentTime - currentRunning.getArrivalTime());
                currentRunning.setWaitingTime(currentRunning.getTurnaroundTime() - currentRunning.getBurstTime());

                // Find original reference and update metrics there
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
        return preemptive ? "Shortest Remaining Time First (SRTF)" : "Shortest Job First (SJF - Non-Preemptive)";
    }
}
