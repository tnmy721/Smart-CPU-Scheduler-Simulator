import model.Process;
import model.GanttBlock;
import scheduler.*;
import engine.SimulationEngine;
import engine.SimulationEngine.SimulationResult;
import renderer.GanttChartPrinter;
import stats.StatisticsCalculator;
import web.WebServer;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.Scanner;

/**
 * CLI Dashboard and Entry point for the Smart CPU Scheduler Simulator.
 */
public class Main {
    // ANSI Colors for console formatting
    private static final String RESET = "\u001B[0m";
    private static final String BOLD = "\u001B[1m";
    private static final String RED = "\u001B[31m";
    private static final String GREEN = "\u001B[32m";
    private static final String YELLOW = "\u001B[33m";
    private static final String BLUE = "\u001B[34m";
    private static final String CYAN = "\u001B[36m";
    private static final String WHITE = "\u001B[37m";
    private static final String PURPLE = "\u001B[35m";
    private static final String FG_GRAY = "\u001B[90m";
    private static final String BOLD_GREEN = "\u001B[1;32m";
    private static final String BOLD_CYAN = "\u001B[1;36m";
    private static final String BOLD_YELLOW = "\u001B[1;33m";

    private static final Scanner scanner = new Scanner(System.in);
    private static final List<Process> currentProcesses = new ArrayList<>();
    private static final SimulationEngine engine = new SimulationEngine();

    public static void main(String[] args) {
        // Load a standard sample workload initially to save user time
        loadSampleWorkload();
        
        if (args.length > 0 && args[0].equalsIgnoreCase("--server")) {
            System.out.println(BOLD_CYAN + "\n========================================================" + RESET);
            System.out.println(BOLD_CYAN + "     🌐 STARTING WEB UI DASHBOARD SERVER (AUTO)...      " + RESET);
            System.out.println(BOLD_CYAN + "========================================================" + RESET);
            try {
                int port = WebServer.start(8080);
                System.out.println(BOLD_GREEN + "✔ Web Server successfully started!" + RESET);
                System.out.println(BOLD_YELLOW + "👉 Open your browser and go to: http://localhost:" + port + RESET);
                System.out.println(CYAN + "========================================================" + RESET);
                System.out.println("Press Ctrl+C to stop the Web Server.");
                
                // Keep the thread alive while server runs
                Object lock = new Object();
                synchronized (lock) {
                    lock.wait();
                }
            } catch (Exception e) {
                System.out.println(RED + "❌ Failed to start Web Server: " + e.getMessage() + RESET);
                System.exit(1);
            }
        }
        
        while (true) {
            printHeader();
            printMenu();
            System.out.print(BOLD_YELLOW + "Choose an option: " + RESET);
            
            String choiceStr = scanner.nextLine().trim();
            int choice = -1;
            try {
                choice = Integer.parseInt(choiceStr);
            } catch (NumberFormatException e) {
                // Invalid choice, choice remains -1
            }

            switch (choice) {
                case 1:
                    inputProcessesManually();
                    break;
                case 2:
                    generateRandomWorkload();
                    break;
                case 3:
                    loadSampleWorkload();
                    System.out.println(GREEN + "\n✔ Loaded standard sample workload successfully." + RESET);
                    pressEnterToContinue();
                    break;
                case 4:
                    runSingleScheduler(new FCFSScheduler());
                    break;
                case 5:
                    runSingleScheduler(new SJFScheduler(false));
                    break;
                case 6:
                    runSingleScheduler(new SJFScheduler(true));
                    break;
                case 7:
                    runSingleScheduler(new PriorityScheduler(false));
                    break;
                case 8:
                    runSingleScheduler(new PriorityScheduler(true));
                    break;
                case 9:
                    runRoundRobin();
                    break;
                case 10:
                    runComparisonDashboard();
                    break;
                case 11:
                    startWebUIServer();
                    break;
                case 12:
                    System.out.println(BOLD_CYAN + "\nThank you for using Smart CPU Scheduler Simulator! Goodbye.\n" + RESET);
                    System.exit(0);
                    break;
                default:
                    System.out.println(RED + "\n❌ Invalid option. Please enter a number between 1 and 12." + RESET);
                    pressEnterToContinue();
            }
        }
    }

    private static void printHeader() {
        System.out.println();
        System.out.println(CYAN + "====================================================================" + RESET);
        System.out.println(BOLD_CYAN + "               🧠 SMART CPU SCHEDULER SIMULATOR 🖥️                  " + RESET);
        System.out.println(CYAN + "====================================================================" + RESET);
        printCurrentProcesses();
    }

