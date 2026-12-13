package utils;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.StandardOpenOption;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

/**
 * Plain-English, step-by-step progress messages for the Jenkins console, with
 * India times, plus a small upload-history file so each run can show when the
 * previous upload happened (and whether the last attempt failed).
 *
 * Messages are ASCII only so they display correctly in the Windows/Jenkins console.
 */
public final class RunLog {

    private static final Logger OUT = LoggerFactory.getLogger("RUN");
    public static final int TOTAL_STEPS = 8;

    private static final ZoneId IST = ZoneId.of("Asia/Kolkata");
    private static final DateTimeFormatter TIME =
            DateTimeFormatter.ofPattern("hh:mm:ss a 'IST'", Locale.ENGLISH);
    private static final DateTimeFormatter FULL =
            DateTimeFormatter.ofPattern("EEE, dd MMM yyyy 'at' hh:mm:ss a 'IST'", Locale.ENGLISH);
    private static final DateTimeFormatter HISTORY =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss", Locale.ENGLISH);
    private static final String DEFAULT_HISTORY_FILE = "logs/upload_history.log";

    private static int currentStep = 0;
    private static String currentAction = "Starting the run";
    private static String uploadedFile;
    private static ZonedDateTime confirmedAt;

    private RunLog() {
        // utility class
    }

    // ---------- time helpers ----------

    public static ZonedDateTime now() {
        return ZonedDateTime.now(IST);
    }

    public static String time(ZonedDateTime t) {
        return TIME.format(t);
    }

    public static String fullTime(ZonedDateTime t) {
        return FULL.format(t);
    }

    // ---------- step messages ----------

    public static void banner() {
        OUT.info("");
        OUT.info("===== Naukri resume upload started: {} =====", fullTime(now()));
    }

    /** Remember what we are about to do, so a failure can say which step broke. */
    public static void begin(int step, String action) {
        currentStep = step;
        currentAction = action;
    }

    public static void ok(int step, String message) {
        OUT.info("STEP {}/{} [OK]   {}", step, TOTAL_STEPS, message);
    }

    public static void warn(int step, String message) {
        OUT.warn("STEP {}/{} [WARN] {}", step, TOTAL_STEPS, message);
    }

    /** An indented extra line under the step above it. */
    public static void detail(String message) {
        OUT.info("                {}", message);
    }

    public static void failCurrentStep() {
        OUT.error("STEP {}/{} [FAIL] {} - stopped here (see the error lines above)",
                currentStep, TOTAL_STEPS, currentAction);
    }

    public static void markUploaded(String fileName, ZonedDateTime when) {
        uploadedFile = fileName;
        confirmedAt = when;
    }

    // ---------- result + history ----------

    /** Print the final result line and add this run to the history file. */
    public static void finish(boolean success) {
        String line;
        if (success && confirmedAt != null) {
            OUT.info("RESULT: SUCCESS - {} uploaded on {}", uploadedFile, fullTime(confirmedAt));
            line = HISTORY.format(confirmedAt) + " IST | SUCCESS | " + uploadedFile + " | " + buildLabel();
        } else {
            String where = "STEP " + currentStep + "/" + TOTAL_STEPS + ": " + currentAction;
            OUT.error("RESULT: FAILED at {} ({})", where, fullTime(now()));
            line = HISTORY.format(now()) + " IST | FAILED  | at " + where + " | " + buildLabel();
        }
        OUT.info("");
        appendHistory(line);
    }

    /** Show the last successful upload, and the last attempt if it failed. */
    public static void printPreviousUploads() {
        List<String> lines = readHistory();
        String lastSuccess = null;
        for (int i = lines.size() - 1; i >= 0; i--) {
            if (lines.get(i).contains("| SUCCESS |")) {
                lastSuccess = lines.get(i);
                break;
            }
        }
        if (lastSuccess == null) {
            detail("Previous successful upload : none recorded yet (history starts with this run)");
        } else {
            String[] p = lastSuccess.split("\\s*\\|\\s*");
            detail("Previous successful upload : " + prettyHistoryTime(p[0])
                    + " (" + (p.length > 2 ? p[2] : "?") + ", " + (p.length > 3 ? p[3] : "") + ")");
        }
        if (!lines.isEmpty()) {
            String last = lines.get(lines.size() - 1);
            if (last.contains("| FAILED")) {
                String[] p = last.split("\\s*\\|\\s*");
                detail("Last attempt FAILED       : " + prettyHistoryTime(p[0])
                        + " " + (p.length > 2 ? p[2] : "") + " (" + (p.length > 3 ? p[3] : "") + ")");
            }
        }
    }

    private static String prettyHistoryTime(String stored) {
        try {
            LocalDateTime t = LocalDateTime.parse(stored.replace(" IST", "").trim(), HISTORY);
            return fullTime(t.atZone(IST));
        } catch (Exception e) {
            return stored;
        }
    }

    private static String buildLabel() {
        String build = System.getenv("BUILD_NUMBER");
        return build == null ? "manual run" : "Build #" + build;
    }

    private static File historyFile() {
        return new File(ConfigReader.getInstance().getProperty("history.file", DEFAULT_HISTORY_FILE));
    }

    private static List<String> readHistory() {
        try {
            File f = historyFile();
            if (!f.exists()) {
                return Collections.emptyList();
            }
            return Files.readAllLines(f.toPath(), StandardCharsets.UTF_8);
        } catch (Exception e) {
            OUT.warn("Could not read upload history: {}", e.getMessage());
            return Collections.emptyList();
        }
    }

    private static void appendHistory(String line) {
        try {
            File f = historyFile();
            if (f.getParentFile() != null) {
                f.getParentFile().mkdirs();
            }
            Files.write(f.toPath(), (line + System.lineSeparator()).getBytes(StandardCharsets.UTF_8),
                    StandardOpenOption.CREATE, StandardOpenOption.APPEND);
        } catch (Exception e) {
            OUT.warn("Could not save upload history: {}", e.getMessage());
        }
    }
}
