package ru.mifi.shortlink.exception;

/** Исключение выбрасывается при попытке создать ссылку с невалидным URL. */
public class InvalidUrlException extends RuntimeException {

    private final String url;

    public InvalidUrlException(String url) {
        super(
                String.format(
                        "Некорректный URL: '%s'. URL должен начинаться с http:// или https://",
                        url));
        this.url = url;
    }

    public InvalidUrlException(String url, String reason) {
        super(String.format("Некорректный URL '%s': %s", url, reason));
        this.url = url;
    }

    public String getUrl() {
        return url;
    }
}
