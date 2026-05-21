/* ==========================================================================
   🧠 SMART CPU SCHEDULER SIMULATOR LOGIC
   ========================================================================== */

// Global State
let processes = [];
let lastSingleResult = null;
let lastComparisonResults = null;
let currentTab = 'compare';

// Visualizer State
let visClock = 0;
let visInterval = null;
let visIsPlaying = false;
let visSpeed = 800; // ms per tick

// Chart Instances (to destroy and rebuild)
let chartMetrics = null;
let chartEfficiency = null;

// DOM Elements
document.addEventListener('DOMContentLoaded', () => {
    // Tab switching
    setupTabs();

    // Workload Actions
    document.getElementById('btn-load-sample').addEventListener('click', loadSampleWorkload);
    document.getElementById('btn-gen-random').addEventListener('click', generateRandomWorkload);
    document.getElementById('btn-clear-workload').addEventListener('click', clearWorkload);

    // Form Submits
    document.getElementById('add-process-form').addEventListener('submit', handleAddProcess);

    // Run Sim Buttons
    document.getElementById('btn-run-single').addEventListener('click', runSingleSimulation);
    document.getElementById('tab-btn-compare').addEventListener('click', runComparisonSimulation);
    
    // Playback Controls
    document.getElementById('btn-vis-reset').addEventListener('click', visReset);
    document.getElementById('btn-vis-prev').addEventListener('click', visStepPrev);
    document.getElementById('btn-vis-play').addEventListener('click', visTogglePlay);
    document.getElementById('btn-vis-next').addEventListener('click', visStepNext);
    
    const speedInput = document.getElementById('vis-speed');
    speedInput.addEventListener('input', (e) => {
        visSpeed = parseInt(e.target.value);
        document.getElementById('vis-speed-label').textContent = `${visSpeed}ms`;
        if (visIsPlaying) {
            visPause();
            visPlay();
        }
    });

    // Exports
    document.getElementById('btn-export-pdf').addEventListener('click', exportPDF);
    document.getElementById('btn-export-csv').addEventListener('click', exportCSV);
    document.getElementById('btn-export-json').addEventListener('click', exportJSON);

    // Load initial sample
    loadSampleWorkload();
});

/* ==========================================================================
   TABS MANAGEMENT
   ========================================================================== */
function setupTabs() {
    const tabCompare = document.getElementById('tab-btn-compare');
    const tabSingle = document.getElementById('tab-btn-single');
    const contentCompare = document.getElementById('tab-content-compare');
    const contentSingle = document.getElementById('tab-content-single');

    tabCompare.addEventListener('click', () => {
        currentTab = 'compare';
        tabCompare.classList.add('active');
        tabSingle.classList.remove('active');
        contentCompare.classList.add('active-content');
        contentSingle.classList.remove('active-content');
        runComparisonSimulation();
    });

    tabSingle.addEventListener('click', () => {
        currentTab = 'single';
        tabSingle.classList.add('active');
        tabCompare.classList.remove('active');
        contentSingle.classList.add('active-content');
        contentCompare.classList.remove('active-content');
        runSingleSimulation();
    });
}

/* ==========================================================================
   WORKLOAD ACTIONS & RENDERING
   ========================================================================== */
function loadSampleWorkload() {
    fetch('/api/sample')
        .then(res => res.json())
        .then(data => {
            processes = data;
            renderWorkload();
            triggerAutoSim();
        })
        .catch(err => {
            console.error("Error fetching sample workload:", err);
            // Fallback locally if server is offline
            processes = [
                { pid: 'P1', arrivalTime: 0, burstTime: 8, priority: 3 },
                { pid: 'P2', arrivalTime: 1, burstTime: 4, priority: 1 },
                { pid: 'P3', arrivalTime: 2, burstTime: 9, priority: 4 },
                { pid: 'P4', arrivalTime: 3, burstTime: 5, priority: 2 },
                { pid: 'P5', arrivalTime: 4, burstTime: 2, priority: 5 }
            ];
            renderWorkload();
            triggerAutoSim();
        });
}

