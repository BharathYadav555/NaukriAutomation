package utils;

import com.aventstack.extentreports.ExtentReports;
import com.aventstack.extentreports.ExtentTest;
import com.aventstack.extentreports.reporter.ExtentSparkReporter;

import java.io.File;
import java.text.SimpleDateFormat;
import java.util.Date;

/**
 * Initializes Extent Reports, creates one test per scenario, and writes the
 * final HTML report into the reports/ folder. Screenshots are embedded on
 * failure via the helpers in BaseTest.
 */
public final class ExtentReportManager {

    private static ExtentReports extent;
    private static String reportPath;
    private static final ThreadLocal<ExtentTest> TEST = new ThreadLocal<>();

    private ExtentReportManager() {
        // utility class
    }

    public static synchronized ExtentReports getInstance() {
        if (extent == null) {
            String folder = ConfigReader.getInstance().getProperty("report.folder");
            new File(folder).mkdirs();
            String timestamp = new SimpleDateFormat("yyyyMMdd_HHmmss").format(new Date());
            reportPath = folder + "NaukriResumeUpload_" + timestamp + ".html";

            ExtentSparkReporter spark = new ExtentSparkReporter(reportPath);
            spark.config().setDocumentTitle("Naukri Resume Upload Report");
            spark.config().setReportName("Naukri Automation");

            extent = new ExtentReports();
            extent.attachReporter(spark);
            extent.setSystemInfo("Project", "NaukriAutomation");
            extent.setSystemInfo("Browser", "Chrome");
        }
        return extent;
    }

    public static ExtentTest createTest(String name) {
        ExtentTest test = getInstance().createTest(name);
        TEST.set(test);
        return test;
    }

    public static ExtentTest getTest() {
        return TEST.get();
    }

    public static String getReportPath() {
        return reportPath;
    }

    public static synchronized void flush() {
        if (extent != null) {
            extent.flush();
        }
    }
}
