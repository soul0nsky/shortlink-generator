package ru.mifi.shortlink.service;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import ru.mifi.shortlink.exception.InvalidUrlException;

/**
 * Тесты для валидатора URL.
 *
 * <p>- продуманная валидация URL.
 */
@DisplayName("UrlValidator Tests")
class UrlValidatorTest {

    @Test
    @DisplayName("Валидирует корректный URL с https")
    void shouldValidateHttpsUrl() {
        String result = UrlValidator.validate("https://example.com");
        assertEquals("https://example.com", result);
    }

    @Test
    @DisplayName("Валидирует корректный URL с http")
    void shouldValidateHttpUrl() {
        String result = UrlValidator.validate("http://example.com");
        assertEquals("http://example.com", result);
    }

    @Test
    @DisplayName("Добавляет https:// если схема отсутствует")
    void shouldAddHttpsSchemeIfMissing() {
        String result = UrlValidator.validate("example.com");
        assertEquals("https://example.com", result);
    }

    @Test
    @DisplayName("Валидирует URL с путём и параметрами")
    void shouldValidateUrlWithPathAndParams() {
        String url = "https://example.com/path/to/page?param=value&foo=bar";
        String result = UrlValidator.validate(url);
        assertEquals(url, result);
    }

    @Test
    @DisplayName("Выбрасывает исключение для пустого URL")
    void shouldThrowForEmptyUrl() {
        assertThrows(InvalidUrlException.class, () -> UrlValidator.validate(""));
        assertThrows(InvalidUrlException.class, () -> UrlValidator.validate("   "));
        assertThrows(InvalidUrlException.class, () -> UrlValidator.validate(null));
    }

    @Test
    @DisplayName("Выбрасывает исключение для URL без домена")
    void shouldThrowForUrlWithoutDomain() {
        assertThrows(InvalidUrlException.class, () -> UrlValidator.validate("https://"));
    }

    @ParameterizedTest
    @ValueSource(
            strings = {
                "https://google.com",
                "http://example.org/page",
                "https://sub.domain.co.uk/path?q=1",
                "https://localhost:8080"
            })
    @DisplayName("Корректные URL проходят валидацию")
    void shouldAcceptValidUrls(String url) {
        assertDoesNotThrow(() -> UrlValidator.validate(url));
    }

    @Test
    @DisplayName("isValid возвращает true для корректных URL")
    void shouldReturnTrueForValidUrls() {
        assertTrue(UrlValidator.isValid("https://example.com"));
        assertTrue(UrlValidator.isValid("http://test.org"));
    }

    @Test
    @DisplayName("isValid возвращает false для некорректных URL")
    void shouldReturnFalseForInvalidUrls() {
        assertFalse(UrlValidator.isValid(""));
        assertFalse(UrlValidator.isValid(null));
        assertFalse(UrlValidator.isValid("not a url at all"));
    }
}
