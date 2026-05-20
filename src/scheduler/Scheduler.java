package scheduler;

import model.GanttBlock;
import model.Process;
import java.util.List;

/**
 * Interface that all CPU scheduling algorithms must implement.
 */
public interface Scheduler {
    /**
     * Executes the scheduling algorithm on the provided processes.
     * Modifies the Process objects to populate completionTime, waitingTime,
     * turnaroundTime, and responseTime.
     * 
     * @param processes List of processes to schedule.
     * @return List of GanttBlock objects representing the execution timeline.
     */
    List<GanttBlock> schedule(List<Process> processes);

    /**
     * Returns the name of the scheduling algorithm.
     */
    String getName();
}
