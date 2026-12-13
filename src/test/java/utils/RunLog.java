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
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

/**
 * Plain-English, step-by-step progress messages for the Jenkins console, with
 * India times, plus a small upload-history file so each run can show when the
 * previous upload happened (and whether the last attempt failed).
 *
 * At the end of the run it also hands everything to {@link EmailReport}, which
 * writes the notification email that Jenkins sends.
 *
 * Messages are ASCII only so they display correctly in the Windows/Jenkins console.
 */
public final class RunLog {

    private static final Logger OUT = LoggerFactory.getLogger("RUN");
    public static final int TOTAL_STEPS = 8;

    /** Short names used in the email's step list. Index = step number. */
    static final String[] SHORT_NAMES = {"",
            "Chrome opened", "Login page opened", "Logged in", "Profile opened",
            "Resume sent", "Upload confirmed", "Logged out", "Browser closed"};

    /** Short names used when a step fails ("stopped at step 3 (Login)"). */
    static final String[] FAIL_NAMES = {"",
            "Chrome", "Login page", "Login", "Profile page",
            "Resume upload", "Upload confirmation", "Logout", "Browser close"};

    static final ZoneId IST = ZoneId.of("Asia/Kolkata");
    private static final DateTimeFormatter TIME =
            DateTimeFormatter.ofPattern("hh:mm:ss a 'IST'", Locale.ENGLISH);
    private static final DateTimeFormatter FULL =
            DateTimeFormatter.ofPattern("EEE, dd MMM yyyy 'at' hh:mm:ss a 'IST'", Locale.ENGLISH);
    static final DateTimeFormatter HISTORY =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss", Locale.ENGLISH);
    private static final String DEFAULT_HISTORY_FILE = "logs/upload_history.log";

    /** One line of the step list: step number, status (OK/WARN/FAIL), time. */
    static final class StepRecord {
        final int step;
        final String status;
        final ZonedDateTime at;

        StepRecord(int step, String status, ZonedDateTime at) {
            this.step = step;
            this.status = status;
            this.at = at;
        }
    }