function generateRandomWorkload() {
    processes = [];
    const count = Math.floor(Math.random() * 4) + 3; // 3 to 6 processes
    for (let i = 1; i <= count; i++) {
        processes.push({
            pid: `P${i}`,
            arrivalTime: Math.floor(Math.random() * 8), // 0 to 7
            burstTime: Math.floor(Math.random() * 10) + 1, // 1 to 10
            priority: Math.floor(Math.random() * 5) + 1 // 1 to 5
        });
    }
    renderWorkload();
    triggerAutoSim();
}

function clearWorkload() {
    processes = [];
    renderWorkload();
    resetOverviewMetrics();
    // Clear outputs
    document.getElementById('comparison-table-tbody').innerHTML = '';
    document.getElementById('all-gantt-stack').innerHTML = '';
    document.getElementById('single-table-tbody').innerHTML = '<tr><td colspan="8" class="text-center text-muted">No simulation data available</td></tr>';
    document.getElementById('single-gantt-chart-container').innerHTML = '<div class="gantt-chart-placeholder">Run simulation to display Gantt timeline</div>';
    visReset();
    if (chartMetrics) chartMetrics.destroy();
    if (chartEfficiency) chartEfficiency.destroy();
    chartMetrics = null;
    chartEfficiency = null;
}

function handleAddProcess(e) {
    e.preventDefault();
    const pid = document.getElementById('pid-input').value.trim();
    const arrivalTime = parseInt(document.getElementById('arrival-input').value);
    const burstTime = parseInt(document.getElementById('burst-input').value);
    const priority = parseInt(document.getElementById('priority-input').value);

    // Validate unique PID
    if (processes.some(p => p.pid.toLowerCase() === pid.toLowerCase())) {
        alert("Process ID must be unique!");
        return;
    }

    processes.push({ pid, arrivalTime, burstTime, priority });
    
    // Increment PID input value for convenience (e.g. P6 -> P7)
    const pidMatch = pid.match(/^([a-zA-Z]+)(\d+)$/);
    if (pidMatch) {
        const prefix = pidMatch[1];
        const num = parseInt(pidMatch[2]) + 1;
        document.getElementById('pid-input').value = prefix + num;
    } else {
        document.getElementById('pid-input').value = '';
    }

    renderWorkload();
    triggerAutoSim();
}

function deleteProcess(index) {
    processes.splice(index, 1);
    renderWorkload();
    triggerAutoSim();
}

function renderWorkload() {
    const tbody = document.getElementById('processes-list-tbody');
    tbody.innerHTML = '';

    processes.sort((a, b) => a.arrivalTime - b.arrivalTime || a.pid.localeCompare(b.pid));

    processes.forEach((p, idx) => {
        const tr = document.createElement('tr');
        tr.innerHTML = `
            <td><strong>${escapeHtml(p.pid)}</strong></td>
            <td>${p.arrivalTime}</td>
            <td>${p.burstTime}</td>
            <td>${p.priority}</td>
            <td>
                <button class="btn-icon-danger" onclick="deleteProcess(${idx})">
                    <i class="fa-solid fa-trash"></i>
                </button>
            </td>
        `;
        tbody.appendChild(tr);
    });

    document.getElementById('process-count-badge').textContent = processes.length;
}

function triggerAutoSim() {
    if (processes.length === 0) return;
    if (currentTab === 'compare') {
        runComparisonSimulation();
    } else {
        runSingleSimulation();
    }
}

/* ==========================================================================
   SIMULATION RUNNERS
   ========================================================================== */
function runSingleSimulation() {
    if (processes.length === 0) {
        alert("Please load or add processes first!");
        return;
    }

    const algo = document.getElementById('algorithm-select').value;
    const quantum = parseInt(document.getElementById('quantum-input').value) || 2;

    const payload = {
        algorithm: algo,
        quantum: quantum,
        processes: processes
    };

    fetch('/api/simulate', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify(payload)
    })
    .then(res => res.json())
    .then(result => {
        lastSingleResult = result;
        renderSingleResults(result);
    })
    .catch(err => {
        console.error("Error executing single simulation:", err);
    });
}

