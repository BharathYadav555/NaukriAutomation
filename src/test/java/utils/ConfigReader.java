package utils;

import java.io.InputStream;
import java.util.Properties;

/**
 * Reads config.properties exactly once (singleton).
 */
public final class ConfigReader {

    private static volatile ConfigReader instance;
    private final Properties properties = new Properties();

    private ConfigReader() {
        try (InputStream in = getClass().getClassLoader().getResourceAsStream("config.properties")) {
            if (in == null) {
                throw new RuntimeException("config.properties not found on the classpath "
                        + "(expected under src/test/resources).");
            }
            properties.load(in);
        } catch (Exception e) {
            throw new RuntimeException("Failed to load config.properties: " + e.getMessage(), e);
        }
    }

    public static ConfigReader getInstance() {
        if (instance == null) {
            synchronized (ConfigReader.class) {
                if (instance == null) {
                    instance = new ConfigReader();
                }
            }
        }
        return instance;
    }

    public String getProperty(String key) {
        String value = properties.getProperty(key);
        if (value == null) {
            throw new RuntimeException("Missing key '" + key + "' in config.properties");
        }
        return value.trim();
    }

    /** Read a property, or return {@code defaultValue} when it is absent or blank. */
    public String getProperty(String key, String defaultValue) {
        String value = properties.getProperty(key);
        return (value == null || value.trim().isEmpty()) ? defaultValue : value.trim();
    }

    /**
     * Read an integer property, falling back to {@code defaultValue} when the key
     * is absent. Used for timing/wait values so older configs without the keys
     * still run with sensible defaults. Throws if the key exists but isn't an int.
     */
    public int getIntProperty(String key, int defaultValue) {
        String value = properties.getProperty(key);
        if (value == null || value.trim().isEmpty()) {
            return defaultValue;
        }
        try {
            return Integer.parseInt(value.trim());
        } catch (NumberFormatException e) {
            throw new RuntimeException("Property '" + key + "' must be an integer but was '"
                    + value.trim() + "'", e);
        }
    }
}
