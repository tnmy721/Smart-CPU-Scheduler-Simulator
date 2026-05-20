package scheduler;

import model.GanttBlock;
import model.Process;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedList;
import java.util.List;
import java.util.Queue;

/**
 * Implementation of Round Robin (RR) CPU Scheduling.
 * This is a preemptive scheduling algorithm that uses a FIFO ready queue
 * and allocates the CPU to each process for a slice of time (quantum).
 */
public class RoundRobinScheduler implements Scheduler {
    private final int timeQuantum;

    public RoundRobinScheduler(int timeQuantum) {
        if (timeQuantum <= 0) {
            throw new IllegalArgumentException("Time quantum must be greater than 0");
        }
        this.timeQuantum = timeQuantum;
    }

    @Override
    public List<GanttBlock> schedule(List<Process> processes) {
        List<GanttBlock> ganttChart = new ArrayList<>();
        if (processes == null || processes.isEmpty()) {
            return ganttChart;
        }

        // Clone processes to track progress
        List<Process> processList = new ArrayList<>();
        for (Process p : processes) {
            processList.add(new Process(p));
        }

        // Keep a list of processes that haven't arrived yet
        List<Process> inactiveProcesses = new ArrayList<>(processList);
        // Sort inactive processes by arrival time, then by PID
        inactiveProcesses.sort(Comparator.comparingInt(Process::getArrivalTime)
                                        .thenComparing(Process::getPid));

        Queue<Process> readyQueue = new LinkedList<>();
        int currentTime = 0;

        // Load initially arrived processes at time 0
        List<Process> initialArrivals = new ArrayList<>();
        for (Process p : inactiveProcesses) {
            if (p.getArrivalTime() <= currentTime) {
                initialArrivals.add(p);
            }
        }
        for (Process p : initialArrivals) {
            readyQueue.add(p);
            inactiveProcesses.remove(p);
        }

        while (!readyQueue.isEmpty() || !inactiveProcesses.isEmpty()) {
            if (readyQueue.isEmpty()) {
                // If ready queue is empty, jump CPU to next arrival time
                Process nextArriving = inactiveProcesses.get(0);
                int nextArrival = nextArriving.getArrivalTime();
                
                ganttChart.add(new GanttBlock("Idle", currentTime, nextArrival));
                currentTime = nextArrival;

                // Load all processes arriving at this new time
                List<Process> arrivals = new ArrayList<>();
                for (Process p : inactiveProcesses) {
                    if (p.getArrivalTime() <= currentTime) {
                        arrivals.add(p);
                    }
                }
                for (Process p : arrivals) {
                    readyQueue.add(p);
                    inactiveProcesses.remove(p);
                }
            }

            Process currentProcess = readyQueue.poll();

            // Set response time if running for the first time
            if (currentProcess.getResponseTime() == -1) {
                currentProcess.setResponseTime(currentTime - currentProcess.getArrivalTime());
            }

            int runTime = Math.min(timeQuantum, currentProcess.getRemainingTime());
            int startTime = currentTime;
            int endTime = currentTime + runTime;

            currentProcess.setRemainingTime(currentProcess.getRemainingTime() - runTime);
            ganttChart.add(new GanttBlock(currentProcess.getPid(), startTime, endTime));
            currentTime = endTime;

            // Load any processes that arrived while currentProcess was running
            List<Process> arrivalsDuringRun = new ArrayList<>();
            for (Process p : inactiveProcesses) {
                if (p.getArrivalTime() <= currentTime) {
                    arrivalsDuringRun.add(p);
                }
            }
            // Sort new arrivals by arrival time, then PID before pushing to ready queue
            arrivalsDuringRun.sort(Comparator.comparingInt(Process::getArrivalTime)
                                             .thenComparing(Process::getPid));
            for (Process p : arrivalsDuringRun) {
                readyQueue.add(p);
                inactiveProcesses.remove(p);
            }

            // If the current process has remaining burst, push it back to the ready queue
            if (currentProcess.getRemainingTime() > 0) {
                readyQueue.add(currentProcess);
            } else {
                // Process is completed, update metrics
                currentProcess.setCompletionTime(currentTime);
                currentProcess.setTurnaroundTime(currentTime - currentProcess.getArrivalTime());
                currentProcess.setWaitingTime(currentProcess.getTurnaroundTime() - currentProcess.getBurstTime());

                // Find original reference and update metrics there
                for (Process original : processes) {
                    if (original.getPid().equals(currentProcess.getPid())) {
                        original.setResponseTime(currentProcess.getResponseTime());
                        original.setCompletionTime(currentProcess.getCompletionTime());
                        original.setTurnaroundTime(currentProcess.getTurnaroundTime());
                        original.setWaitingTime(currentProcess.getWaitingTime());
                        original.setRemainingTime(0);
                        break;
                    }
                }
            }
        }

        return ganttChart;
    }

    @Override
    public String getName() {
        return "Round Robin (RR, Quantum=" + timeQuantum + ")";
    }
}