function runComparisonSimulation() {
    if (processes.length === 0) {
        return;
    }

    const quantum = parseInt(document.getElementById('quantum-input').value) || 2;
    const payload = {
        quantum: quantum,
        processes: processes
    };

    fetch('/api/compare', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify(payload)
    })
    .then(res => res.json())
    .then(results => {
        lastComparisonResults = results;
        renderComparisonResults(results);
    })
    .catch(err => {
        console.error("Error executing comparative analysis:", err);
    });
}

/* ==========================================================================
   RENDERERS: SINGLE ALGORITHM
   ========================================================================== */
function renderSingleResults(result) {
    // 1. Update title
    document.getElementById('active-algorithm-title').textContent = result.schedulerName;

    // 2. Set Overview Metrics Cards
    updateOverviewMetrics(result.stats);

    // 3. Render Gantt Chart
    const ganttContainer = document.getElementById('single-gantt-chart-container');
    ganttContainer.innerHTML = '';
    
    const wrapper = document.createElement('div');
    wrapper.className = 'gantt-chart-wrapper';
    
    const totalDuration = result.stats.totalTime;
    result.ganttChart.forEach(block => {
        const pct = (block.duration / totalDuration) * 100;
        const colorClass = block.pid.toLowerCase() === 'idle' ? 'p-color-idle' : `p-color-${getProcessColorIndex(block.pid)}`;
        
        const blockDiv = document.createElement('div');
        blockDiv.className = `gantt-block ${colorClass}`;
        blockDiv.style.width = `${pct}%`;
        blockDiv.innerHTML = `
            <span>${escapeHtml(block.pid)}</span>
            <span class="block-time-start">${block.startTime}</span>
            <span class="block-time-end">${block.endTime}</span>
        `;
        blockDiv.title = `${block.pid}: ${block.startTime} to ${block.endTime} (${block.duration} units)`;
        wrapper.appendChild(blockDiv);
    });
    ganttContainer.appendChild(wrapper);

    // 4. Fill Detailed Table
    const tbody = document.getElementById('single-table-tbody');
    tbody.innerHTML = '';
    result.processes.forEach(p => {
        const tr = document.createElement('tr');
        tr.innerHTML = `
            <td><strong>${escapeHtml(p.pid)}</strong></td>
            <td>${p.arrivalTime}</td>
            <td>${p.burstTime}</td>
            <td>${p.priority}</td>
            <td>${p.completionTime}</td>
            <td>${p.turnaroundTime}</td>
            <td>${p.waitingTime}</td>
            <td>${p.responseTime}</td>
        `;
        tbody.appendChild(tr);
    });

    // 5. Initialize the Step Visualizer
    visReset();
}

/* ==========================================================================
   RENDERERS: COMPARATIVE DASHBOARD
   ========================================================================== */
