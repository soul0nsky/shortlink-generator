package ru.mifi.shortlink.service;

import java.security.SecureRandom;
import java.util.UUID;
import ru.mifi.shortlink.repository.LinkRepository;

/**
 * Генератор уникальных коротких кодов для ссылок.
 *
 * <p>Алгоритм: 1. Генерируем случайный код из безопасного алфавита 2. Проверяем уникальность в
 * репозитории 3. При коллизии — регенерируем (до MAX_ATTEMPTS)
 *
 * <p>Используем SecureRandom для криптографически стойкой случайности.
 */
public class CodeGenerator {

    // Алфавит без похожих символов (0/O, 1/l/I) для удобства чтения
    private static final String ALPHABET =
            "ABCDEFGHJKLMNPQRSTUVWXYZabcdefghjkmnpqrstuvwxyz23456789";
    private static final int MAX_GENERATION_ATTEMPTS = 100;

    private final SecureRandom random;
    private final LinkRepository repository;
    private final int codeLength;

    public CodeGenerator(LinkRepository repository, int codeLength) {
        this.random = new SecureRandom();
        this.repository = repository;
        this.codeLength = codeLength;
    }

    /**
     * Генерирует уникальный короткий код.
     *
     * <p>Гарантия уникальности обеспечивается проверкой в репозитории. При невозможности
     * сгенерировать уникальный код за MAX_ATTEMPTS выбрасывает исключение (крайне маловероятно при
     * разумной длине кода).
     *
     * @param ownerUuid UUID владельца
     * @return уникальный короткий код
     */
    public String generate(UUID ownerUuid) {
        for (int attempt = 0; attempt < MAX_GENERATION_ATTEMPTS; attempt++) {
            String code = generateRandomCode();

            // Проверяем уникальность в хранилище
            if (!repository.existsByShortCode(code)) {
                return code;
            }
        }

        throw new IllegalStateException(
                "Не удалось сгенерировать уникальный код после "
                        + MAX_GENERATION_ATTEMPTS
                        + " попыток. "
                        + "Рекомендуется увеличить длину кода в конфигурации.");
    }

    /**
     * Генерирует случайный код заданной длины.
     *
     * <p>Использует StringBuilder для эффективности при конкатенации строк.
     */
    private String generateRandomCode() {
        StringBuilder code = new StringBuilder(codeLength);

        for (int i = 0; i < codeLength; i++) {
            int index = random.nextInt(ALPHABET.length());
            code.append(ALPHABET.charAt(index));
        }

        return code.toString();
    }

    /**
     * Вычисляет теоретическое количество возможных комбинаций. Полезно для понимания вероятности
     * коллизий.
     */
    public long getPossibleCombinations() {
        return (long) Math.pow(ALPHABET.length(), codeLength);
    }

    /** Возвращает информацию о настройках генератора. */
    public String getInfo() {
        return String.format(
                "CodeGenerator: длина=%d, алфавит=%d символов, комбинаций=%.2e",
                codeLength, ALPHABET.length(), (double) getPossibleCombinations());
    }
}
