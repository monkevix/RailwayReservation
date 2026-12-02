package railway.config;

import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;

public final class AppConfig {
    private final Properties properties;

    private AppConfig(Properties properties) {
        this.properties = properties;
    }

    public static AppConfig load() {
        String path = System.getProperty("railway.config", "db.properties");
        Properties props = new Properties();
        try (InputStream in = new FileInputStream(path)) {
            props.load(in);
        } catch (IOException e) {
            try (InputStream in = AppConfig.class.getClassLoader().getResourceAsStream(path)) {
                if (in != null) {
                    props.load(in);
                }
            } catch (IOException ignored) {
                props.clear();
            }
        }
        return new AppConfig(props);
    }

    public String get(String key, String fallback) {
        String value = properties.getProperty(key);
        return value == null || value.trim().isEmpty() ? fallback : value.trim();
    }

    public String getStorage() {
        return get("storage", "memory");
    }

    public Properties getDatabaseProperties() {
        Properties result = new Properties();
        String[] keys = {"db.driver", "db.url", "db.user", "db.password"};
        for (String key : keys) {
            String value = properties.getProperty(key);
            if (value != null) {
                result.setProperty(key, value);
            }
        }
        return result;
    }
}