function renderComparisonResults(results) {
    // 1. Find the best overall algorithm (lowest Average Waiting Time)
    let best = results[0];
    results.forEach(res => {
        if (res.stats.avgWaitingTime < best.stats.avgWaitingTime) {
            best = res;
        }
    });

    // Set metrics based on the winning algorithm
    updateOverviewMetrics(best.stats);
    
    // Set winning badge
    const badge = document.getElementById('winning-algorithm-badge');
    badge.textContent = `${best.schedulerName} Winning`;
    
    // 2. Comparative Table
    const tbody = document.getElementById('comparison-table-tbody');
    tbody.innerHTML = '';
    
    results.forEach(res => {
        const isWinner = res.schedulerName === best.schedulerName;
        const tr = document.createElement('tr');
        if (isWinner) tr.style.backgroundColor = 'rgba(16, 185, 129, 0.08)';
        
        tr.innerHTML = `
            <td><strong>${escapeHtml(res.schedulerName)}</strong></td>
            <td>${res.stats.avgWaitingTime.toFixed(2)}</td>
            <td>${res.stats.avgTurnaroundTime.toFixed(2)}</td>
            <td>${res.stats.avgResponseTime.toFixed(2)}</td>
            <td>${res.stats.cpuUtilization.toFixed(2)}%</td>
            <td>${res.stats.throughput.toFixed(4)}</td>
            <td>
                ${isWinner ? '<span class="badge badge-success"><i class="fa-solid fa-trophy"></i> Best</span>' : '<span class="text-muted">Passable</span>'}
            </td>
        `;
        tbody.appendChild(tr);
    });

    // 3. Render all Gantt Charts stack
    const ganttStack = document.getElementById('all-gantt-stack');
    ganttStack.innerHTML = '';

    results.forEach(res => {
        const row = document.createElement('div');
        row.className = 'gantt-row';
        
        const label = document.createElement('div');
        label.className = 'gantt-row-label';
        label.textContent = res.schedulerName;
        row.appendChild(label);
        
        const wrapper = document.createElement('div');
        wrapper.className = 'gantt-chart-wrapper';
        
        const totalDuration = res.stats.totalTime;
        res.ganttChart.forEach(block => {
            const pct = (block.duration / totalDuration) * 100;
            const colorClass = block.pid.toLowerCase() === 'idle' ? 'p-color-idle' : `p-color-${getProcessColorIndex(block.pid)}`;
            
            const blockDiv = document.createElement('div');
            blockDiv.className = `gantt-block ${colorClass}`;
            blockDiv.style.width = `${pct}%`;
            blockDiv.innerHTML = `
                <span>${escapeHtml(block.pid)}</span>
                <span class="block-time-start">${block.startTime}</span>
                <span class="block-time-end">${block.endTime}</span>
            `;
            blockDiv.title = `${block.pid}: ${block.startTime} to ${block.endTime} (${block.duration} units)`;
            wrapper.appendChild(blockDiv);
        });
        
        row.appendChild(wrapper);
        ganttStack.appendChild(row);
    });

    // 4. Update Charts
    buildCharts(results);

    // 5. Generate Insights text
    generateComparisonInsights(results, best);
}

/* ==========================================================================
   CHARTS BUILDER (CHART.JS)
   ========================================================================== */
function buildCharts(results) {
    const labels = results.map(r => r.schedulerName.replace(/Scheduling|Algorithm/gi, '').trim());
    
    // Destroy previous instances
    if (chartMetrics) chartMetrics.destroy();
    if (chartEfficiency) chartEfficiency.destroy();

    // Chart 1: WT, TAT, RT
    const ctxMetrics = document.getElementById('chart-metrics-comparison').getContext('2d');
    chartMetrics = new Chart(ctxMetrics, {
        type: 'bar',
        data: {
            labels: labels,
            datasets: [
                {
                    label: 'Avg Waiting Time',
                    data: results.map(r => r.stats.avgWaitingTime),
                    backgroundColor: 'rgba(99, 102, 241, 0.7)',
                    borderColor: 'rgba(99, 102, 241, 1)',
                    borderWidth: 1
                },
                {
                    label: 'Avg Turnaround Time',
                    data: results.map(r => r.stats.avgTurnaroundTime),
                    backgroundColor: 'rgba(139, 92, 246, 0.7)',
                    borderColor: 'rgba(139, 92, 246, 1)',
                    borderWidth: 1
                },
                {
                    label: 'Avg Response Time',
                    data: results.map(r => r.stats.avgResponseTime),
                    backgroundColor: 'rgba(6, 182, 212, 0.7)',
                    borderColor: 'rgba(6, 182, 212, 1)',
                    borderWidth: 1
                }
            ]
        },
        options: {
            responsive: true,
            maintainAspectRatio: false,
            plugins: {
                legend: { labels: { color: '#94a3b8', font: { family: 'Inter' } } }
            },
            scales: {
                x: { ticks: { color: '#94a3b8' }, grid: { color: 'rgba(255, 255, 255, 0.05)' } },
                y: { ticks: { color: '#94a3b8' }, grid: { color: 'rgba(255, 255, 255, 0.05)' } }
            }
        }
    });

    // Chart 2: CPU Util and Throughput (Dual Y-axes)
    const ctxEff = document.getElementById('chart-efficiency-comparison').getContext('2d');
    chartEfficiency = new Chart(ctxEff, {
        type: 'bar',
        data: {
            labels: labels,
            datasets: [
                {
                    label: 'CPU Utilization (%)',
                    data: results.map(r => r.stats.cpuUtilization),
                    backgroundColor: 'rgba(16, 185, 129, 0.6)',
                    borderColor: 'rgba(16, 185, 129, 1)',
                    borderWidth: 1,
                    yAxisID: 'y'
                },
                {
                    label: 'Throughput (proc/unit)',
                    data: results.map(r => r.stats.throughput),
                    type: 'line',
                    borderColor: '#f59e0b',
                    backgroundColor: '#f59e0b',
                    borderWidth: 2,
                    tension: 0.1,
                    fill: false,
                    yAxisID: 'y1'
                }
            ]
        },
        options: {
            responsive: true,
            maintainAspectRatio: false,
            plugins: {
                legend: { labels: { color: '#94a3b8', font: { family: 'Inter' } } }
            },
            scales: {
                x: { ticks: { color: '#94a3b8' }, grid: { color: 'rgba(255, 255, 255, 0.05)' } },
                y: {
                    type: 'linear',
                    position: 'left',
                    ticks: { color: '#94a3b8' },
                    grid: { color: 'rgba(255, 255, 255, 0.05)' },
                    title: { display: true, text: 'Utilization (%)', color: '#94a3b8' }
                },
                y1: {
                    type: 'linear',
                    position: 'right',
                    ticks: { color: '#94a3b8' },
                    grid: { drawOnChartArea: false },
                    title: { display: true, text: 'Throughput (proc/unit)', color: '#94a3b8' }
                }
            }
        }
    });
}

