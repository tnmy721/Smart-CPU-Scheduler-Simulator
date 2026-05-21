package web;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpServer;
import engine.SimulationEngine;
import engine.SimulationEngine.SimulationResult;
import model.GanttBlock;
import model.Process;
import scheduler.*;
import stats.StatisticsCalculator;

import java.io.BufferedReader;
import java.io.File;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;

/**
 * Built-in HTTP Web Server for the CPU Scheduler Simulation Web GUI Dashboard.
 * Serves frontend static files and handles JSON API requests.
 */
public class WebServer {
    private static HttpServer server;
    private static final SimulationEngine engine = new SimulationEngine();

    /**
     * Starts the HTTP Server on the specified port.
     * If the port is busy, it auto-increments and tries to find a free port.
     * Returns the port the server was started on.
     */
    public static int start(int startPort) throws IOException {
        int port = startPort;
        while (true) {
            try {
                server = HttpServer.create(new InetSocketAddress(port), 0);
                break;
            } catch (IOException e) {
                if (port >= startPort + 100) {
                    throw e; // Give up after 100 ports
                }
                port++;
            }
        }

        // Context handlers
        server.createContext("/api/sample", new SampleHandler());
        server.createContext("/api/simulate", new SimulateHandler());
        server.createContext("/api/compare", new CompareHandler());
        server.createContext("/", new StaticFileHandler());

        server.setExecutor(null); // default executor
        server.start();
        return port;
    }

    /**
     * Stops the HTTP Server.
     */
    public static void stop() {
        if (server != null) {
            server.stop(0);
        }
    }

    // --- HTTP HANDLERS ---

    static class StaticFileHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            String path = exchange.getRequestURI().getPath();
            if (path.equals("/")) {
                path = "/index.html";
            }

            File file = new File("web" + path);
            if (!file.exists() || file.isDirectory()) {
                String response = "404 Not Found";
                exchange.sendResponseHeaders(404, response.length());
                OutputStream os = exchange.getResponseBody();
                os.write(response.getBytes());
                os.close();
                return;
            }

            String contentType = "text/plain";
            if (path.endsWith(".html")) contentType = "text/html";
            else if (path.endsWith(".css")) contentType = "text/css";
            else if (path.endsWith(".js")) contentType = "text/javascript";
            else if (path.endsWith(".png")) contentType = "image/png";
            else if (path.endsWith(".svg")) contentType = "image/svg+xml";

            exchange.getResponseHeaders().set("Content-Type", contentType);
            exchange.sendResponseHeaders(200, file.length());

