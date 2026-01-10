package ru.mifi.shortlink.domain;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/**
 * Доменная модель пользователя.
 *
 * UUID генерируется при входе, но сохраняется после создания короткой ссылки
 */
public class User {

    private final UUID uuid;
    private final Instant createdAt;

    /**
     * Создаёт нового пользователя с автоматически сгенерированным UUID.
     * Используется при первом обращении к системе.
     */
    public User() {
        this.uuid = UUID.randomUUID();
        this.createdAt = Instant.now();
    }

    /**
     * Восстанавливает пользователя по существующему UUID.
     * Используется при повторном входе или загрузке из файла.
     */
    public User(UUID uuid, Instant createdAt) {
        this.uuid = Objects.requireNonNull(uuid, "UUID не может быть null");
        this.createdAt = createdAt != null ? createdAt : Instant.now();
    }

    /**
     * Восстанавливает пользователя по строковому представлению UUID.
     * Используется при вводе UUID из консоли.
     */
//    public static User fromString(String uuidString) {
//        try {
//            UUID uuid = UUID.fromString(uuidString.trim());
//            return new User(uuid, null);
//        } catch (IllegalArgumentException e) {
//            throw new IllegalArgumentException("Некорректный формат UUID: " + uuidString);
//        }
//    }

    public UUID getUuid() { return uuid; }
//    public Instant getCreatedAt() { return createdAt; }

    /**
     * Возвращает короткое представление UUID для отображения в CLI.
     */
    public String getShortId() {
        return uuid.toString().substring(0, 8);
    }

    @Override
    public String toString() {
        return String.format("User[%s, создан: %s]", getShortId(), createdAt);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        User user = (User) o;
        return Objects.equals(uuid, user.uuid);
    }

    @Override
    public int hashCode() {
        return Objects.hash(uuid);
    }
}