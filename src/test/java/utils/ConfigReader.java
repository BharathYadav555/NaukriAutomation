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
}