            OutputStream os = exchange.getResponseBody();
            Files.copy(file.toPath(), os);
            os.close();
        }
    }

    static class SampleHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            String jsonResponse = "["
                    + "{\"pid\":\"P1\",\"arrivalTime\":0,\"burstTime\":8,\"priority\":3},"
                    + "{\"pid\":\"P2\",\"arrivalTime\":1,\"burstTime\":4,\"priority\":1},"
                    + "{\"pid\":\"P3\",\"arrivalTime\":2,\"burstTime\":9,\"priority\":4},"
                    + "{\"pid\":\"P4\",\"arrivalTime\":3,\"burstTime\":5,\"priority\":2},"
                    + "{\"pid\":\"P5\",\"arrivalTime\":4,\"burstTime\":2,\"priority\":5}"
                    + "]";

            sendJsonResponse(exchange, jsonResponse);
        }
    }

    static class SimulateHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            if (!"POST".equalsIgnoreCase(exchange.getRequestMethod())) {
                exchange.sendResponseHeaders(405, -1);
                return;
            }

            String body = readRequestBody(exchange);
            List<Process> processes = parseProcessesJson(body);
            int quantum = parseQuantumJson(body);
            String algo = extractJsonString(body, "algorithm");

            Scheduler scheduler = getSchedulerByName(algo, quantum);
            SimulationResult result = engine.runSimulation(scheduler, processes);
            String jsonResponse = resultToJson(result);

            sendJsonResponse(exchange, jsonResponse);
        }
    }

    static class CompareHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            if (!"POST".equalsIgnoreCase(exchange.getRequestMethod())) {
                exchange.sendResponseHeaders(405, -1);
                return;
            }

            String body = readRequestBody(exchange);
            List<Process> processes = parseProcessesJson(body);
            int quantum = parseQuantumJson(body);

            List<Scheduler> schedulers = new ArrayList<>();
            schedulers.add(new FCFSScheduler());
            schedulers.add(new SJFScheduler(false));
            schedulers.add(new SJFScheduler(true));
            schedulers.add(new PriorityScheduler(false));
            schedulers.add(new PriorityScheduler(true));
            schedulers.add(new RoundRobinScheduler(quantum));

            StringBuilder sb = new StringBuilder();
            sb.append("[");
            for (int i = 0; i < schedulers.size(); i++) {
                if (i > 0) sb.append(",");
                SimulationResult result = engine.runSimulation(schedulers.get(i), processes);
                sb.append(resultToJson(result));
            }
            sb.append("]");

            sendJsonResponse(exchange, sb.toString());
        }
    }

    // --- HELPERS ---

    private static void sendJsonResponse(HttpExchange exchange, String json) throws IOException {
        exchange.getResponseHeaders().set("Content-Type", "application/json");
        // Add CORS headers so it works smoothly
        exchange.getResponseHeaders().set("Access-Control-Allow-Origin", "*");
        exchange.getResponseHeaders().set("Access-Control-Allow-Headers", "Content-Type");
        exchange.getResponseHeaders().set("Access-Control-Allow-Methods", "POST, GET, OPTIONS");

        byte[] bytes = json.getBytes(StandardCharsets.UTF_8);
        exchange.sendResponseHeaders(200, bytes.length);
        OutputStream os = exchange.getResponseBody();
        os.write(bytes);
        os.close();
    }

    private static String readRequestBody(HttpExchange exchange) throws IOException {
        StringBuilder sb = new StringBuilder();
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(exchange.getRequestBody(), StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                sb.append(line);
            }
        }
        return sb.toString();
    }

    private static Scheduler getSchedulerByName(String algo, int quantum) {
        switch (algo.toLowerCase()) {
            case "fcfs":
                return new FCFSScheduler();
            case "sjf_np":
                return new SJFScheduler(false);
            case "sjf_p":
            case "srtf":
                return new SJFScheduler(true);
            case "priority_np":
                return new PriorityScheduler(false);
            case "priority_p":
                return new PriorityScheduler(true);
            case "rr":
            default:
                return new RoundRobinScheduler(quantum);
        }
    }

    // --- JSON MANUAL UTILITIES ---

    private static String escapeJson(String s) {
        if (s == null) return "";
        return s.replace("\\", "\\\\").replace("\"", "\\\"");
    }

    private static String processToJson(Process p) {
        return String.format("{\"pid\":\"%s\",\"arrivalTime\":%d,\"burstTime\":%d,\"priority\":%d,\"remainingTime\":%d,\"completionTime\":%d,\"waitingTime\":%d,\"turnaroundTime\":%d,\"responseTime\":%d}",
                escapeJson(p.getPid()),
                p.getArrivalTime(),
                p.getBurstTime(),
                p.getPriority(),
                p.getRemainingTime(),
                p.getCompletionTime(),
                p.getWaitingTime(),
                p.getTurnaroundTime(),
                p.getResponseTime()
        );
    }

    private static String ganttBlockToJson(GanttBlock gb) {
        return String.format("{\"pid\":\"%s\",\"startTime\":%d,\"endTime\":%d,\"duration\":%d}",
                escapeJson(gb.getPid()),
                gb.getStartTime(),
                gb.getEndTime(),
                gb.getDuration()
        );
    }

    private static String statsToJson(StatisticsCalculator stats) {
        // Use Locale.US or String.format directly with %.4f so numbers are parsed properly in frontend
        return String.format("{\"avgWaitingTime\":%.4f,\"avgTurnaroundTime\":%.4f,\"avgResponseTime\":%.4f,\"cpuUtilization\":%.4f,\"throughput\":%.6f,\"totalTime\":%d,\"idleTime\":%d}",
                stats.getAvgWaitingTime(),
                stats.getAvgTurnaroundTime(),
                stats.getAvgResponseTime(),
                stats.getCpuUtilization(),
                stats.getThroughput(),
                stats.getTotalTime(),
                stats.getIdleTime()
        );
    }

    private static String resultToJson(SimulationResult res) {
        StringBuilder sb = new StringBuilder();
        sb.append("{");
        sb.append("\"schedulerName\":\"").append(escapeJson(res.getSchedulerName())).append("\",");

        // Processes
        sb.append("\"processes\":[");
        for (int i = 0; i < res.getProcesses().size(); i++) {
            if (i > 0) sb.append(",");
            sb.append(processToJson(res.getProcesses().get(i)));
        }
        sb.append("],");

        // Gantt Chart
        sb.append("\"ganttChart\":[");
        for (int i = 0; i < res.getGanttChart().size(); i++) {
            if (i > 0) sb.append(",");
            sb.append(ganttBlockToJson(res.getGanttChart().get(i)));
        }
        sb.append("],");

        // Stats
        sb.append("\"stats\":").append(statsToJson(res.getStats()));
        sb.append("}");
        return sb.toString();
    }

    // --- JSON PARSING UTILITIES ---

    public static List<Process> parseProcessesJson(String json) {
        List<Process> processes = new ArrayList<>();
        int startIdx = json.indexOf("\"processes\"");
        if (startIdx == -1) return processes;
        int arrayStart = json.indexOf("[", startIdx);
        int arrayEnd = json.indexOf("]", arrayStart);
        if (arrayStart == -1 || arrayEnd == -1) return processes;
        String arrayStr = json.substring(arrayStart + 1, arrayEnd);

        int objStart = 0;
        while ((objStart = arrayStr.indexOf("{", objStart)) != -1) {
            int objEnd = arrayStr.indexOf("}", objStart);
            if (objEnd == -1) break;
            String objStr = arrayStr.substring(objStart + 1, objEnd);

            String pid = extractJsonString(objStr, "pid");
            int at = extractJsonInt(objStr, "arrivalTime");
            int bt = extractJsonInt(objStr, "burstTime");
            int priority = extractJsonInt(objStr, "priority");

            processes.add(new Process(pid, at, bt, priority));
            objStart = objEnd + 1;
        }
        return processes;
    }

    public static int parseQuantumJson(String json) {
        int q = extractJsonInt(json, "quantum");
        return q <= 0 ? 2 : q;
    }

    private static String extractJsonString(String obj, String key) {
        String search = "\"" + key + "\"";
        int idx = obj.indexOf(search);
        if (idx == -1) return "";
        int colon = obj.indexOf(":", idx);
        int quoteStart = obj.indexOf("\"", colon);
        int quoteEnd = obj.indexOf("\"", quoteStart + 1);
        if (quoteStart != -1 && quoteEnd != -1 && quoteStart < quoteEnd) {
            return obj.substring(quoteStart + 1, quoteEnd);
        }
        int comma = obj.indexOf(",", colon);
        if (comma == -1) comma = obj.length();
        return obj.substring(colon + 1, comma).trim();
    }

    private static int extractJsonInt(String obj, String key) {
        String search = "\"" + key + "\"";
        int idx = obj.indexOf(search);
        if (idx == -1) return 0;
        int colon = obj.indexOf(":", idx);
        int end = obj.indexOf(",", colon);
        if (end == -1) {
            end = obj.indexOf("}", colon);
        }
        if (end == -1) {
            end = obj.length();
        }
        String val = obj.substring(colon + 1, end).trim();
        try {
            return Integer.parseInt(val);
        } catch (NumberFormatException e) {
            return 0;
        }
    }
}
