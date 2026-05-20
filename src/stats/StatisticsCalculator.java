package stats;

import model.GanttBlock;
import model.Process;
import java.util.List;

/**
 * Calculates CPU efficiency and process scheduling performance statistics.
 */
public class StatisticsCalculator {
    private double avgWaitingTime;
    private double avgTurnaroundTime;
    private double avgResponseTime;
    private double cpuUtilization;
    private double throughput;
    private int totalTime;
    private int idleTime;

    /**
     * Constructs the calculator and immediately runs the analysis on the scheduling results.
     */
    public StatisticsCalculator(List<Process> processes, List<GanttBlock> ganttChart) {
        calculateMetrics(processes, ganttChart);
    }

    private void calculateMetrics(List<Process> processes, List<GanttBlock> ganttChart) {
        if (processes == null || processes.isEmpty() || ganttChart == null || ganttChart.isEmpty()) {
            this.avgWaitingTime = 0;
            this.avgTurnaroundTime = 0;
            this.avgResponseTime = 0;
            this.cpuUtilization = 0;
            this.throughput = 0;
            this.totalTime = 0;
            this.idleTime = 0;
            return;
        }

        // 1. Process times averages
        double totalWT = 0;
        double totalTAT = 0;
        double totalRT = 0;

        for (Process p : processes) {
            totalWT += p.getWaitingTime();
            totalTAT += p.getTurnaroundTime();
            totalRT += p.getResponseTime();
        }

        int n = processes.size();
        this.avgWaitingTime = totalWT / n;
        this.avgTurnaroundTime = totalTAT / n;
        this.avgResponseTime = totalRT / n;

        // 2. Timeline statistics (CPU Util and Throughput)
        // Find total makespan (end time of the last block in sequential Gantt chart)
        this.totalTime = ganttChart.get(ganttChart.size() - 1).getEndTime();
        
        // Sum idle periods
        this.idleTime = 0;
        for (GanttBlock block : ganttChart) {
            if ("Idle".equalsIgnoreCase(block.getPid())) {
                this.idleTime += block.getDuration();
            }
        }

        int activeTime = this.totalTime - this.idleTime;
        this.cpuUtilization = this.totalTime > 0 ? ((double) activeTime / this.totalTime) * 100.0 : 0.0;
        this.throughput = this.totalTime > 0 ? (double) n / this.totalTime : 0.0;
    }

    // Getters
    public double getAvgWaitingTime() {
        return avgWaitingTime;
    }

    public double getAvgTurnaroundTime() {
        return avgTurnaroundTime;
    }

    public double getAvgResponseTime() {
        return avgResponseTime;
    }

    public double getCpuUtilization() {
        return cpuUtilization;
    }

    public double getThroughput() {
        return throughput;
    }

    public int getTotalTime() {
        return totalTime;
    }

    public int getIdleTime() {
        return idleTime;
    }
}
