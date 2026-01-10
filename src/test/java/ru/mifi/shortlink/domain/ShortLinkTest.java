package ru.mifi.shortlink.domain;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Тесты для доменной модели ShortLink.
 *
 * - лимит переходов
 * - время жизни
 * - проверка владельца
 */
@DisplayName("ShortLink Domain Tests")
class ShortLinkTest {

    private UUID ownerUuid;
    private ShortLink link;

    @BeforeEach
    void setUp() {
        ownerUuid = UUID.randomUUID();
        link = new ShortLink("abc123", "https://example.com", ownerUuid, 5, 3600);
    }

    @Test
    @DisplayName("Создаёт ссылку с корректными параметрами")
    void shouldCreateLinkWithCorrectParameters() {
        assertEquals("abc123", link.getShortCode());
        assertEquals("https://example.com", link.getOriginalUrl());
        assertEquals(ownerUuid, link.getOwnerUuid());
        assertEquals(5, link.getClickLimit());
        assertEquals(0, link.getCurrentClicks());
    }

    @Test
    @DisplayName("Новая ссылка активна")
    void shouldBeActiveWhenNew() {
        assertTrue(link.isActive());
        assertFalse(link.isExpired());
        assertFalse(link.isLimitExhausted());
    }

    @Test
    @DisplayName("Увеличивает счётчик переходов")
    void shouldIncrementClicksCorrectly() {
        assertEquals(0, link.getCurrentClicks());

        link.incrementClicks();
        assertEquals(1, link.getCurrentClicks());

        link.incrementClicks();
        assertEquals(2, link.getCurrentClicks());
    }

    @Test
    @DisplayName("Корректно вычисляет оставшиеся переходы")
    void shouldCalculateRemainingClicks() {
        assertEquals(5, link.getRemainingClicks());

        link.incrementClicks();
        link.incrementClicks();
        assertEquals(3, link.getRemainingClicks());
    }

    @Test
    @DisplayName("Определяет исчерпание лимита")
    void shouldDetectLimitExhaustion() {
        for (int i = 0; i < 5; i++) {
            assertFalse(link.isLimitExhausted());
            link.incrementClicks();
        }

        assertTrue(link.isLimitExhausted());
        assertEquals(0, link.getRemainingClicks());
    }

    @Test
    @DisplayName("Становится неактивной при исчерпании лимита")
    void shouldBecomeInactiveWhenLimitExhausted() {
        for (int i = 0; i < 5; i++) {
            link.incrementClicks();
        }

        assertFalse(link.isActive());
    }

    @Test
    @DisplayName("Корректно проверяет владельца")
    void shouldVerifyOwnership() {
        assertTrue(link.isOwnedBy(ownerUuid));
        assertFalse(link.isOwnedBy(UUID.randomUUID()));
    }

    @Test
    @DisplayName("Обновляет лимит переходов")
    void shouldUpdateClickLimit() {
        link.updateClickLimit(10);
        assertEquals(10, link.getClickLimit());
    }

    @Test
    @DisplayName("Выбрасывает исключение при невалидном лимите")
    void shouldThrowOnInvalidLimit() {
        assertThrows(IllegalArgumentException.class, () -> link.updateClickLimit(0));
        assertThrows(IllegalArgumentException.class, () -> link.updateClickLimit(-5));
    }

    @Test
    @DisplayName("Ссылка с коротким TTL истекает")
    void shouldExpireWithShortTtl() throws InterruptedException {
        ShortLink shortLivedLink = new ShortLink("exp123", "https://example.com", ownerUuid, 10, 1);

        assertTrue(shortLivedLink.isActive());

        // Ждём чуть больше секунды
        Thread.sleep(1100);

        assertTrue(shortLivedLink.isExpired());
        assertFalse(shortLivedLink.isActive());
    }

    @Test
    @DisplayName("equals и hashCode работают корректно")
    void shouldImplementEqualsAndHashCode() {
        ShortLink same = new ShortLink("abc123", "https://other.com", UUID.randomUUID(), 100, 7200);
        ShortLink different = new ShortLink("xyz789", "https://example.com", ownerUuid, 5, 3600);

        assertEquals(link, same); // Равны по shortCode
        assertNotEquals(link, different);
        assertEquals(link.hashCode(), same.hashCode());
    }
}