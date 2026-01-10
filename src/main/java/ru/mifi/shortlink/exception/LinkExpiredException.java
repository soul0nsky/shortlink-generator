package ru.mifi.shortlink.exception;

/**
 * Исключение выбрасывается когда ссылка недоступна из-за истечения TTL или лимита.
 */
public class LinkExpiredException extends RuntimeException {

    public enum Reason {
        TTL_EXPIRED("Время жизни ссылки истекло"),
        LIMIT_EXHAUSTED("Лимит переходов исчерпан");

        private final String message;

        Reason(String message) {
            this.message = message;
        }

        public String getMessage() {
            return message;
        }
    }

    private final String shortCode;
    private final Reason reason;

    public LinkExpiredException(String shortCode, Reason reason) {
        super(String.format("Ссылка '%s' недоступна: %s", shortCode, reason.getMessage()));
        this.shortCode = shortCode;
        this.reason = reason;
    }

    public String getShortCode() {
        return shortCode;
    }

    public Reason getReason() {
        return reason;
    }
}