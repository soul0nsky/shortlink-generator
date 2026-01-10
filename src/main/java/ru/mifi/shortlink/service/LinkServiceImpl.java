package ru.mifi.shortlink.service;

import java.util.List;
import java.util.UUID;
import ru.mifi.shortlink.config.AppConfig;
import ru.mifi.shortlink.domain.ShortLink;
import ru.mifi.shortlink.exception.AccessDeniedException;
import ru.mifi.shortlink.exception.LinkExpiredException;
import ru.mifi.shortlink.exception.LinkNotFoundException;
import ru.mifi.shortlink.repository.LinkRepository;

/** Реализация бизнес-логики сервиса коротких ссылок. */
public class LinkServiceImpl implements LinkService {

    private final LinkRepository repository;
    private final CodeGenerator codeGenerator;
    private final AppConfig config;

    public LinkServiceImpl(LinkRepository repository, AppConfig config) {
        this.repository = repository;
        this.config = config;
        this.codeGenerator = new CodeGenerator(repository, config.getShortCodeLength());
    }

    @Override
    public ShortLink createShortLink(String originalUrl, UUID ownerUuid) {
        return createShortLink(originalUrl, ownerUuid, null, null);
    }

    @Override
    public ShortLink createShortLink(
            String originalUrl, UUID ownerUuid, Integer clickLimit, Long ttlSeconds) {
        // Валидация URL
        String validatedUrl = UrlValidator.validate(originalUrl);

        // Определяем параметры (дефолтные из конфига или пользовательские)
        int limit =
                (clickLimit != null && clickLimit > 0) ? clickLimit : config.getDefaultClickLimit();

        long ttl =
                (ttlSeconds != null && ttlSeconds > 0) ? ttlSeconds : config.getDefaultTtlSeconds();

        // Генерируем уникальный код
        String shortCode = codeGenerator.generate(ownerUuid);

        // Создаём и сохраняем ссылку
        ShortLink link = new ShortLink(shortCode, validatedUrl, ownerUuid, limit, ttl);
        repository.save(link);

        return link;
    }

    @Override
    public String resolveAndTrack(String shortCode) {
        // Находим ссылку
        ShortLink link =
                repository
                        .findByShortCode(shortCode)
                        .orElseThrow(() -> new LinkNotFoundException(shortCode));

        // Проверяем время жизни
        if (link.isExpired()) {
            // Удаляем просроченную ссылку
            repository.delete(shortCode);
            throw new LinkExpiredException(shortCode, LinkExpiredException.Reason.TTL_EXPIRED);
        }

        // Проверяем лимит переходов
        if (link.isLimitExhausted()) {
            throw new LinkExpiredException(shortCode, LinkExpiredException.Reason.LIMIT_EXHAUSTED);
        }

        // Увеличиваем счётчик переходов (атомарно)
        link.incrementClicks();

        // Сохраняем обновлённое состояние
        repository.save(link);

        // Возвращаем URL для редиректа
        return link.getOriginalUrl();
    }

    @Override
    public List<ShortLink> getUserLinks(UUID ownerUuid) {
        return repository.findByOwner(ownerUuid);
    }

    @Override
    public void deleteLink(String shortCode, UUID requestingUser) {
        ShortLink link =
                repository
                        .findByShortCode(shortCode)
                        .orElseThrow(() -> new LinkNotFoundException(shortCode));

        // Проверяем права
        if (!link.isOwnedBy(requestingUser)) {
            throw new AccessDeniedException(shortCode, requestingUser);
        }

        repository.delete(shortCode);
    }

    @Override
    public void updateLinkLimit(String shortCode, UUID requestingUser, int newLimit) {
        ShortLink link =
                repository
                        .findByShortCode(shortCode)
                        .orElseThrow(() -> new LinkNotFoundException(shortCode));

        // Проверяем права
        if (!link.isOwnedBy(requestingUser)) {
            throw new AccessDeniedException(shortCode, requestingUser);
        }

        // Обновляем лимит
        link.updateClickLimit(newLimit);
        repository.save(link);
    }

    @Override
    public ShortLink getLinkInfo(String shortCode) {
        return repository
                .findByShortCode(shortCode)
                .orElseThrow(() -> new LinkNotFoundException(shortCode));
    }

    @Override
    public int getActiveLinksCount() {
        return (int) repository.findAll().stream().filter(ShortLink::isActive).count();
    }
}
