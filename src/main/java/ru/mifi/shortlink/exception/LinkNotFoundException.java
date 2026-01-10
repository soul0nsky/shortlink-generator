package ru.mifi.shortlink.exception;

/**
 * Исключение выбрасывается когда ссылка не найдена по короткому коду.
 */
public class LinkNotFoundException extends RuntimeException {

    private final String shortCode;

    public LinkNotFoundException(String shortCode) {
        super(String.format("Ссылка с кодом '%s' не найдена", shortCode));
        this.shortCode = shortCode;
    }

    public String getShortCode() {
        return shortCode;
    }
}