package engine;

import model.GanttBlock;
import model.Process;
import scheduler.Scheduler;
import stats.StatisticsCalculator;

import java.util.ArrayList;
import java.util.List;

/**
 * Coordinates CPU scheduling simulations, managing deep copies of data,
 * scheduler invocation, and result encapsulation.
 */
public class SimulationEngine {

    /**
     * Helper method to clone a list of processes to avoid side effects between simulations.
     */
    public static List<Process> cloneProcesses(List<Process> source) {
        List<Process> clone = new ArrayList<>();
        for (Process p : source) {
            clone.add(new Process(p));
        }
        return clone;
    }

    /**
     * Executes the scheduler on a copy of the processes and computes performance statistics.
     */
    public SimulationResult runSimulation(Scheduler scheduler, List<Process> inputProcesses) {
        List<Process> clonedProcesses = cloneProcesses(inputProcesses);
        
        // Execute scheduling
        List<GanttBlock> ganttChart = scheduler.schedule(clonedProcesses);
        
        // Calculate statistics
        StatisticsCalculator stats = new StatisticsCalculator(clonedProcesses, ganttChart);
        
        return new SimulationResult(
            scheduler.getName(),
            clonedProcesses,
            ganttChart,
            stats
        );
    }

    /**
     * Class representing the outcome of a simulation run.
     */
    public static class SimulationResult {
        private final String schedulerName;
        private final List<Process> processes;
        private final List<GanttBlock> ganttChart;
        private final StatisticsCalculator stats;

        public SimulationResult(String schedulerName, List<Process> processes, List<GanttBlock> ganttChart, StatisticsCalculator stats) {
            this.schedulerName = schedulerName;
            this.processes = processes;
            this.ganttChart = ganttChart;
            this.stats = stats;
        }

        public String getSchedulerName() {
            return schedulerName;
        }

        public List<Process> getProcesses() {
            return processes;
        }

        public List<GanttBlock> getGanttChart() {
            return ganttChart;
        }

        public StatisticsCalculator getStats() {
            return stats;
        }
    }
}