/* ==========================================================================
   COMPARISON INSIGHTS GENERATOR
   ========================================================================== */
function generateComparisonInsights(results, winner) {
    // Calculate key stats
    let minWT = winner.stats.avgWaitingTime;
    let minRT = results[0].stats.avgResponseTime;
    let responsiveAlgo = results[0].schedulerName;

    results.forEach(res => {
        if (res.stats.avgResponseTime < minRT) {
            minRT = res.stats.avgResponseTime;
            responsiveAlgo = res.schedulerName;
        }
    });

    // Calculate context switches (Gantt Blocks count - 1 for RR)
    const rrResult = results.find(r => r.schedulerName.includes("Round Robin"));
    let rrSwitches = 0;
    if (rrResult) {
        // Context switches is total execution blocks minus idle blocks minus 1
        let nonIdleBlocks = rrResult.ganttChart.filter(b => b.pid.toLowerCase() !== 'idle').length;
        rrSwitches = Math.max(0, nonIdleBlocks - 1);
    }

    // Set highlights values
    document.getElementById('insight-fastest-algo').textContent = winner.schedulerName.replace(/Scheduling/i, '');
    document.getElementById('insight-responsive-algo').textContent = responsiveAlgo.replace(/Scheduling/i, '');
    document.getElementById('insight-rr-switches').textContent = rrSwitches;

    // Generate narrative analysis
    let text = `Based on your loaded workload, the optimal algorithm is <strong>${escapeHtml(winner.schedulerName)}</strong>, which achieves an average waiting time of <strong>${minWT.toFixed(2)} units</strong>. `;
    
    if (winner.schedulerName.includes("Shortest Job First") || winner.schedulerName.includes("Shortest Remaining Time")) {
        text += `SJF/SRTF is optimal for waiting times because it prioritizes shorter processes, avoiding the **Convoy Effect** where long tasks starve short tasks. However, in real operating systems, burst times must be estimated.`;
    } else if (winner.schedulerName.includes("Priority")) {
        text += `Priority scheduling prioritized high-importance tasks first, which is critical for real-time kernels, but could lead to starvation of low-priority processes like P5 if no aging mechanism is present.`;
    } else if (winner.schedulerName.includes("Round Robin")) {
        text += `Round Robin was the best choice here because the time quantum was balanced, ensuring equitable CPU share and minimizing response time for interactive processes.`;
    } else {
        text += `First-Come First-Served (FCFS) was simple, but its performance suffered because longer processes arrived early, blocking subsequent shorter processes.`;
    }

    if (rrResult) {
        text += ` Additionally, Round Robin experienced <strong>${rrSwitches} context switches</strong>, introducing scheduling overhead that is represented visually on the chart stack.`;
    }

    document.getElementById('insights-text').innerHTML = text;
}

