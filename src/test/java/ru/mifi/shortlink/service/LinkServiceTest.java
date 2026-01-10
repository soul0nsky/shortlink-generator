package ru.mifi.shortlink.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import ru.mifi.shortlink.config.AppConfig;
import ru.mifi.shortlink.domain.ShortLink;
import ru.mifi.shortlink.exception.AccessDeniedException;
import ru.mifi.shortlink.exception.InvalidUrlException;
import ru.mifi.shortlink.exception.LinkExpiredException;
import ru.mifi.shortlink.exception.LinkNotFoundException;
import ru.mifi.shortlink.repository.InMemoryLinkRepository;
import ru.mifi.shortlink.repository.LinkRepository;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Тесты для сервиса коротких ссылок.
 *
 * - создание уникальных ссылок
 * - лимит переходов и блокировка
 * - контроль доступа
 * - уведомления об исчерпании лимита
 */
@DisplayName("LinkService Tests")
class LinkServiceTest {

    private LinkRepository repository;
    private LinkService service;
    private AppConfig config;
    private UUID userUuid;

    @BeforeEach
    void setUp() {
        config = new AppConfig();
        repository = new InMemoryLinkRepository("test_service_links.json");
        service = new LinkServiceImpl(repository, config);
        userUuid = UUID.randomUUID();
    }

    @Test
    @DisplayName("Создаёт короткую ссылку с дефолтными параметрами")
    void shouldCreateShortLinkWithDefaults() {
        ShortLink link = service.createShortLink("https://example.com", userUuid);

        assertNotNull(link);
        assertNotNull(link.getShortCode());
        assertEquals("https://example.com", link.getOriginalUrl());
        assertEquals(userUuid, link.getOwnerUuid());
        assertEquals(config.getDefaultClickLimit(), link.getClickLimit());
    }

    @Test
    @DisplayName("Создаёт ссылку с пользовательскими параметрами")
    void shouldCreateShortLinkWithCustomParams() {
        ShortLink link = service.createShortLink("https://example.com", userUuid, 50, 7200L);

        assertEquals(50, link.getClickLimit());
    }

    @Test
    @DisplayName("Выбрасывает исключение для невалидного URL")
    void shouldThrowForInvalidUrl() {
        assertThrows(InvalidUrlException.class,
                () -> service.createShortLink("", userUuid));
    }

    @Test
    @DisplayName("Резолвит ссылку и увеличивает счётчик")
    void shouldResolveAndTrack() {
        ShortLink link = service.createShortLink("https://example.com", userUuid);
        String shortCode = link.getShortCode();

        String resolved = service.resolveAndTrack(shortCode);

        assertEquals("https://example.com", resolved);

        ShortLink updated = service.getLinkInfo(shortCode);
        assertEquals(1, updated.getCurrentClicks());
    }

    @Test
    @DisplayName("Выбрасывает исключение для несуществующей ссылки")
    void shouldThrowForNonExistentLink() {
        assertThrows(LinkNotFoundException.class,
                () -> service.resolveAndTrack("nonexistent"));
    }

    @Test
    @DisplayName("Блокирует переход при исчерпании лимита")
    void shouldBlockWhenLimitExhausted() {
        ShortLink link = service.createShortLink("https://example.com", userUuid, 2, 3600L);
        String shortCode = link.getShortCode();

        // Первые два перехода успешны
        service.resolveAndTrack(shortCode);
        service.resolveAndTrack(shortCode);

        // Третий должен выбросить исключение
        LinkExpiredException ex = assertThrows(LinkExpiredException.class,
                () -> service.resolveAndTrack(shortCode));

        assertEquals(LinkExpiredException.Reason.LIMIT_EXHAUSTED, ex.getReason());
    }

    @Test
    @DisplayName("Возвращает все ссылки пользователя")
    void shouldReturnUserLinks() {
        service.createShortLink("https://example1.com", userUuid);
        service.createShortLink("https://example2.com", userUuid);
        service.createShortLink("https://example3.com", userUuid);

        List<ShortLink> links = service.getUserLinks(userUuid);

        assertEquals(3, links.size());
    }

    @Test
    @DisplayName("Не возвращает ссылки другого пользователя")
    void shouldNotReturnOtherUserLinks() {
        UUID otherUser = UUID.randomUUID();

        service.createShortLink("https://example1.com", userUuid);
        service.createShortLink("https://example2.com", otherUser);

        List<ShortLink> userLinks = service.getUserLinks(userUuid);
        List<ShortLink> otherLinks = service.getUserLinks(otherUser);

        assertEquals(1, userLinks.size());
        assertEquals(1, otherLinks.size());
    }

    @Test
    @DisplayName("Удаляет ссылку владельцем")
    void shouldDeleteLinkByOwner() {
        ShortLink link = service.createShortLink("https://example.com", userUuid);
        String shortCode = link.getShortCode();

        assertDoesNotThrow(() -> service.deleteLink(shortCode, userUuid));
        assertThrows(LinkNotFoundException.class, () -> service.getLinkInfo(shortCode));
    }

    @Test
    @DisplayName("Запрещает удаление чужой ссылки")
    void shouldDenyDeletionByNonOwner() {
        ShortLink link = service.createShortLink("https://example.com", userUuid);
        UUID otherUser = UUID.randomUUID();

        assertThrows(AccessDeniedException.class,
                () -> service.deleteLink(link.getShortCode(), otherUser));
    }

    @Test
    @DisplayName("Обновляет лимит ссылки владельцем")
    void shouldUpdateLimitByOwner() {
        ShortLink link = service.createShortLink("https://example.com", userUuid);

        service.updateLinkLimit(link.getShortCode(), userUuid, 100);

        ShortLink updated = service.getLinkInfo(link.getShortCode());
        assertEquals(100, updated.getClickLimit());
    }

    @Test
    @DisplayName("Запрещает обновление чужой ссылки")
    void shouldDenyUpdateByNonOwner() {
        ShortLink link = service.createShortLink("https://example.com", userUuid);
        UUID otherUser = UUID.randomUUID();

        assertThrows(AccessDeniedException.class,
                () -> service.updateLinkLimit(link.getShortCode(), otherUser, 100));
    }
}