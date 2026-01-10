package ru.mifi.shortlink.config;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

/**
 * Конфигурация приложения с загрузкой параметров из файла.
 *
 * <p>Порядок загрузки: 1. Ищем внешний файл config.properties рядом с JAR 2. Если нет — загружаем
 * application.properties из resources 3. Если ничего нет — используем значения по умолчанию
 */
public class AppConfig {

    private static final String EXTERNAL_CONFIG_FILE = "config.properties";
    private static final String INTERNAL_CONFIG_FILE = "application.properties";

    private static final int DEFAULT_CLICK_LIMIT = 10;
    private static final long DEFAULT_TTL_SECONDS = 86400; // 24 часа
    private static final int DEFAULT_SHORT_CODE_LENGTH = 6;
    private static final long DEFAULT_CLEANUP_INTERVAL_SECONDS = 60;
    private static final String DEFAULT_DATA_FILE = "links.json";

    private int defaultClickLimit;
    private long defaultTtlSeconds;
    private int shortCodeLength;
    private long cleanupIntervalSeconds;
    private String dataFilePath;

    public AppConfig() {
        loadDefaults();
        loadFromFile();
    }

    private void loadDefaults() {
        this.defaultClickLimit = DEFAULT_CLICK_LIMIT;
        this.defaultTtlSeconds = DEFAULT_TTL_SECONDS;
        this.shortCodeLength = DEFAULT_SHORT_CODE_LENGTH;
        this.cleanupIntervalSeconds = DEFAULT_CLEANUP_INTERVAL_SECONDS;
        this.dataFilePath = DEFAULT_DATA_FILE;
    }

    private void loadFromFile() {
        Properties props = new Properties();

        Path externalConfig = Path.of(EXTERNAL_CONFIG_FILE);
        if (Files.exists(externalConfig)) {
            try (InputStream is = Files.newInputStream(externalConfig)) {
                props.load(is);
                System.out.println("✓ Конфигурация загружена из " + EXTERNAL_CONFIG_FILE);
                applyProperties(props);
                return;
            } catch (IOException e) {
                System.err.println("⚠ Ошибка чтения внешнего конфига: " + e.getMessage());
            }
        }

        try (InputStream is =
                getClass().getClassLoader().getResourceAsStream(INTERNAL_CONFIG_FILE)) {
            if (is != null) {
                props.load(is);
                System.out.println(
                        "✓ Конфигурация загружена из встроенного " + INTERNAL_CONFIG_FILE);
                applyProperties(props);
            } else {
                System.out.println("✓ Используются значения по умолчанию");
            }
        } catch (IOException e) {
            System.err.println("⚠ Ошибка чтения встроенного конфига: " + e.getMessage());
        }
    }

    private void applyProperties(Properties props) {
        this.defaultClickLimit = getIntProperty(props, "default.click.limit", DEFAULT_CLICK_LIMIT);
        this.defaultTtlSeconds = getLongProperty(props, "default.ttl.seconds", DEFAULT_TTL_SECONDS);
        this.shortCodeLength =
                getIntProperty(props, "short.code.length", DEFAULT_SHORT_CODE_LENGTH);
        this.cleanupIntervalSeconds =
                getLongProperty(
                        props, "cleanup.interval.seconds", DEFAULT_CLEANUP_INTERVAL_SECONDS);
        this.dataFilePath = props.getProperty("data.file.path", DEFAULT_DATA_FILE);
    }

    private int getIntProperty(Properties props, String key, int defaultValue) {
        String value = props.getProperty(key);
        if (value != null) {
            try {
                return Integer.parseInt(value.trim());
            } catch (NumberFormatException e) {
                System.err.println("⚠ Некорректное значение для " + key + ": " + value);
            }
        }
        return defaultValue;
    }

    private long getLongProperty(Properties props, String key, long defaultValue) {
        String value = props.getProperty(key);
        if (value != null) {
            try {
                return Long.parseLong(value.trim());
            } catch (NumberFormatException e) {
                System.err.println("⚠ Некорректное значение для " + key + ": " + value);
            }
        }
        return defaultValue;
    }

    public int getDefaultClickLimit() {
        return defaultClickLimit;
    }

    public long getDefaultTtlSeconds() {
        return defaultTtlSeconds;
    }

    public int getShortCodeLength() {
        return shortCodeLength;
    }

    public long getCleanupIntervalSeconds() {
        return cleanupIntervalSeconds;
    }

    public String getDataFilePath() {
        return dataFilePath;
    }

    @Override
    public String toString() {
        return String.format(
                "Конфигурация:\n"
                        + "  • Лимит переходов по умолчанию: %d\n"
                        + "  • Время жизни ссылки: %d сек (%s)\n"
                        + "  • Длина короткого кода: %d символов\n"
                        + "  • Интервал очистки: %d сек\n"
                        + "  • Файл данных: %s",
                defaultClickLimit,
                defaultTtlSeconds,
                formatDuration(defaultTtlSeconds),
                shortCodeLength,
                cleanupIntervalSeconds,
                dataFilePath);
    }

    private String formatDuration(long seconds) {
        if (seconds < 60) return seconds + " сек";
        if (seconds < 3600) return (seconds / 60) + " мин";
        if (seconds < 86400) return (seconds / 3600) + " ч";
        return (seconds / 86400) + " дн";
    }
}