/* ==========================================================================
   STEP-BY-STEP SIMULATION ENGINE (TAB 2 VISUALIZER)
   ========================================================================== */
function visReset() {
    visPause();
    visClock = 0;
    document.getElementById('vis-clock').textContent = '0';
    
    const statusEl = document.getElementById('vis-status');
    statusEl.textContent = 'Ready to start';
    statusEl.className = 'status-value idle';
    
    updateVisualizerState(0);
}

function visPlay() {
    if (!lastSingleResult) return;
    visIsPlaying = true;
    const playBtnIcon = document.querySelector('#btn-vis-play i');
    playBtnIcon.className = 'fa-solid fa-pause';
    
    const statusEl = document.getElementById('vis-status');
    statusEl.textContent = 'Simulating...';
    statusEl.className = 'status-value running';

    const maxTime = lastSingleResult.stats.totalTime;

    visInterval = setInterval(() => {
        if (visClock >= maxTime) {
            visPause();
            statusEl.textContent = 'Simulation Finished';
            statusEl.className = 'status-value finished';
            return;
        }
        visClock++;
        updateVisualizerState(visClock);
    }, visSpeed);
}

function visPause() {
    visIsPlaying = false;
    const playBtnIcon = document.querySelector('#btn-vis-play i');
    playBtnIcon.className = 'fa-solid fa-play';
    
    const statusEl = document.getElementById('vis-status');
    if (visClock > 0 && lastSingleResult && visClock < lastSingleResult.stats.totalTime) {
        statusEl.textContent = 'Paused';
        statusEl.className = 'status-value idle';
    }

    if (visInterval) {
        clearInterval(visInterval);
        visInterval = null;
    }
}

function visTogglePlay() {
    if (visIsPlaying) {
        visPause();
    } else {
        if (!lastSingleResult) {
            runSingleSimulation();
            setTimeout(visPlay, 500); // Start after simulation fetches
        } else {
            if (visClock >= lastSingleResult.stats.totalTime) {
                visReset();
            }
            visPlay();
        }
    }
}

function visStepNext() {
    if (!lastSingleResult) return;
    visPause();
    const maxTime = lastSingleResult.stats.totalTime;
    if (visClock < maxTime) {
        visClock++;
        updateVisualizerState(visClock);
    }
}

function visStepPrev() {
    if (!lastSingleResult) return;
    visPause();
    if (visClock > 0) {
        visClock--;
        updateVisualizerState(visClock);
    }
}

