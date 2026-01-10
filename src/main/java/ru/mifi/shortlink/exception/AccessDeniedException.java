package ru.mifi.shortlink.exception;

import java.util.UUID;

/** Исключение выбрасывается при попытке редактировать/удалить чужую ссылку. */
public class AccessDeniedException extends RuntimeException {

    private final String shortCode;
    private final UUID attemptedBy;

    public AccessDeniedException(String shortCode, UUID attemptedBy) {
        super(
                String.format(
                        "Доступ запрещён: ссылка '%s' принадлежит другому пользователю",
                        shortCode));
        this.shortCode = shortCode;
        this.attemptedBy = attemptedBy;
    }

    public String getShortCode() {
        return shortCode;
    }

    public UUID getAttemptedBy() {
        return attemptedBy;
    }
}
