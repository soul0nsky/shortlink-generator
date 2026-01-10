package ru.mifi.shortlink.domain;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;

/** Доменная модель короткой ссылки. */
public class ShortLink {

    private final String shortCode;
    private final String originalUrl;
    private final UUID ownerUuid;
    private final Instant createdAt;
    private final Instant expiresAt;
    private int clickLimit;
    private final AtomicInteger currentClicks;

    public ShortLink(
            String shortCode, String originalUrl, UUID ownerUuid, int clickLimit, long ttlSeconds) {
        this.shortCode = Objects.requireNonNull(shortCode, "shortCode не может быть null");
        this.originalUrl = Objects.requireNonNull(originalUrl, "originalUrl не может быть null");
        this.ownerUuid = Objects.requireNonNull(ownerUuid, "ownerUuid не может быть null");
        this.clickLimit = clickLimit;
        this.currentClicks = new AtomicInteger(0);
        this.createdAt = Instant.now();
        this.expiresAt = createdAt.plusSeconds(ttlSeconds);
    }

    // Конструктор для десериализации из JSON (восстановление состояния)
    public ShortLink(
            String shortCode,
            String originalUrl,
            UUID ownerUuid,
            int clickLimit,
            int currentClicks,
            Instant createdAt,
            Instant expiresAt) {
        this.shortCode = shortCode;
        this.originalUrl = originalUrl;
        this.ownerUuid = ownerUuid;
        this.clickLimit = clickLimit;
        this.currentClicks = new AtomicInteger(currentClicks);
        this.createdAt = createdAt;
        this.expiresAt = expiresAt;
    }

    /** Проверяет, активна ли ссылка (не истёк TTL и не исчерпан лимит). */
    public boolean isActive() {
        boolean notExpired = Instant.now().isBefore(expiresAt);
        boolean hasClicks = currentClicks.get() < clickLimit;
        return notExpired && hasClicks;
    }

    /** Проверяет, истекло ли время жизни ссылки. */
    public boolean isExpired() {
        return Instant.now().isAfter(expiresAt);
    }

    /** Проверяет, исчерпан ли лимит переходов. */
    public boolean isLimitExhausted() {
        return currentClicks.get() >= clickLimit;
    }

    /** Атомарно увеличивает счётчик переходов. */
    public int incrementClicks() {
        return currentClicks.incrementAndGet();
    }

    /** Проверяет, является ли указанный UUID владельцем ссылки. */
    public boolean isOwnedBy(UUID uuid) {
        return ownerUuid.equals(uuid);
    }

    /** Обновляет лимит переходов (только для владельца). */
    public void updateClickLimit(int newLimit) {
        if (newLimit <= 0) {
            throw new IllegalArgumentException("Лимит должен быть положительным числом");
        }
        this.clickLimit = newLimit;
    }

    public String getShortCode() {
        return shortCode;
    }

    public String getOriginalUrl() {
        return originalUrl;
    }

    public UUID getOwnerUuid() {
        return ownerUuid;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getExpiresAt() {
        return expiresAt;
    }

    public int getClickLimit() {
        return clickLimit;
    }

    public int getCurrentClicks() {
        return currentClicks.get();
    }

    /**
     * Возвращает количество оставшихся переходов. Используется в CLI для информирования
     * пользователя.
     */
    public int getRemainingClicks() {
        return Math.max(0, clickLimit - currentClicks.get());
    }

    @Override
    public String toString() {
        return String.format(
                "[%s] %s → %s (осталось переходов: %d, истекает: %s)",
                shortCode,
                originalUrl,
                isActive() ? "активна" : "неактивна",
                getRemainingClicks(),
                expiresAt);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        ShortLink shortLink = (ShortLink) o;
        return Objects.equals(shortCode, shortLink.shortCode);
    }

    @Override
    public int hashCode() {
        return Objects.hash(shortCode);
    }
}
