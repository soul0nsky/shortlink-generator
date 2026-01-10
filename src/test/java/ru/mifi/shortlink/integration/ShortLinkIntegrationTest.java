package ru.mifi.shortlink.integration;

import static org.junit.jupiter.api.Assertions.*;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;
import org.junit.jupiter.api.*;
import ru.mifi.shortlink.config.AppConfig;
import ru.mifi.shortlink.domain.ShortLink;
import ru.mifi.shortlink.exception.LinkExpiredException;
import ru.mifi.shortlink.repository.InMemoryLinkRepository;
import ru.mifi.shortlink.repository.LinkRepository;
import ru.mifi.shortlink.service.CleanupScheduler;
import ru.mifi.shortlink.service.LinkService;
import ru.mifi.shortlink.service.LinkServiceImpl;

/**
 * Интеграционные тесты — проверяют полный workflow приложения.
 *
 * <p>- Создание ссылок разными пользователями с уникальными кодами - Исчерпание лимита переходов -
 * Истечение времени жизни и автоудаление - Права доступа (удаление/редактирование только
 * владельцем)
 */
@DisplayName("Integration Tests")
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class ShortLinkIntegrationTest {

    private static final String TEST_DATA_FILE = "integration_test_links.json";

    private LinkRepository repository;
    private LinkService service;
    private AppConfig config;

    @BeforeEach
    void setUp() {
        // Удаляем тестовый файл перед каждым тестом
        try {
            Files.deleteIfExists(Path.of(TEST_DATA_FILE));
        } catch (Exception ignored) {
        }

        config = new AppConfig();
        repository = new InMemoryLinkRepository(TEST_DATA_FILE);
        service = new LinkServiceImpl(repository, config);
    }

    @AfterEach
    void tearDown() {
        // Удаляем тестовый файл после теста
        try {
            Files.deleteIfExists(Path.of(TEST_DATA_FILE));
        } catch (Exception ignored) {
        }
    }

    @Test
    @Order(1)
    @DisplayName("Полный цикл: создание → переходы → блокировка")
    void shouldCompleteFullCycleCreateTransitionBlock() {
        UUID user = UUID.randomUUID();

        // Создаём ссылку с лимитом 3
        ShortLink link = service.createShortLink("https://example.com", user, 3, 3600L);
        String code = link.getShortCode();

        // Три успешных перехода
        assertEquals("https://example.com", service.resolveAndTrack(code));
        assertEquals("https://example.com", service.resolveAndTrack(code));
        assertEquals("https://example.com", service.resolveAndTrack(code));

        // Четвёртый переход должен быть заблокирован
        LinkExpiredException ex =
                assertThrows(LinkExpiredException.class, () -> service.resolveAndTrack(code));
        assertEquals(LinkExpiredException.Reason.LIMIT_EXHAUSTED, ex.getReason());
    }

    @Test
    @Order(2)
    @DisplayName("Разные пользователи получают уникальные коды для одного URL")
    void shouldGenerateUniqueCodesForDifferentUsers() {
        UUID user1 = UUID.randomUUID();
        UUID user2 = UUID.randomUUID();
        UUID user3 = UUID.randomUUID();

        String sameUrl = "https://example.com";

        ShortLink link1 = service.createShortLink(sameUrl, user1);
        ShortLink link2 = service.createShortLink(sameUrl, user2);
        ShortLink link3 = service.createShortLink(sameUrl, user3);

        // Все коды уникальны
        assertNotEquals(link1.getShortCode(), link2.getShortCode());
        assertNotEquals(link2.getShortCode(), link3.getShortCode());
        assertNotEquals(link1.getShortCode(), link3.getShortCode());

        // Но ведут на один URL
        assertEquals(sameUrl, link1.getOriginalUrl());
        assertEquals(sameUrl, link2.getOriginalUrl());
        assertEquals(sameUrl, link3.getOriginalUrl());
    }

    @Test
    @Order(3)
    @DisplayName("TTL: ссылка блокируется после истечения времени")
    void shouldBlockAfterTtlExpires() throws InterruptedException {
        UUID user = UUID.randomUUID();

        // Создаём ссылку с TTL 1 секунда
        ShortLink link = service.createShortLink("https://example.com", user, 100, 1L);
        String code = link.getShortCode();

        // Сразу после создания работает
        assertEquals("https://example.com", service.resolveAndTrack(code));

        // Ждём 1.5 секунды
        Thread.sleep(1500);

        // Теперь должна быть заблокирована
        LinkExpiredException ex =
                assertThrows(LinkExpiredException.class, () -> service.resolveAndTrack(code));
        assertEquals(LinkExpiredException.Reason.TTL_EXPIRED, ex.getReason());
    }

    @Test
    @Order(4)
    @DisplayName("Автоочистка удаляет просроченные ссылки")
    void shouldAutoCleanupExpiredLinks() throws InterruptedException {
        UUID user = UUID.randomUUID();

        // Создаём 3 ссылки: 2 с коротким TTL, 1 с длинным
        service.createShortLink("https://short1.com", user, 10, 1L);
        service.createShortLink("https://short2.com", user, 10, 1L);
        ShortLink longLink = service.createShortLink("https://long.com", user, 10, 3600L);

        assertEquals(3, service.getUserLinks(user).size());

        // Ждём истечения коротких
        Thread.sleep(1500);

        // Запускаем очистку
        CleanupScheduler scheduler = new CleanupScheduler(repository, 1);
        int removed = scheduler.forceCleanup();

        assertEquals(2, removed);
        assertEquals(1, service.getUserLinks(user).size());
        assertEquals(longLink.getShortCode(), service.getUserLinks(user).get(0).getShortCode());
    }

    @Test
    @Order(5)
    @DisplayName("Мультипользовательский режим: изоляция данных")
    void shouldIsolateUserData() {
        UUID user1 = UUID.randomUUID();
        UUID user2 = UUID.randomUUID();

        // User1 создаёт 2 ссылки
        ShortLink link1 = service.createShortLink("https://u1-link1.com", user1);
        service.createShortLink("https://u1-link2.com", user1);

        // User2 создаёт 3 ссылки
        service.createShortLink("https://u2-link1.com", user2);
        service.createShortLink("https://u2-link2.com", user2);
        service.createShortLink("https://u2-link3.com", user2);

        // Проверяем изоляцию
        assertEquals(2, service.getUserLinks(user1).size());
        assertEquals(3, service.getUserLinks(user2).size());

        // User2 не может удалить ссылку User1
        assertThrows(
                ru.mifi.shortlink.exception.AccessDeniedException.class,
                () -> service.deleteLink(link1.getShortCode(), user2));

        // User1 успешно удаляет свою ссылку
        assertDoesNotThrow(() -> service.deleteLink(link1.getShortCode(), user1));
        assertEquals(1, service.getUserLinks(user1).size());
    }

    @Test
    @Order(6)
    @DisplayName("Персистентность: данные сохраняются между запусками")
    void shouldPersistDataBetweenRestarts() {
        UUID user = UUID.randomUUID();

        // Создаём ссылку
        ShortLink link = service.createShortLink("https://persist.com", user);
        String code = link.getShortCode();

        // "Перезапускаем" — создаём новый репозиторий с тем же файлом
        LinkRepository newRepository = new InMemoryLinkRepository(TEST_DATA_FILE);
        LinkService newService = new LinkServiceImpl(newRepository, config);

        // Ссылка должна быть доступна
        ShortLink loaded = newService.getLinkInfo(code);
        assertNotNull(loaded);
        assertEquals("https://persist.com", loaded.getOriginalUrl());
        assertEquals(user, loaded.getOwnerUuid());
    }

    @Test
    @Order(7)
    @DisplayName("Редактирование лимита влияет на доступность ссылки")
    void shouldAffectAvailabilityAfterLimitEdit() {
        UUID user = UUID.randomUUID();

        // Создаём ссылку с лимитом 2
        ShortLink link = service.createShortLink("https://example.com", user, 2, 3600L);
        String code = link.getShortCode();

        // Делаем 2 перехода — лимит исчерпан
        service.resolveAndTrack(code);
        service.resolveAndTrack(code);

        // Переход заблокирован
        assertThrows(LinkExpiredException.class, () -> service.resolveAndTrack(code));

        // Увеличиваем лимит до 5
        service.updateLinkLimit(code, user, 5);

        // Теперь переход возможен
        assertEquals("https://example.com", service.resolveAndTrack(code));
    }
}
