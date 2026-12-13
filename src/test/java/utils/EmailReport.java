package utils;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.time.LocalDateTime;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Writes the notification email for this run into the reports folder:
 *   email_subject.txt  - one line, e.g. "[SUCCESS] Resume uploaded to Naukri - Mon 14 Dec, 08:00 AM IST - bharath"
 *   email_body.html    - the full message (result, times, previous upload, today's runs, steps)
 * Jenkins reads these two files and sends them, attaching screenshots/email_screenshot.png.
 */
public final class EmailReport {

    private static final DateTimeFormatter SUBJECT_TIME =
            DateTimeFormatter.ofPattern("EEE dd MMM, hh:mm a 'IST'", Locale.ENGLISH);
    private static final DateTimeFormatter STEP_TIME =
            DateTimeFormatter.ofPattern("hh:mm:ss a", Locale.ENGLISH);
    private static final DateTimeFormatter DAY =
            DateTimeFormatter.ofPattern("yyyy-MM-dd", Locale.ENGLISH);

    private EmailReport() {
        // utility class
    }

    public static void write(boolean success) throws Exception {
        ConfigReader cfg = ConfigReader.getInstance();
        String user = cfg.getProperty("run.user", "local run");
        String folder = cfg.getProperty("report.folder", "reports/");
        new File(folder).mkdirs();

        String subject = subject(success, user);
        String body = body(success, user);
        Files.write(new File(folder, "email_subject.txt").toPath(), subject.getBytes(StandardCharsets.UTF_8));
        Files.write(new File(folder, "email_body.html").toPath(), body.getBytes(StandardCharsets.UTF_8));
    }

    static String subject(boolean success, String user) {
        if (success) {
            return "[SUCCESS] Resume uploaded to Naukri - "
                    + SUBJECT_TIME.format(RunLog.confirmedAt()) + " - " + user;
        }
        int step = RunLog.currentStep();
        return "[FAILED] Naukri resume upload stopped at step " + step + " (" + failName(step) + ") - "
                + SUBJECT_TIME.format(RunLog.now()) + " - " + user;
    }

    static String body(boolean success, String user) {
        StringBuilder h = new StringBuilder();
        h.append("<div style=\"font-family:Arial,Helvetica,sans-serif;font-size:14px;color:#222;max-width:640px\">");

        if (success) {
            banner(h, "#e8f5e9", "#1b5e20", "Your real resume is live on Naukri");
        } else {
            banner(h, "#fdecea", "#8a1c1c", "Resume NOT updated on Naukri - your old resume is still there");
        }

        h.append("<table style=\"border-collapse:collapse;font-size:14px;margin:12px 0\">");
        if (success) {
            row(h, "File", RunLog.uploadedFile() + (RunLog.uploadedKb() >= 0 ? " (" + RunLog.uploadedKb() + " KB)" : ""));
            row(h, "Uploaded at", RunLog.fullTime(RunLog.confirmedAt()));
            row(h, "Naukri now shows", RunLog.naukriShowsAfter());
        } else {
            int step = RunLog.currentStep();
            row(h, "Stopped at", "Step " + step + " of " + RunLog.TOTAL_STEPS + " - " + RunLog.currentAction());
            row(h, "Reason", RunLog.failReason() != null ? RunLog.failReason()
                    : "Unexpected error - open the Jenkins log for details");
            row(h, "Failed at", RunLog.fullTime(RunLog.now()));
            row(h, "What to do", whatToDo(step, user));
        }
        row(h, success ? "Previous upload" : "Last good upload",
                RunLog.previousSuccess() != null ? RunLog.previousSuccess() : "None recorded yet");
        if (RunLog.lastFailureBefore() != null) {
            row(h, "Attempt before this", "FAILED - " + RunLog.lastFailureBefore());
        }
        row(h, "Today's runs", todaysRuns());
        row(h, "User", user + " - " + RunLog.buildLabel());
        h.append("</table>");

        h.append("<p style=\"margin:16px 0 6px;font-weight:bold\">Steps</p>");
        h.append("<table style=\"border-collapse:collapse;font-size:13px\">");
        int failedAt = success ? 0 : RunLog.currentStep();
        for (int s = 1; s <= RunLog.TOTAL_STEPS; s++) {
            RunLog.StepRecord rec = find(s);
            String status;
            String color;
            String when = "";
            if (rec != null) {
                status = rec.status;
                when = STEP_TIME.format(rec.at);
            } else if (failedAt > 0 && s > failedAt && s < RunLog.TOTAL_STEPS) {
                status = "SKIPPED";
            } else {
                status = "-";
            }
            switch (status) {
                case "OK": color = "#1b5e20"; break;
                case "WARN": color = "#8a5a00"; break;
                case "FAIL": color = "#8a1c1c"; break;
                default: color = "#777"; break;
            }
            String name = "FAIL".equals(status) ? failName(s) : RunLog.SHORT_NAMES[s];
            if ("WARN".equals(status) && s == 7) {
                name = "Logout not verified (not critical)";
            }
            h.append("<tr><td style=\"padding:2px 10px 2px 0;color:").append(color)
                    .append(";font-weight:bold\">").append(status).append("</td>")
                    .append("<td style=\"padding:2px 10px 2px 0\">").append(s).append(". ").append(esc(name)).append("</td>")
                    .append("<td style=\"padding:2px 0;color:#777\">").append(when).append("</td></tr>");
        }
        h.append("</table>");

        File shot = new File(ConfigReader.getInstance().getProperty("screenshot.folder", "screenshots/"),
                "email_screenshot.png");
        if (shot.exists()) {
            h.append("<p style=\"margin:16px 0 0;color:#555\">Attached: ")
                    .append(success ? "screenshot of your Naukri profile after the upload"
                            : "screenshot taken at the moment it failed")
                    .append(" (email_screenshot.png)</p>");
        }

        String buildUrl = System.getenv("BUILD_URL");
        if (buildUrl != null) {
            h.append("<p style=\"margin:12px 0 0\"><a href=\"").append(esc(buildUrl)).append("console\">")
                    .append("Open the full Jenkins log (").append(esc(RunLog.buildLabel())).append(")</a></p>");
        }
        h.append("</div>");
        return h.toString();
    }

    /** "8 AM done - 12 PM missed - 4 PM next", from the history file and the schedule. */
    static String todaysRuns() {
        String hours = ConfigReader.getInstance().getProperty("schedule.hours", "8,12,16");
        ZonedDateTime now = RunLog.now();
        String today = DAY.format(now);
        List<String> todays = new ArrayList<>();
        for (String line : RunLog.readHistory()) {
            if (line.startsWith(today)) {
                todays.add(line);
            }
        }
        List<String> parts = new ArrayList<>();
        for (String hs : hours.split(",")) {
            int hour;
            try {
                hour = Integer.parseInt(hs.trim());
            } catch (NumberFormatException e) {
                continue;
            }
            String status = null;
            for (String line : todays) {
                try {
                    LocalDateTime t = LocalDateTime.parse(line.substring(0, 19), RunLog.HISTORY);
                    if (t.getHour() == hour) {
                        status = line.contains("| SUCCESS |") ? "done" : "failed";
                    }
                } catch (Exception ignored) {
                    // malformed line - skip
                }
            }
            if (status == null) {
                status = now.getHour() < hour ? "next" : (now.getHour() == hour ? "running" : "missed");
            }
            parts.add(hourLabel(hour) + " " + status);
        }
        return String.join(" - ", parts);
    }

    private static String hourLabel(int h) {
        int twelve = h % 12 == 0 ? 12 : h % 12;
        return twelve + (h < 12 ? " AM" : " PM");
    }

    private static String failName(int step) {
        return step >= 1 && step < RunLog.FAIL_NAMES.length ? RunLog.FAIL_NAMES[step] : "Setup";
    }

    static String whatToDo(int step, String user) {
        switch (step) {
            case 1: return "Chrome could not start. Make sure Chrome is installed and updated on the laptop, then click Build Now.";
            case 2: return "Naukri did not load. Check the laptop's internet connection, then click Build Now.";
            case 3: return "Log in to Naukri yourself once (it may want an OTP, a captcha or a new password). "
                    + "If you changed the password, update it in C:\\NaukriUsers\\" + user + ".properties. Then click Build Now.";
            case 4: return "Your profile page did not open. Click Build Now to retry; if it keeps failing, Naukri may have changed its page.";
            case 5: return "Check that Resume.pdf is in Documents\\NaukriAutomation\\resumes, then click Build Now.";
            case 6: return "Open your Naukri profile and check which resume it shows. If it is the old one, click Build Now.";
            default: return "Open the Jenkins log for details, then click Build Now.";
        }
    }

    private static RunLog.StepRecord find(int step) {
        RunLog.StepRecord found = null;
        for (RunLog.StepRecord r : RunLog.steps()) {
            if (r.step == step) {
                found = r;
            }
        }
        return found;
    }

    private static void banner(StringBuilder h, String bg, String fg, String text) {
        h.append("<div style=\"background:").append(bg).append(";color:").append(fg)
                .append(";padding:10px 12px;border-radius:6px;font-weight:bold\">").append(esc(text)).append("</div>");
    }

    private static void row(StringBuilder h, String label, String value) {
        h.append("<tr><td style=\"padding:4px 16px 4px 0;color:#666;vertical-align:top;white-space:nowrap\">")
                .append(esc(label)).append("</td><td style=\"padding:4px 0\">")
                .append(esc(value == null || value.isEmpty() ? "-" : value)).append("</td></tr>");
    }

    static String esc(String s) {
        if (s == null) {
            return "";
        }
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;");
    }
}
