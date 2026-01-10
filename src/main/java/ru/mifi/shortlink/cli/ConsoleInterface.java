package ru.mifi.shortlink.cli;

import java.awt.Desktop;
import java.io.IOException;
import java.net.URI;
import java.net.URISyntaxException;
import java.util.List;
import java.util.Scanner;
import java.util.UUID;
import ru.mifi.shortlink.config.AppConfig;
import ru.mifi.shortlink.domain.ShortLink;
import ru.mifi.shortlink.domain.User;
import ru.mifi.shortlink.exception.AccessDeniedException;
import ru.mifi.shortlink.exception.InvalidUrlException;
import ru.mifi.shortlink.exception.LinkExpiredException;
import ru.mifi.shortlink.exception.LinkNotFoundException;
import ru.mifi.shortlink.service.LinkService;

/** Консольный интерфейс приложения. */
public class ConsoleInterface {

    private final LinkService linkService;
    private final AppConfig config;
    private final Scanner scanner;
    private User currentUser;

    public ConsoleInterface(LinkService linkService, AppConfig config) {
        this.linkService = linkService;
        this.config = config;
        this.scanner = new Scanner(System.in);
    }

    /** Запускает интерактивный консольный интерфейс. */
    public void start() {
        printWelcome();

        authenticateUser();

        mainLoop();
    }

    private void printWelcome() {
        System.out.println();
        System.out.println("╔═══════════════════════════════════════════════════════════╗");
        System.out.println("║          СЕРВИС СОКРАЩЕНИЯ ССЫЛОК v1.0                    ║");
        System.out.println("║   С ограничением переходов и времени жизни               ║");
        System.out.println("╚═══════════════════════════════════════════════════════════╝");
        System.out.println();
    }

    /** Авторизация пользователя по UUID. */
    private void authenticateUser() {
        System.out.println("Для работы с сервисом необходимо идентифицироваться.");
        System.out.println();
        System.out.println("  1. Создать нового пользователя (получить UUID)");
        System.out.println("  2. Войти по существующему UUID");
        System.out.println();

        while (currentUser == null) {
            System.out.print("Выберите действие (1 или 2): ");
            String choice = scanner.nextLine().trim();

            switch (choice) {
                case "1" -> createNewUser();
                case "2" -> loginWithUuid();
                default -> System.out.println("⚠ Введите 1 или 2");
            }
        }
    }

    private void createNewUser() {
        currentUser = new User();
        System.out.println();
        System.out.println("╔═══════════════════════════════════════════════════════════╗");
        System.out.println("║  Ваш временный UUID: " + currentUser.getUuid() + " ║");
        System.out.println("║                                                           ║");
        System.out.println("║  ⚠ ВАЖНО: UUID сохранится только при создании ссылки!     ║");
        System.out.println("║     Если не создадите ссылку — UUID будет потерян         ║");
        System.out.println("║                                                           ║");
        System.out.println("║ После создания ссылки сохраните UUID для входа            ║");
        System.out.println("╚═══════════════════════════════════════════════════════════╝");
    }

    private void loginWithUuid() {
        System.out.print("Введите UUID: ");
        String uuidInput = scanner.nextLine().trim();

        try {
            UUID uuid = UUID.fromString(uuidInput);

            List<ShortLink> links = linkService.getUserLinks(uuid);
            if (links.isEmpty()) {
                System.out.println("⚠ UUID не найден в системе. Войдите под новым пользователем.");
                return;
            }

            // UUID существует в базе — входим
            currentUser = new User(uuid, null);
            System.out.println("✓ С возвращением!");

        } catch (IllegalArgumentException e) {
            System.out.println("⚠ Несуществующий формат UUID. Попробуйте снова.");
        }
    }

    /** Основной цикл обработки команд. */
    private void mainLoop() {
        while (true) {
            printMenu();
            System.out.print("Введите команду: ");
            String input = scanner.nextLine().trim();

            if (input.isEmpty()) {
                continue;
            }

            try {
                if (!processCommand(input)) {
                    break;
                }
            } catch (Exception e) {
                System.out.println("⚠ Произошла ошибка: " + e.getMessage());
            }

            System.out.println();
        }

        System.out.println("До свидания! Ваш UUID: " + currentUser.getUuid());
    }

    private void printMenu() {
        System.out.println("─────────────────────────────────────────────────────────────");
        System.out.println("  Команды:");
        System.out.println("    1, create   — Создать короткую ссылку");
        System.out.println("    2, go       — Перейти по короткой ссылке");
        System.out.println("    3, list     — Показать мои ссылки");
        System.out.println("    4, edit     — Изменить лимит ссылки");
        System.out.println("    5, delete   — Удалить ссылку");
        System.out.println("    6, info     — Информация о ссылке");
        System.out.println("    7, config   — Показать настройки");
        System.out.println("    8, help     — Справка");
        System.out.println("    0, exit     — Выход");
        System.out.println("─────────────────────────────────────────────────────────────");
    }

