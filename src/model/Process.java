package model;

/**
 * Represents a process in the CPU scheduling simulation.
 * Holds process details, remaining burst time, and computed performance metrics.
 */
public class Process {
    private String pid;
    private int arrivalTime;
    private int burstTime;
    private int priority; // Lower value represents higher priority
    
    // Dynamic tracking variables
    private int remainingTime;
    private int completionTime;
    private int waitingTime;
    private int turnaroundTime;
    private int responseTime = -1; // -1 indicates CPU has not yet started this process

    /**
     * Constructor for a new process.
     */
    public Process(String pid, int arrivalTime, int burstTime, int priority) {
        this.pid = pid;
        this.arrivalTime = arrivalTime;
        this.burstTime = burstTime;
        this.priority = priority;
        this.remainingTime = burstTime;
    }

    /**
     * Copy constructor (deep copy) for running simulations multiple times.
     */
    public Process(Process other) {
        this.pid = other.pid;
        this.arrivalTime = other.arrivalTime;
        this.burstTime = other.burstTime;
        this.priority = other.priority;
        this.remainingTime = other.remainingTime;
        this.completionTime = other.completionTime;
        this.waitingTime = other.waitingTime;
        this.turnaroundTime = other.turnaroundTime;
        this.responseTime = other.responseTime;
    }

    // Getters and Setters
    public String getPid() {
        return pid;
    }

    public int getArrivalTime() {
        return arrivalTime;
    }

    public int getBurstTime() {
        return burstTime;
    }

    public int getPriority() {
        return priority;
    }

    public int getRemainingTime() {
        return remainingTime;
    }

    public void setRemainingTime(int remainingTime) {
        this.remainingTime = remainingTime;
    }

    public void decrementRemainingTime() {
        if (this.remainingTime > 0) {
            this.remainingTime--;
        }
    }

    public int getCompletionTime() {
        return completionTime;
    }

    public void setCompletionTime(int completionTime) {
        this.completionTime = completionTime;
    }

    public int getWaitingTime() {
        return waitingTime;
    }

    public void setWaitingTime(int waitingTime) {
        this.waitingTime = waitingTime;
    }

    public int getTurnaroundTime() {
        return turnaroundTime;
    }

    public void setTurnaroundTime(int turnaroundTime) {
        this.turnaroundTime = turnaroundTime;
    }

    public int getResponseTime() {
        return responseTime;
    }

    public void setResponseTime(int responseTime) {
        this.responseTime = responseTime;
    }

    @Override
    public String toString() {
        return String.format("Process[PID=%s, AT=%d, BT=%d, Priority=%d, CT=%d, WT=%d, TAT=%d, RT=%d]",
                pid, arrivalTime, burstTime, priority, completionTime, waitingTime, turnaroundTime, responseTime);
    }
}