function updateVisualizerState(t) {
    if (!lastSingleResult) {
        clearLanes();
        return;
    }

    document.getElementById('vis-clock').textContent = t;

    const processesState = lastSingleResult.processes;
    const ganttChart = lastSingleResult.ganttChart;
    
    const laneJobs = document.getElementById('lane-jobs');
    const laneReady = document.getElementById('lane-ready');
    const laneTerminated = document.getElementById('lane-terminated');
    const cpuSlot = document.getElementById('arena-cpu');

    // Clear lanes
    laneJobs.innerHTML = '';
    laneReady.innerHTML = '';
    laneTerminated.innerHTML = '';
    
    // Find active running process at time `t`
    // A process runs at time `t` if there is a Gantt block starting <= t and ending > t
    let activeBlock = ganttChart.find(b => b.startTime <= t && b.endTime > t);
    
    // Special handling for edge cases at t = totalTime (show final completed state)
    if (t === lastSingleResult.stats.totalTime) {
        activeBlock = null;
    }

    let activePid = activeBlock ? activeBlock.pid : 'Idle';

    // Populate Lanes
    let hasJobs = false;
    let hasReady = false;
    let hasTerminated = false;

    // Track processes and dynamically reconstruct remaining time at clock t
    // To do this accurately:
    // A process's remaining time at time t is: (initial burst time) - (number of units it has executed up to time t)
    processesState.forEach(pDef => {
        const pid = pDef.pid;
        const colorClass = `p-color-${getProcessColorIndex(pid)}`;
        
        // Calculate units run up to time t
        let unitsRun = 0;
        ganttChart.forEach(block => {
            if (block.pid === pid) {
                if (block.endTime <= t) {
                    unitsRun += block.duration;
                } else if (block.startTime < t && block.endTime > t) {
                    unitsRun += (t - block.startTime);
                }
            }
        });
        
        const remTime = pDef.burstTime - unitsRun;
        const isArrived = pDef.arrivalTime <= t;
        const isTerminated = remTime === 0;
        const isRunning = isArrived && !isTerminated && (pid === activePid);

        // Process Node Element
        const node = document.createElement('div');
        node.className = `process-node ${colorClass}`;
        
        if (isTerminated) {
            node.innerHTML = `
                <span class="node-pid">${escapeHtml(pid)}</span>
                <span class="node-details">Done</span>
            `;
            laneTerminated.appendChild(node);
            hasTerminated = true;
        } else if (isRunning) {
            // Handled separately below in CPU Slot, but we don't display it in lanes
        } else if (isArrived) {
            node.innerHTML = `
                <span class="node-pid">${escapeHtml(pid)}</span>
                <span class="node-details">Rem: ${remTime}</span>
            `;
            laneReady.appendChild(node);
            hasReady = true;
        } else {
            node.innerHTML = `
                <span class="node-pid">${escapeHtml(pid)}</span>
                <span class="node-details">Arr: ${pDef.arrivalTime}</span>
            `;
            laneJobs.appendChild(node);
            hasJobs = true;
        }
    });

    // Render empty indicators
    if (!hasJobs) laneJobs.innerHTML = '<div class="empty-lane-text">None</div>';
    if (!hasReady) laneReady.innerHTML = '<div class="empty-lane-text">Queue is empty</div>';
    if (!hasTerminated) laneTerminated.innerHTML = '<div class="empty-lane-text">No processes terminated</div>';

    // CPU Slot Rendering
    if (activePid.toLowerCase() === 'idle' || activePid === 'Idle') {
        cpuSlot.className = 'cpu-slot empty';
        cpuSlot.innerHTML = `
            <i class="fa-solid fa-microchip slot-bg-icon"></i>
            <div class="cpu-slot-content">
                <span class="cpu-idle-text">CPU IDLE</span>
            </div>
        `;
    } else {
        const colorClass = `p-color-${getProcessColorIndex(activePid)}`;
        cpuSlot.className = 'cpu-slot active-running';
        
        // Find current block details to show progress
        const blockStart = activeBlock.startTime;
        const blockDuration = activeBlock.duration;
        const elapsedInBlock = t - blockStart;
        const progressPct = (elapsedInBlock / blockDuration) * 100;

        cpuSlot.innerHTML = `
            <i class="fa-solid fa-microchip slot-bg-icon"></i>
            <div class="cpu-slot-content">
                <div class="cpu-process-block ${colorClass}">${escapeHtml(activePid)}</div>
                <div class="cpu-progress-bar">
                    <div class="cpu-progress-fill" style="width: ${progressPct}%"></div>
                </div>
            </div>
        `;
    }
}

function clearLanes() {
    document.getElementById('lane-jobs').innerHTML = '<div class="empty-lane-text">None</div>';
    document.getElementById('lane-ready').innerHTML = '<div class="empty-lane-text">Queue is empty</div>';
    document.getElementById('lane-terminated').innerHTML = '<div class="empty-lane-text">No processes terminated</div>';
    document.getElementById('arena-cpu').className = 'cpu-slot empty';
    document.getElementById('arena-cpu').innerHTML = `
        <i class="fa-solid fa-microchip slot-bg-icon"></i>
        <div class="cpu-slot-content"><span class="cpu-idle-text">CPU IDLE</span></div>
    `;
}

/* ==========================================================================
   METRIC CARD HELPERS
   ========================================================================== */