    private static void printMenu() {
        System.out.println(BOLD + "Workload Management:" + RESET);
        System.out.println("  [1] Input Processes Manually");
        System.out.println("  [2] Generate Random Workload");
        System.out.println("  [3] Load Textbook Sample Workload");
        System.out.println(BOLD + "\nRun Individual Scheduling Algorithms:" + RESET);
        System.out.println("  [4] First-Come First-Served (FCFS)");
        System.out.println("  [5] Shortest Job First (SJF - Non-Preemptive)");
        System.out.println("  [6] Shortest Remaining Time First (SRTF - Preemptive SJF)");
        System.out.println("  [7] Priority Scheduling (Non-Preemptive)");
        System.out.println("  [8] Priority Scheduling (Preemptive)");
        System.out.println("  [9] Round Robin (RR)");
        System.out.println(BOLD + "\nAdvanced Analysis:" + RESET);
        System.out.println("  [10] " + BOLD_GREEN + "📊 Run Comparative Analysis Dashboard" + RESET);
        System.out.println("  [11] " + BOLD_GREEN + "🌐 Start Web UI Dashboard Server" + RESET);
        System.out.println("  [12] Exit");
        System.out.println(CYAN + "--------------------------------------------------------------------" + RESET);
    }

    private static void printCurrentProcesses() {
        if (currentProcesses.isEmpty()) {
            System.out.println(RED + "⚠️  No processes loaded. Please load or create processes." + RESET);
        } else {
            System.out.println(BOLD + "Current Loaded Processes (" + currentProcesses.size() + "):" + RESET);
            System.out.println("+-----+--------------+------------+----------+");
            System.out.println("| PID | Arrival Time | Burst Time | Priority |");
            System.out.println("+-----+--------------+------------+----------+");
            for (Process p : currentProcesses) {
                System.out.printf("| %-3s | %12d | %10d | %8d |%n",
                        p.getPid(), p.getArrivalTime(), p.getBurstTime(), p.getPriority());
            }
            System.out.println("+-----+--------------+------------+----------+");
        }
    }

    private static void loadSampleWorkload() {
        currentProcesses.clear();
        currentProcesses.add(new Process("P1", 0, 8, 3));
        currentProcesses.add(new Process("P2", 1, 4, 1));
        currentProcesses.add(new Process("P3", 2, 9, 4));
        currentProcesses.add(new Process("P4", 3, 5, 2));
        currentProcesses.add(new Process("P5", 4, 2, 5));
    }

    private static void inputProcessesManually() {
        System.out.println(BOLD + "\n--- Manual Process Entry ---" + RESET);
        System.out.print("Enter number of processes: ");
        int num = 0;
        try {
            num = Integer.parseInt(scanner.nextLine().trim());
        } catch (NumberFormatException e) {
            System.out.println(RED + "Invalid number. Aborting process entry." + RESET);
            pressEnterToContinue();
            return;
        }

        if (num <= 0) {
            System.out.println(RED + "Number of processes must be greater than zero. Aborting." + RESET);
            pressEnterToContinue();
            return;
        }

        currentProcesses.clear();
        for (int i = 1; i <= num; i++) {
            System.out.println("\nProcess #" + i + " Details:");
            String pid = "P" + i;
            
            int at = promptInt("  Arrival Time: ");
            int bt = promptInt("  Burst Time (must be > 0): ");
            while (bt <= 0) {
                System.out.println(RED + "  Burst time must be greater than 0." + RESET);
                bt = promptInt("  Burst Time (must be > 0): ");
            }
            int priority = promptInt("  Priority (lower number = higher priority): ");
            
            currentProcesses.add(new Process(pid, at, bt, priority));
        }
        System.out.println(GREEN + "\n✔ Process list successfully created." + RESET);
        pressEnterToContinue();
    }

    private static void generateRandomWorkload() {
        System.out.println(BOLD + "\n--- Random Workload Generator ---" + RESET);
        int num = promptInt("Enter number of processes (recommend 3 to 6): ");
        if (num <= 0) {
            System.out.println(RED + "Must generate at least 1 process. Aborting." + RESET);
            pressEnterToContinue();
            return;
        }

        Random rand = new Random();
        currentProcesses.clear();

        for (int i = 1; i <= num; i++) {
            String pid = "P" + i;
            int at = rand.nextInt(8); // arrival time between 0 and 7
            int bt = rand.nextInt(12) + 1; // burst time between 1 and 12
            int priority = rand.nextInt(5) + 1; // priority between 1 and 5
            
            currentProcesses.add(new Process(pid, at, bt, priority));
        }

        System.out.println(GREEN + "\n✔ Generated " + num + " random processes successfully." + RESET);
        pressEnterToContinue();
    }