    private static final List<StepRecord> STEPS = new ArrayList<>();
    private static ZonedDateTime startedAt = ZonedDateTime.now(IST);
    private static int currentStep = 0;
    private static String currentAction = "Starting the run";
    private static String failReason;
    private static String uploadedFile;
    private static long uploadedKb = -1;
    private static ZonedDateTime confirmedAt;
    private static String naukriShowsBefore = "";
    private static String naukriShowsAfter = "";
    private static String previousSuccess;
    private static String lastFailureBefore;
    private static boolean historyLoaded = false;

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
        startedAt = now();
        OUT.info("");
        OUT.info("===== Naukri resume upload started: {} =====", fullTime(startedAt));
    }

    /** Remember what we are about to do, so a failure can say which step broke. */
    public static void begin(int step, String action) {
        currentStep = step;
        currentAction = action;
    }

    public static void ok(int step, String message) {
        STEPS.add(new StepRecord(step, "OK", now()));
        OUT.info("STEP {}/{} [OK]   {}", step, TOTAL_STEPS, message);
    }

    public static void warn(int step, String message) {
        STEPS.add(new StepRecord(step, "WARN", now()));
        OUT.warn("STEP {}/{} [WARN] {}", step, TOTAL_STEPS, message);
    }

    /** An indented extra line under the step above it. */
    public static void detail(String message) {
        OUT.info("                {}", message);
    }

    /** Plain-English reason for a failure, shown in the console and the email. */
    public static void reason(String why) {
        failReason = why;
    }

    public static void failCurrentStep() {
        STEPS.add(new StepRecord(currentStep, "FAIL", now()));
        OUT.error("STEP {}/{} [FAIL] {} - stopped here (see the error lines above)",
                currentStep, TOTAL_STEPS, currentAction);
        if (failReason != null) {
            detail("Reason: " + failReason);
        }
    }

    public static void naukriShowsBefore(String text) {
        naukriShowsBefore = text == null ? "" : text;
    }

    public static void naukriShowsAfter(String text) {
        naukriShowsAfter = text == null ? "" : text;
    }

    public static void resumeSize(long kb) {
        uploadedKb = kb;
    }

    public static void markUploaded(String fileName, ZonedDateTime when) {
        uploadedFile = fileName;
        confirmedAt = when;
    }

    // ---------- result + history ----------

    /** Print the final result line, add this run to the history file, write the email. */
    public static void finish(boolean success) {
        if (!historyLoaded) {
            loadPreviousUploads();   // the run stopped before step 4 - still fill in "last good upload"
        }
        String line;
        boolean ok = success && confirmedAt != null;
        if (ok) {
            OUT.info("RESULT: SUCCESS - {} uploaded to Naukri on {}", uploadedFile, fullTime(confirmedAt));
            line = HISTORY.format(confirmedAt) + " IST | SUCCESS | " + uploadedFile + " | " + buildLabel();
        } else {
            String where = "STEP " + currentStep + "/" + TOTAL_STEPS + ": " + currentAction;
            OUT.error("RESULT: FAILED at {} ({})", where, fullTime(now()));
            line = HISTORY.format(now()) + " IST | FAILED  | at " + where + " | " + buildLabel();
        }
        OUT.info("");
        appendHistory(line);
        try {
            EmailReport.write(ok);
            OUT.info("Email summary prepared (Jenkins sends it after the test)");
        } catch (Exception e) {
            OUT.warn("Could not prepare the email summary: {}", e.getMessage());
        }
    }

    /** Show the last successful upload, and the last attempt if it failed. */
    public static void printPreviousUploads() {
        loadPreviousUploads();
        detail("Previous successful upload : "
                + (previousSuccess != null ? previousSuccess : "none recorded yet (history starts with this run)"));
        if (lastFailureBefore != null) {
            detail("Last attempt FAILED       : " + lastFailureBefore);
        }
    }

    /** Read the history file (before this run is added) and remember the last success/failure. */
    private static void loadPreviousUploads() {
        historyLoaded = true;
        List<String> lines = readHistory();
        String lastSuccess = null;
        for (int i = lines.size() - 1; i >= 0; i--) {
            if (lines.get(i).contains("| SUCCESS |")) {
                lastSuccess = lines.get(i);
                break;
            }
        }
        if (lastSuccess == null) {
            previousSuccess = null;
        } else {
            String[] p = lastSuccess.split("\\s*\\|\\s*");
            previousSuccess = prettyHistoryTime(p[0]) + " (" + (p.length > 2 ? p[2] : "?")
                    + ", " + (p.length > 3 ? p[3] : "") + ")";
        }
        lastFailureBefore = null;
        if (!lines.isEmpty()) {
            String last = lines.get(lines.size() - 1);
            if (last.contains("| FAILED")) {
                String[] p = last.split("\\s*\\|\\s*");
                lastFailureBefore = prettyHistoryTime(p[0]) + " " + (p.length > 2 ? p[2] : "")
                        + " (" + (p.length > 3 ? p[3] : "") + ")";
            }
        }
    }

    static String prettyHistoryTime(String stored) {
        try {
            LocalDateTime t = LocalDateTime.parse(stored.replace(" IST", "").trim(), HISTORY);
            return fullTime(t.atZone(IST));
        } catch (Exception e) {
            return stored;
        }
    }

    static String buildLabel() {
        String build = System.getenv("BUILD_NUMBER");
        return build == null ? "manual run" : "Build #" + build;
    }

    private static File historyFile() {
        return new File(ConfigReader.getInstance().getProperty("history.file", DEFAULT_HISTORY_FILE));
    }

    static List<String> readHistory() {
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

    // ---------- read-only access for EmailReport ----------

    static List<StepRecord> steps() { return STEPS; }
    static ZonedDateTime startedAt() { return startedAt; }
    static int currentStep() { return currentStep; }
    static String currentAction() { return currentAction; }
    static String failReason() { return failReason; }
    static String uploadedFile() { return uploadedFile; }
    static long uploadedKb() { return uploadedKb; }
    static ZonedDateTime confirmedAt() { return confirmedAt; }
    static String naukriShowsBefore() { return naukriShowsBefore; }
    static String naukriShowsAfter() { return naukriShowsAfter; }
    static String previousSuccess() { return previousSuccess; }
    static String lastFailureBefore() { return lastFailureBefore; }
}