function updateOverviewMetrics(stats) {
    document.getElementById('metric-avg-wt').innerHTML = `${stats.avgWaitingTime.toFixed(2)} <span class="unit">units</span>`;
    document.getElementById('metric-avg-tat').innerHTML = `${stats.avgTurnaroundTime.toFixed(2)} <span class="unit">units</span>`;
    document.getElementById('metric-avg-rt').innerHTML = `${stats.avgResponseTime.toFixed(2)} <span class="unit">units</span>`;
    document.getElementById('metric-cpu-util').textContent = `${stats.cpuUtilization.toFixed(2)}%`;
    document.getElementById('metric-throughput').innerHTML = `${stats.throughput.toFixed(4)} <span class="sub">proc/unit</span>`;
}

function resetOverviewMetrics() {
    document.getElementById('metric-avg-wt').innerHTML = `0.00 <span class="unit">units</span>`;
    document.getElementById('metric-avg-tat').innerHTML = `0.00 <span class="unit">units</span>`;
    document.getElementById('metric-avg-rt').innerHTML = `0.00 <span class="unit">units</span>`;
    document.getElementById('metric-cpu-util').textContent = `0.00%`;
    document.getElementById('metric-throughput').innerHTML = `0.0000 <span class="sub">proc/unit</span>`;
}

/* ==========================================================================
   GENERAL UTILITIES
   ========================================================================== */
function getProcessColorIndex(pid) {
    // Map PID to index 1..8
    const num = pid.replace(/\D/g, '');
    if (num) {
        return ((parseInt(num) - 1) % 8) + 1;
    }
    // Fallback: character sum hashing
    let sum = 0;
    for (let i = 0; i < pid.length; i++) sum += pid.charCodeAt(i);
    return (sum % 8) + 1;
}

function escapeHtml(str) {
    if (!str) return '';
    return str.replace(/&/g, '&amp;')
              .replace(/</g, '&lt;')
              .replace(/>/g, '&gt;')
              .replace(/"/g, '&quot;')
              .replace(/'/g, '&#039;');
}

/* ==========================================================================
   EXPORTS (PDF / CSV / JSON)
   ========================================================================== */
function exportPDF() {
    // Set timestamp
    const now = new Date();
    document.getElementById('report-timestamp').textContent = `Generated on: ${now.toLocaleDateString()} at ${now.toLocaleTimeString()}`;
    window.print();
}

function exportCSV() {
    let resultsToExport = lastComparisonResults || (lastSingleResult ? [lastSingleResult] : null);
    if (!resultsToExport) {
        alert("No simulation data to export! Please run simulations first.");
        return;
    }

    let csv = "Algorithm,Avg Waiting Time,Avg Turnaround Time,Avg Response Time,CPU Utilization (%),Throughput\n";
    resultsToExport.forEach(r => {
        csv += `"${r.schedulerName}",${r.stats.avgWaitingTime.toFixed(4)},${r.stats.avgTurnaroundTime.toFixed(4)},${r.stats.avgResponseTime.toFixed(4)},${r.stats.cpuUtilization.toFixed(4)},${r.stats.throughput.toFixed(6)}\n`;
    });

    const blob = new Blob([csv], { type: 'text/csv;charset=utf-8;' });
    const link = document.createElement("a");
    link.href = URL.createObjectURL(blob);
    link.setAttribute("download", "cpu_scheduler_performance_report.csv");
    document.body.appendChild(link);
    link.click();
    document.body.removeChild(link);
}

function exportJSON() {
    let resultsToExport = lastComparisonResults || (lastSingleResult ? [lastSingleResult] : null);
    if (!resultsToExport) {
        alert("No simulation data to export! Please run simulations first.");
        return;
    }

    const dataStr = "data:text/json;charset=utf-8," + encodeURIComponent(JSON.stringify(resultsToExport, null, 4));
    const link = document.createElement("a");
    link.setAttribute("href", dataStr);
    link.setAttribute("download", "cpu_scheduler_simulation_raw.json");
    document.body.appendChild(link);
    link.click();
    document.body.removeChild(link);
}
