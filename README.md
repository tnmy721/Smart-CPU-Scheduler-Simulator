# 🧠 Smart CPU Scheduling Simulator

A high-fidelity CPU Scheduling Simulator written in Java that combines a classic Command Line Interface (CLI) with a modern, interactive Web GUI Dashboard. Simulate, analyze, and compare six core scheduling algorithms in real-time, step through ready queues, export reports, and receive algorithmic insights.

---

## 🚀 Key Features

*   **Algorithmic Coverage**: Implements six standard CPU scheduling algorithms:
    *   First-Come First-Served (FCFS)
    *   Shortest Job First (SJF - Non-Preemptive)
    *   Shortest Remaining Time First (SRTF - Preemptive SJF)
    *   Priority Scheduling (Non-Preemptive)
    *   Priority Scheduling (Preemptive)
    *   Round Robin (RR)
*   **Web Dashboard UI**: A premium dark-themed Single Page Application dashboard styled with modern glassmorphism.
*   **Real-time Analytics Graphs**: Displays interactive comparative charts (powered by Chart.js) for waiting times, turnaround times, response times, CPU utilization, and system throughput.
*   **Automated Comparison Insights**: Identifies the best-performing algorithm for your specific workload and presents a structured narrative trade-off analysis.
*   **Step-by-Step execution visualizer**: An interactive queue animator displaying state transitions (Job Pool ➜ Ready Queue ➜ CPU Core ➜ Terminated) in real-time synchronized with the simulation clock.
*   **Performance Report Exports**:
    *   **PDF**: Styles a print-friendly report sheet (hides inputs and interactive controllers).
    *   **CSV**: Downloads tabular metrics.
    *   **JSON**: Exports raw simulation output data.

---

## 🛠️ Technology Stack

*   **Backend**: Java SE (standard HTTP server package `com.sun.net.httpserver` - requires **zero** external library dependencies).
*   **Frontend**: Vanilla HTML5, CSS3, JavaScript (ES6+), FontAwesome icons, and Chart.js (via CDN).

---

## 📂 Project Structure

```
├── bin/                    # Compiled class files (ignored in Git)
├── src/
│   ├── Main.java           # Simulator CLI Entry point & Web UI Server trigger
│   ├── engine/
│   │   └── SimulationEngine.java    # Deep-clones and runs simulations
│   ├── model/
│   │   ├── Process.java             # Process attributes & runtime states
│   │   └── GanttBlock.java          # Gantt Chart timeline intervals
│   ├── renderer/
│   │   └── GanttChartPrinter.java   # CLI-based text Gantt formatter
│   ├── scheduler/
│   │   ├── Scheduler.java           # Base algorithm interface
│   │   ├── FCFSScheduler.java
│   │   ├── SJFScheduler.java
│   │   ├── PriorityScheduler.java
│   │   └── RoundRobinScheduler.java
│   ├── stats/
│   │   └── StatisticsCalculator.java# CPU & performance metrics computer
│   └── web/
│       └── WebServer.java           # Embedded API & static file server
├── web/
│   ├── index.html          # Web dashboard layout
│   ├── style.css           # Custom styles & media queries
│   └── script.js           # Client-side simulator logic & charts
├── run.bat                 # Windows build and run utility script
└── README.md               # Project documentation
```

---

## 💻 Getting Started

### Prerequisites
- Java Development Kit (JDK) 8 or higher.
- Git (optional, for version control).

### Running on Windows (Automated Batch)
Simply double-click the `run.bat` file in the project root, or execute:
```cmd
run.bat
```
This automatically compiles your files to `bin/` and launches the application.

### Compilation and Execution (Manual)
To compile the project from the root folder:
```bash
javac -d bin -sourcepath src src\Main.java
```
To run the CLI application:
```bash
java -cp bin Main
```

---

## 🌐 Launching the Web UI Dashboard
1. Run the simulator using either of the methods above.
2. Select option `[11] Start Web UI Dashboard Server` in the console menu.
3. Open your browser and navigate to:
   👉 **`http://localhost:8080`** (if port `8080` is in use, the server automatically increments to `8081`, `8082`, etc.).
4. Enter process lists manually, generate a random workload, or load the default textbook sample workload to begin comparing algorithms!
5. To stop the web server and return to the CLI, simply press **Enter** in the console window.