    private static void runSingleScheduler(Scheduler scheduler) {
        if (currentProcesses.isEmpty()) {
            System.out.println(RED + "\n❌ No processes to simulate. Please load or add processes first." + RESET);
            pressEnterToContinue();
            return;
        }

        System.out.println(BOLD_CYAN + "\n========================================================" + RESET);
        System.out.println(BOLD_CYAN + " RUNNING: " + scheduler.getName() + RESET);
        System.out.println(BOLD_CYAN + "========================================================" + RESET);

        SimulationResult result = engine.runSimulation(scheduler, currentProcesses);

        // Print visual Gantt chart
        System.out.println(BOLD + "CPU Execution Gantt Chart Timeline:" + RESET);
        GanttChartPrinter.print(result.getGanttChart());

        // Print final stats table
        System.out.println(BOLD + "Process Schedule Details:" + RESET);
        System.out.println("+-----+--------------+------------+----------+-----------------+-----------------+--------------+---------------+");
        System.out.println("| PID | Arrival Time | Burst Time | Priority | Completion Time | Turnaround Time | Waiting Time | Response Time |");
        System.out.println("+-----+--------------+------------+----------+-----------------+-----------------+--------------+---------------+");
        for (Process p : result.getProcesses()) {
            System.out.printf("| %-3s | %12d | %10d | %8d | %15d | %15d | %12d | %13d |%n",
                    p.getPid(), p.getArrivalTime(), p.getBurstTime(), p.getPriority(),
                    p.getCompletionTime(), p.getTurnaroundTime(), p.getWaitingTime(), p.getResponseTime());
        }
        System.out.println("+-----+--------------+------------+----------+-----------------+-----------------+--------------+---------------+");

        // Print summary statistics
        StatisticsCalculator stats = result.getStats();
        System.out.println(BOLD + "\nSimulation Diagnostics Summary:" + RESET);
        System.out.printf("  • Total Simulation Duration: %d units%n", stats.getTotalTime());
        System.out.printf("  • Total CPU Idle Duration  : %d units%n", stats.getIdleTime());
        System.out.printf("  • CPU Utilization          : " + BOLD_GREEN + "%.2f%%%n" + RESET, stats.getCpuUtilization());
        System.out.printf("  • Throughput               : %.4f processes/unit time%n", stats.getThroughput());
        System.out.printf("  • Average Waiting Time     : " + BOLD_YELLOW + "%.2f units%n" + RESET, stats.getAvgWaitingTime());
        System.out.printf("  • Average Turnaround Time  : %.2f units%n", stats.getAvgTurnaroundTime());
        System.out.printf("  • Average Response Time    : %.2f units%n", stats.getAvgResponseTime());

        pressEnterToContinue();
    }

    private static void runRoundRobin() {
        if (currentProcesses.isEmpty()) {
            System.out.println(RED + "\n❌ No processes to simulate. Please load or add processes first." + RESET);
            pressEnterToContinue();
            return;
        }

        System.out.print("\nEnter Time Quantum (integer > 0): ");
        int quantum = 0;
        try {
            quantum = Integer.parseInt(scanner.nextLine().trim());
        } catch (NumberFormatException e) {
            System.out.println(RED + "Invalid quantum input. RR simulation aborted." + RESET);
            pressEnterToContinue();
            return;
        }

        if (quantum <= 0) {
            System.out.println(RED + "Time quantum must be greater than 0. RR simulation aborted." + RESET);
            pressEnterToContinue();
            return;
        }

        runSingleScheduler(new RoundRobinScheduler(quantum));
    }

