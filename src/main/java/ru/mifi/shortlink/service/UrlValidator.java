package ru.mifi.shortlink.service;

import ru.mifi.shortlink.exception.InvalidUrlException;

import java.net.URI;
import java.net.URISyntaxException;

/**
 * Валидатор URL адресов.
 *
 * Проверяет:
 * - Корректность синтаксиса URL
 * - Наличие схемы (http/https)
 * - Наличие хоста
 * - Максимальную длину
 */
public class UrlValidator {

    private static final int MAX_URL_LENGTH = 2048;
    private static final String[] ALLOWED_SCHEMES = {"http", "https"};

    /**
     * Валидирует URL и возвращает нормализованный вариант.
     *
     * @param url входной URL
     * @return нормализованный URL
     */
    public static String validate(String url) {
        if (url == null || url.trim().isEmpty()) {
            throw new InvalidUrlException(url, "URL не может быть пустым");
        }

        String trimmedUrl = url.trim();

        // Проверяем длину
        if (trimmedUrl.length() > MAX_URL_LENGTH) {
            throw new InvalidUrlException(trimmedUrl,
                    "URL слишком длинный (максимум " + MAX_URL_LENGTH + " символов)");
        }

        // Добавляем схему если отсутствует
        String normalizedUrl = normalizeUrl(trimmedUrl);

        // Проверяем синтаксис
        URI uri;
        try {
            uri = new URI(normalizedUrl);
        } catch (URISyntaxException e) {
            throw new InvalidUrlException(trimmedUrl, "Некорректный синтаксис URL");
        }

        // Проверяем схему
        String scheme = uri.getScheme();
        if (scheme == null || !isAllowedScheme(scheme)) {
            throw new InvalidUrlException(trimmedUrl,
                    "URL должен начинаться с http:// или https://");
        }

        // Проверяем наличие хоста
        String host = uri.getHost();
        if (host == null || host.isEmpty()) {
            throw new InvalidUrlException(trimmedUrl, "URL должен содержать домен");
        }

        // Проверяем что хост содержит хотя бы одну точку (исключаем localhost для простоты)
        if (!host.contains(".") && !host.equals("localhost")) {
            throw new InvalidUrlException(trimmedUrl,
                    "Некорректный домен: " + host);
        }

        return normalizedUrl;
    }

    /**
     * Добавляет https:// если схема отсутствует.
     */
    private static String normalizeUrl(String url) {
        String lower = url.toLowerCase();
        if (!lower.startsWith("http://") && !lower.startsWith("https://")) {
            return "https://" + url;
        }
        return url;
    }

    private static boolean isAllowedScheme(String scheme) {
        for (String allowed : ALLOWED_SCHEMES) {
            if (allowed.equalsIgnoreCase(scheme)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Проверяет валидность URL без выброса исключения.
     */
    public static boolean isValid(String url) {
        try {
            validate(url);
            return true;
        } catch (InvalidUrlException e) {
            return false;
        }
    }
}