    /**
     * Обрабатывает введённую команду.
     *
     * @return false если нужно завершить программу
     */
    private boolean processCommand(String input) {
        String command = input.toLowerCase();

        switch (command) {
            case "1", "create" -> handleCreate();
            case "2", "go" -> handleGo();
            case "3", "list" -> handleList();
            case "4", "edit" -> handleEdit();
            case "5", "delete" -> handleDelete();
            case "6", "info" -> handleInfo();
            case "7", "config" -> handleConfig();
            case "8", "help" -> handleHelp();
            case "0", "exit", "quit" -> {
                return false;
            }
            default -> {
                if (input.length() >= 4 && input.length() <= 10) {
                    handleDirectGo(input);
                } else {
                    System.out.println("⚠ Неизвестная команда. Введите 'help' для справки.");
                }
            }
        }

        return true;
    }

    /** Создание новой короткой ссылки. */
    private void handleCreate() {
        System.out.print("Введите URL для сокращения: ");
        String url = scanner.nextLine().trim();

        if (url.isEmpty()) {
            System.out.println("⚠ URL не может быть пустым");
            return;
        }

        System.out.print(
                "Задать лимит переходов? (Enter = по умолчанию "
                        + config.getDefaultClickLimit()
                        + "): ");
        String limitInput = scanner.nextLine().trim();
        Integer customLimit = parseIntOrNull(limitInput);

        System.out.print(
                "Задать время жизни в секундах? (Enter = по умолчанию "
                        + config.getDefaultTtlSeconds()
                        + "): ");
        String ttlInput = scanner.nextLine().trim();
        Long customTtl = parseLongOrNull(ttlInput);

        try {
            ShortLink link =
                    linkService.createShortLink(url, currentUser.getUuid(), customLimit, customTtl);

            System.out.println();
            System.out.println("╔═══════════════════════════════════════════════════════════╗");
            System.out.println("║  ✓ Короткая ссылка создана!                               ║");
            System.out.println("╠═══════════════════════════════════════════════════════════╣");
            System.out.println("║  Код:     " + link.getShortCode());
            System.out.println("║  URL:     " + link.getOriginalUrl());
            System.out.println("║  Лимит:   " + link.getClickLimit() + " переходов");
            System.out.println("║  Истекает: " + link.getExpiresAt());
            System.out.println("╚═══════════════════════════════════════════════════════════╝");

        } catch (InvalidUrlException e) {
            System.out.println("✗ " + e.getMessage());
            System.out.println("  Пример корректного URL: https://example.com");
        }
    }

    /** Переход по короткой ссылке. */
    private void handleGo() {
        System.out.print("Введите короткий код: ");
        String shortCode = scanner.nextLine().trim();
        handleDirectGo(shortCode);
    }

    private void handleDirectGo(String shortCode) {
        if (shortCode.isEmpty()) {
            System.out.println("⚠ Код не может быть пустым");
            return;
        }

        try {
            String originalUrl = linkService.resolveAndTrack(shortCode);

            System.out.println("✓ Перенаправление на: " + originalUrl);

            openInBrowser(originalUrl);

        } catch (LinkNotFoundException e) {
            System.out.println("✗ Ссылка не найдена: " + shortCode);

        } catch (LinkExpiredException e) {
            System.out.println("✗ Ссылка недоступна: " + e.getReason().getMessage());
            System.out.println("  Создайте новую ссылку командой 'create'");
        }
    }

    /** Открывает URL в браузере. */
    private void openInBrowser(String url) {
        try {
            if (Desktop.isDesktopSupported()) {
                Desktop desktop = Desktop.getDesktop();
                if (desktop.isSupported(Desktop.Action.BROWSE)) {
                    desktop.browse(new URI(url));
                    System.out.println("✓ Ссылка открыта в браузере");
                    return;
                }
            }

            String os = System.getProperty("os.name").toLowerCase();
            Runtime runtime = Runtime.getRuntime();

            if (os.contains("mac")) {
                runtime.exec(new String[] {"open", url});
            } else if (os.contains("win")) {
                runtime.exec(new String[] {"rundll32", "url.dll,FileProtocolHandler", url});
            } else if (os.contains("nux") || os.contains("nix")) {
                runtime.exec(new String[] {"xdg-open", url});
            } else {
                System.out.println("⚠ Не удалось открыть браузер автоматически");
                System.out.println("  Скопируйте ссылку: " + url);
            }

        } catch (IOException | URISyntaxException e) {
            System.out.println("⚠ Ошибка открытия браузера: " + e.getMessage());
            System.out.println("  Скопируйте ссылку: " + url);
        }
    }

    /** Показывает все ссылки пользователя. */
    private void handleList() {
        List<ShortLink> links = linkService.getUserLinks(currentUser.getUuid());

        if (links.isEmpty()) {
            System.out.println("У вас пока нет созданных ссылок.");
            System.out.println("Создайте первую командой 'create'");
            return;
        }

        System.out.println();
        System.out.println("Ваши ссылки (" + links.size() + "):");
        System.out.println("─────────────────────────────────────────────────────────────");

        for (ShortLink link : links) {
            String status = link.isActive() ? "✓" : "✗";
            System.out.printf("  %s [%s] %s%n", status, link.getShortCode(), link.getOriginalUrl());
            System.out.printf(
                    "     Переходов: %d/%d | Истекает: %s%n",
                    link.getCurrentClicks(), link.getClickLimit(), link.getExpiresAt());
        }

        System.out.println("─────────────────────────────────────────────────────────────");
    }

