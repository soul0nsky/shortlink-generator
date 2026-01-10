package ru.mifi.shortlink.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import ru.mifi.shortlink.repository.InMemoryLinkRepository;
import ru.mifi.shortlink.repository.LinkRepository;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Тесты для генератора коротких кодов.
 *
 * - алгоритм сокращения и механизм уникальности.
 */
@DisplayName("CodeGenerator Tests")
class CodeGeneratorTest {

    private LinkRepository repository;
    private CodeGenerator generator;
    private UUID testUser;

    @BeforeEach
    void setUp() {
        repository = new InMemoryLinkRepository("test_links.json");
        generator = new CodeGenerator(repository, 6);
        testUser = UUID.randomUUID();
    }

    @Test
    @DisplayName("Генерирует код заданной длины")
    void shouldGenerateCodeWithCorrectLength() {
        String code = generator.generate(testUser);
        assertEquals(6, code.length());
    }

    @Test
    @DisplayName("Генерирует уникальные коды")
    void shouldGenerateUniqueCodes() {
        Set<String> codes = new HashSet<>();

        for (int i = 0; i < 100; i++) {
            String code = generator.generate(testUser);
            assertFalse(codes.contains(code), "Обнаружена коллизия: " + code);
            codes.add(code);
        }

        assertEquals(100, codes.size());
    }

    @Test
    @DisplayName("Генерирует коды только из допустимого алфавита")
    void shouldGenerateCodeFromValidAlphabet() {
        String validChars = "ABCDEFGHJKLMNPQRSTUVWXYZabcdefghjkmnpqrstuvwxyz23456789";

        for (int i = 0; i < 50; i++) {
            String code = generator.generate(testUser);

            for (char c : code.toCharArray()) {
                assertTrue(validChars.indexOf(c) >= 0,
                        "Недопустимый символ в коде: " + c);
            }
        }
    }

    @Test
    @DisplayName("Возвращает информацию о возможных комбинациях")
    void shouldReturnPossibleCombinations() {
        long combinations = generator.getPossibleCombinations();
        assertTrue(combinations > 0);

        // Для алфавита 57 символов и длины 6: 57^6 = 34,296,447,249 (34 млрд достаточно для уникальности)
        assertTrue(combinations > 1_000_000);
    }
}