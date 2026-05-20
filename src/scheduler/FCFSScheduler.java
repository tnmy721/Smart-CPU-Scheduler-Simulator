package scheduler;

import model.GanttBlock;
import model.Process;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Implementation of First-Come First-Served (FCFS) CPU Scheduling.
 * This is a non-preemptive algorithm where processes are dispatched in arrival order.
 */
public class FCFSScheduler implements Scheduler {
    @Override
    public List<GanttBlock> schedule(List<Process> processes) {
        List<GanttBlock> ganttChart = new ArrayList<>();
        if (processes == null || processes.isEmpty()) {
            return ganttChart;
        }

        // Clone and sort processes by arrival time. If arrival times are equal, sort lexicographically by PID.
        List<Process> sortedProcesses = new ArrayList<>(processes);
        sortedProcesses.sort(Comparator.comparingInt(Process::getArrivalTime)
                                      .thenComparing(Process::getPid));

        int currentTime = 0;

        for (Process p : sortedProcesses) {
            // Check if CPU is idle before this process arrives
            if (currentTime < p.getArrivalTime()) {
                ganttChart.add(new GanttBlock("Idle", currentTime, p.getArrivalTime()));
                currentTime = p.getArrivalTime();
            }

            // Since it's non-preemptive, response time is identical to waiting time (start time - arrival time)
            int startTime = currentTime;
            p.setResponseTime(startTime - p.getArrivalTime());

            // Run process to completion
            currentTime += p.getBurstTime();
            p.setCompletionTime(currentTime);
            p.setRemainingTime(0);

            // Calculate Turnaround and Waiting times
            p.setTurnaroundTime(p.getCompletionTime() - p.getArrivalTime());
            p.setWaitingTime(p.getTurnaroundTime() - p.getBurstTime());

            ganttChart.add(new GanttBlock(p.getPid(), startTime, currentTime));
        }

        return ganttChart;
    }

    @Override
    public String getName() {
        return "First-Come First-Served (FCFS)";
    }
}