    /** Редактирование лимита переходов. */
    private void handleEdit() {
        System.out.print("Введите короткий код ссылки: ");
        String shortCode = scanner.nextLine().trim();

        System.out.print("Введите новый лимит переходов: ");
        String limitInput = scanner.nextLine().trim();

        Integer newLimit = parseIntOrNull(limitInput);
        if (newLimit == null || newLimit <= 0) {
            System.out.println("⚠ Лимит должен быть положительным числом");
            return;
        }

        try {
            linkService.updateLinkLimit(shortCode, currentUser.getUuid(), newLimit);
            System.out.println("✓ Лимит обновлён до " + newLimit);

        } catch (LinkNotFoundException e) {
            System.out.println("✗ Ссылка не найдена");
        } catch (AccessDeniedException e) {
            System.out.println("✗ Вы не можете редактировать чужую ссылку");
        }
    }

    /** Удаление ссылки. */
    private void handleDelete() {
        System.out.print("Введите короткий код для удаления: ");
        String shortCode = scanner.nextLine().trim();

        try {
            linkService.deleteLink(shortCode, currentUser.getUuid());
            System.out.println("✓ Ссылка удалена");

        } catch (LinkNotFoundException e) {
            System.out.println("✗ Ссылка не найдена");
        } catch (AccessDeniedException e) {
            System.out.println("✗ Вы не можете удалить чужую ссылку");
        }
    }

    /** Информация о ссылке. */
    private void handleInfo() {
        System.out.print("Введите короткий код: ");
        String shortCode = scanner.nextLine().trim();

        try {
            ShortLink link = linkService.getLinkInfo(shortCode);

            System.out.println();
            System.out.println("Информация о ссылке:");
            System.out.println("  Код:           " + link.getShortCode());
            System.out.println("  Оригинал:      " + link.getOriginalUrl());
            System.out.println("  Статус:        " + (link.isActive() ? "Активна" : "Неактивна"));
            System.out.println(
                    "  Переходов:     " + link.getCurrentClicks() + " из " + link.getClickLimit());
            System.out.println("  Осталось:      " + link.getRemainingClicks());
            System.out.println("  Создана:       " + link.getCreatedAt());
            System.out.println("  Истекает:      " + link.getExpiresAt());
            System.out.println(
                    "  Владелец:      "
                            + (link.isOwnedBy(currentUser.getUuid())
                                    ? "Вы"
                                    : "Другой пользователь"));

        } catch (LinkNotFoundException e) {
            System.out.println("✗ Ссылка не найдена");
        }
    }

    /** Показ текущей конфигурации. */
    private void handleConfig() {
        System.out.println();
        System.out.println(config.toString());
    }

    /** Справка. */
    private void handleHelp() {
        System.out.println();
        System.out.println("═══════════════════════════════════════════════════════════════");
        System.out.println("                      СПРАВКА");
        System.out.println("═══════════════════════════════════════════════════════════════");
        System.out.println();
        System.out.println("Сервис позволяет создавать короткие ссылки с ограничениями:");
        System.out.println("  • Лимит переходов — после исчерпания ссылка блокируется");
        System.out.println("  • Время жизни — после истечения ссылка удаляется");
        System.out.println();
        System.out.println("КОМАНДЫ:");
        System.out.println("  create  — Создать новую короткую ссылку");
        System.out.println("  go      — Перейти по ссылке (откроется в браузере)");
        System.out.println("  list    — Показать все ваши ссылки");
        System.out.println("  edit    — Изменить лимит переходов (только свои ссылки)");
        System.out.println("  delete  — Удалить ссылку (только свои ссылки)");
        System.out.println("  info    — Показать информацию о ссылке");
        System.out.println("  config  — Показать текущие настройки системы");
        System.out.println("  exit    — Выйти из программы");
        System.out.println();
        System.out.println("БЫСТРЫЙ ПЕРЕХОД:");
        System.out.println("  Можно ввести короткий код напрямую для перехода по ссылке.");
        System.out.println();
        System.out.println("ИДЕНТИФИКАЦИЯ:");
        System.out.println("  Ваш UUID: " + currentUser.getUuid());
        System.out.println("  Сохраните его для повторного входа, если храните ссылки!");
        System.out.println();
        System.out.println("═══════════════════════════════════════════════════════════════");
    }

    // Утилиты для парсинга
    private Integer parseIntOrNull(String s) {
        if (s == null || s.isEmpty()) return null;
        try {
            return Integer.parseInt(s);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private Long parseLongOrNull(String s) {
        if (s == null || s.isEmpty()) return null;
        try {
            return Long.parseLong(s);
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
