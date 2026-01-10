package ru.mifi.shortlink.service;

import ru.mifi.shortlink.domain.ShortLink;

import java.util.List;
import java.util.UUID;

/**
 * Интерфейс сервиса для работы с короткими ссылками (принцип SOLID - Interface Segregation и Dependency Inversion)
 *
 * Определяет контракт бизнес-операций, не зависящий от реализации.
 */
public interface LinkService {

    /**
     * Создаёт короткую ссылку для указанного URL.
     *
     * @param originalUrl оригинальный URL
     * @param ownerUuid UUID владельца
     * @return созданная короткая ссылка
     */
    ShortLink createShortLink(String originalUrl, UUID ownerUuid);

    /**
     * Создаёт короткую ссылку с пользовательскими параметрами.
     *
     * @param originalUrl оригинальный URL
     * @param ownerUuid UUID владельца
     * @param clickLimit лимит переходов (если null - используется дефолтный)
     * @param ttlSeconds время жизни в секундах (если null - используется дефолтное)
     * @return созданная короткая ссылка
     */
    ShortLink createShortLink(String originalUrl, UUID ownerUuid, Integer clickLimit, Long ttlSeconds);

    /**
     * Выполняет переход по короткой ссылке.
     *
     * @param shortCode короткий код
     * @return оригинальный URL для редиректа
     * @throws ru.mifi.shortlink.exception.LinkNotFoundException если ссылка не найдена
     * @throws ru.mifi.shortlink.exception.LinkExpiredException если ссылка недоступна
     */
    String resolveAndTrack(String shortCode);

    /**
     * Возвращает все ссылки пользователя.
     */
    List<ShortLink> getUserLinks(UUID ownerUuid);

    /**
     * Удаляет ссылку.
     *
     * @param shortCode короткий код
     * @param requestingUser UUID пользователя, запрашивающего удаление
     * @throws ru.mifi.shortlink.exception.AccessDeniedException если пользователь не владелец
     */
    void deleteLink(String shortCode, UUID requestingUser);

    /**
     * Обновляет лимит переходов для ссылки.
     */
    void updateLinkLimit(String shortCode, UUID requestingUser, int newLimit);

    /**
     * Получает информацию о ссылке.
     */
    ShortLink getLinkInfo(String shortCode);

    /**
     * Возвращает общее количество активных ссылок.
     */
    int getActiveLinksCount();
}