    private static void runComparisonDashboard() {
        if (currentProcesses.isEmpty()) {
            System.out.println(RED + "\n❌ No processes to compare. Please load or add processes first." + RESET);
            pressEnterToContinue();
            return;
        }

        System.out.print("\nEnter Time Quantum for Round Robin (recommend 2 or 3): ");
        int quantum = 2;
        try {
            quantum = Integer.parseInt(scanner.nextLine().trim());
            if (quantum <= 0) {
                System.out.println(RED + "Invalid quantum. Defaulting to 2." + RESET);
                quantum = 2;
            }
        } catch (NumberFormatException e) {
            System.out.println(RED + "Invalid input. Defaulting to 2." + RESET);
        }

        List<Scheduler> schedulers = new ArrayList<>();
        schedulers.add(new FCFSScheduler());
        schedulers.add(new SJFScheduler(false));
        schedulers.add(new SJFScheduler(true));
        schedulers.add(new PriorityScheduler(false));
        schedulers.add(new PriorityScheduler(true));
        schedulers.add(new RoundRobinScheduler(quantum));

        List<SimulationResult> results = new ArrayList<>();
        for (Scheduler s : schedulers) {
            results.add(engine.runSimulation(s, currentProcesses));
        }

        System.out.println(BOLD_CYAN + "\n==========================================================================" + RESET);
        System.out.println(BOLD_CYAN + "         📊 COMPARATIVE SCHEDULING ALGORITHM DASHBOARD                    " + RESET);
        System.out.println(BOLD_CYAN + "==========================================================================" + RESET);
        System.out.println("Current workload contains " + currentProcesses.size() + " processes.");
        System.out.println();

        System.out.println("+-----------------------------------------+----------+----------+----------+--------------+------------+");
        System.out.println("| Algorithm Name                          | Avg WT   | Avg TAT  | Avg RT   | CPU Util (%) | Throughput |");
        System.out.println("+-----------------------------------------+----------+----------+----------+--------------+------------+");

        double minAvgWT = Double.MAX_VALUE;
        String bestAlgorithm = "";
        SimulationResult bestResult = null;

        for (SimulationResult res : results) {
            StatisticsCalculator stats = res.getStats();
            double avgWT = stats.getAvgWaitingTime();
            
            // Find algorithm with minimum waiting time
            if (avgWT < minAvgWT) {
                minAvgWT = avgWT;
                bestAlgorithm = res.getSchedulerName();
                bestResult = res;
            }

            System.out.printf("| %-39s | %8.2f | %8.2f | %8.2f | %11.2f%% | %10.4f |%n",
                    res.getSchedulerName(),
                    stats.getAvgWaitingTime(),
                    stats.getAvgTurnaroundTime(),
                    stats.getAvgResponseTime(),
                    stats.getCpuUtilization(),
                    stats.getThroughput());
        }
        System.out.println("+-----------------------------------------+----------+----------+----------+--------------+------------+");

        System.out.println("\n" + BOLD_GREEN + "🏆 ANALYSIS RECOMENDATION:" + RESET);
        System.out.printf("Based on " + BOLD + "Average Waiting Time" + RESET + ", the best scheduling algorithm for this workload is: " + BOLD_GREEN + "%s" + RESET + " (Avg WT: %.2f units).%n",
                bestAlgorithm, minAvgWT);

        if (bestResult != null) {
            System.out.println("\n" + BOLD + "Winning Schedule Gantt Chart (" + bestResult.getSchedulerName() + "):" + RESET);
            GanttChartPrinter.print(bestResult.getGanttChart());
        }

        pressEnterToContinue();
    }

    private static int promptInt(String prompt) {
        while (true) {
            System.out.print(prompt);
            try {
                return Integer.parseInt(scanner.nextLine().trim());
            } catch (NumberFormatException e) {
                System.out.println(RED + "  Invalid integer. Try again." + RESET);
            }
        }
    }

    private static void pressEnterToContinue() {
        System.out.print(FG_GRAY + "\nPress Enter to continue..." + RESET);
        scanner.nextLine();
    }

    private static void startWebUIServer() {
        System.out.println(BOLD_CYAN + "\n========================================================" + RESET);
        System.out.println(BOLD_CYAN + "     🌐 STARTING WEB UI DASHBOARD SERVER...             " + RESET);
        System.out.println(BOLD_CYAN + "========================================================" + RESET);
        try {
            int port = WebServer.start(8080);
            System.out.println(BOLD_GREEN + "✔ Web Server successfully started!" + RESET);
            System.out.println(BOLD_YELLOW + "👉 Open your browser and go to: http://localhost:" + port + RESET);
            System.out.println(CYAN + "========================================================" + RESET);
            System.out.print("Press Enter to stop the Web Server and return to CLI menu...");
            scanner.nextLine();
            WebServer.stop();
            System.out.println(GREEN + "✔ Web Server stopped. Returning to menu." + RESET);
        } catch (Exception e) {
            System.out.println(RED + "❌ Failed to start Web Server: " + e.getMessage() + RESET);
        }
        pressEnterToContinue();
    }
}
