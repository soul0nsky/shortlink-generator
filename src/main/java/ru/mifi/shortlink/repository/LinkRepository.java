package ru.mifi.shortlink.repository;

import ru.mifi.shortlink.domain.ShortLink;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Интерфейс репозитория для работы с короткими ссылками.
 * Позволяет в будущем легко заменить in-memory хранилище на БД.
 */
public interface LinkRepository {

    /**
     * Сохраняет ссылку в хранилище.
     */
    void save(ShortLink link);

    /**
     * Находит ссылку по короткому коду.
     */
    Optional<ShortLink> findByShortCode(String shortCode);

    /**
     * Возвращает все ссылки пользователя.
     */
    List<ShortLink> findByOwner(UUID ownerUuid);

    /**
     * Удаляет ссылку по короткому коду.
     */
    boolean delete(String shortCode);

    /**
     * Удаляет все просроченные ссылки.
     * @return количество удалённых ссылок
     */
    int removeExpired();

    /**
     * Проверяет существование кода (для гарантии уникальности).
     */
    boolean existsByShortCode(String shortCode);

    /**
     * Возвращает все ссылки (для админских целей и сохранения).
     */
    List<ShortLink> findAll();

    /**
     * Общее количество ссылок в хранилище.
     */
    int count();
}