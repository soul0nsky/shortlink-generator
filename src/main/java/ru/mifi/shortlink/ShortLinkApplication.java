package ru.mifi.shortlink;

import ru.mifi.shortlink.cli.ConsoleInterface;
import ru.mifi.shortlink.config.AppConfig;
import ru.mifi.shortlink.repository.InMemoryLinkRepository;
import ru.mifi.shortlink.repository.LinkRepository;
import ru.mifi.shortlink.service.CleanupScheduler;
import ru.mifi.shortlink.service.LinkService;
import ru.mifi.shortlink.service.LinkServiceImpl;

/**
 * Точка входа в приложение. - Чистые слои (config → repository → service → cli) - Dependency
 * Injection (зависимости передаются через конструкторы) - Легко тестируемая структура
 */
public class ShortLinkApplication {

    public static void main(String[] args) {
        System.out.println("Запуск сервиса сокращения ссылок...");
        System.out.println();

        // 1. Загружаем конфигурацию
        AppConfig config = new AppConfig();

        // 2. Создаём репозиторий (загружает данные из JSON)
        LinkRepository repository = new InMemoryLinkRepository(config.getDataFilePath());

        // 3. Создаём сервис бизнес-логики
        LinkService linkService = new LinkServiceImpl(repository, config);

        // 4. Запускаем планировщик автоочистки просроченных ссылок
        CleanupScheduler cleanupScheduler =
                new CleanupScheduler(repository, config.getCleanupIntervalSeconds());
        cleanupScheduler.start();

        // 5. Запускаем консольный интерфейс
        ConsoleInterface cli = new ConsoleInterface(linkService, config);

        // Добавляем shutdown hook для корректного завершения
        Runtime.getRuntime()
                .addShutdownHook(
                        new Thread(
                                () -> {
                                    System.out.println();
                                    System.out.println("Завершение работы...");
                                    cleanupScheduler.stop();
                                }));

        // Запуск интерактивного режима
        cli.start();

        cleanupScheduler.stop();
    }
}
