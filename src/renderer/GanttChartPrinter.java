package renderer;

import model.GanttBlock;
import java.util.List;

/**
 * Renders the scheduling execution history as a visual ASCII Gantt chart.
 * Uses ANSI colors to create distinct visual blocks for different processes.
 */
public class GanttChartPrinter {

    private static final String RESET = "\u001B[0m";
    private static final String BOLD = "\u001B[1m";
    private static final String FG_GRAY = "\u001B[90m";

    // Standard ANSI Background colors paired with contrasting text colors
    private static final String[] PROCESS_COLORS = {
        "\u001B[44m\u001B[97m", // Blue BG, Bright White Text
        "\u001B[42m\u001B[30m", // Green BG, Black Text
        "\u001B[43m\u001B[30m", // Yellow BG, Black Text
        "\u001B[45m\u001B[97m", // Purple BG, Bright White Text
        "\u001B[46m\u001B[30m", // Cyan BG, Black Text
        "\u001B[100m\u001B[97m",// Dark Gray BG, Bright White Text
        "\u001B[47m\u001B[30m"  // Light Gray BG, Black Text
    };

    private static final String IDLE_COLOR = "\u001B[41m\u001B[97m"; // Red BG, Bright White Text (for Idle state)

    /**
     * Prints the Gantt chart to the console.
     */
    public static void print(List<GanttBlock> ganttChart) {
        if (ganttChart == null || ganttChart.isEmpty()) {
            System.out.println("No execution blocks to print.");
            return;
        }

        StringBuilder topBorder = new StringBuilder();
        StringBuilder middleLine = new StringBuilder();
        StringBuilder bottomBorder = new StringBuilder();
        StringBuilder timeline = new StringBuilder();

        int scalingFactor = 2;
        int minWidth = 6;

        for (int i = 0; i < ganttChart.size(); i++) {
            GanttBlock block = ganttChart.get(i);
            int duration = block.getDuration();
            
            // Calculate width of the block.
            int width = Math.max(minWidth, duration * scalingFactor);
            
            // 1. Build borders
            topBorder.append("+");
            bottomBorder.append("+");
            for (int w = 0; w < width; w++) {
                topBorder.append("-");
                bottomBorder.append("-");
            }

            // 2. Build middle content with ANSI colors
            String centeredPid = centerText(block.getPid(), width);
            String coloredBlock = getColoredText(block.getPid(), centeredPid);
            middleLine.append("|").append(coloredBlock);

            // 3. Build timeline numbers
            String startTimeStr = String.valueOf(block.getStartTime());
            timeline.append(startTimeStr);
            
            // Padding for timeline numbers
            int numLen = startTimeStr.length();
            int spacing = width + 1 - numLen;
            for (int s = 0; s < spacing; s++) {
                timeline.append(" ");
            }
        }

        // Close the borders and middle line
        topBorder.append("+");
        middleLine.append("|");
        bottomBorder.append("+");
        
        // Append final time to the timeline
        int finalTime = ganttChart.get(ganttChart.size() - 1).getEndTime();
        timeline.append(finalTime);

        // Output to console
        System.out.println(FG_GRAY + topBorder.toString() + RESET);
        System.out.println(middleLine.toString());
        System.out.println(FG_GRAY + bottomBorder.toString() + RESET);
        System.out.println(BOLD + timeline.toString() + RESET);
        System.out.println();
    }

    /**
     * Centers text inside a specified width, padding with spaces.
     */
    private static String centerText(String text, int width) {
        if (text.length() >= width) {
            return text.substring(0, width);
        }
        int padding = width - text.length();
        int padLeft = padding / 2;
        int padRight = padding - padLeft;
        
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < padLeft; i++) sb.append(" ");
        sb.append(text);
        for (int i = 0; i < padRight; i++) sb.append(" ");
        return sb.toString();
    }

    /**
     * Wraps text in an ANSI background color determined by process ID.
     */
    private static String getColoredText(String pid, String text) {
        if ("Idle".equalsIgnoreCase(pid)) {
            return IDLE_COLOR + text + RESET;
        }
        // Choose color based on hash code to be deterministic but varied
        int index = Math.abs(pid.hashCode()) % PROCESS_COLORS.length;
        return PROCESS_COLORS[index] + text + RESET;
    }
}
