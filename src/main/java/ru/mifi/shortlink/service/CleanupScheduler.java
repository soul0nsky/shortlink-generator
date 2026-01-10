package ru.mifi.shortlink.service;

import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import ru.mifi.shortlink.repository.LinkRepository;

/**
 * Планировщик автоматической очистки просроченных ссылок.
 *
 * <p>Использует ScheduledExecutorService для периодического запуска очистки. Выполняется в
 * отдельном daemon-потоке, не блокирует завершение приложения.
 */
public class CleanupScheduler {

    private final ScheduledExecutorService scheduler;
    private final LinkRepository repository;
    private final long intervalSeconds;
    private boolean running = false;

    public CleanupScheduler(LinkRepository repository, long intervalSeconds) {
        this.repository = repository;
        this.intervalSeconds = intervalSeconds;

        // Создаём пул с daemon-потоком (не препятствует завершению JVM)
        this.scheduler =
                Executors.newSingleThreadScheduledExecutor(
                        runnable -> {
                            Thread thread = new Thread(runnable, "link-cleanup-scheduler");
                            thread.setDaemon(true);
                            return thread;
                        });
    }

    /**
     * Запускает планировщик очистки.
     *
     * <p>Очистка запускается: - Сразу при старте (initialDelay = 0) - Затем периодически с заданным
     * интервалом
     */
    public void start() {
        if (running) {
            return;
        }

        scheduler.scheduleAtFixedRate(
                this::performCleanup,
                0, // Запускаем сразу
                intervalSeconds, // Интервал между запусками
                TimeUnit.SECONDS);

        running = true;
        System.out.println("✓ Планировщик очистки запущен (интервал: " + intervalSeconds + " сек)");
    }

    /** Останавливает планировщик. Ожидает завершения текущей задачи до 5 секунд. */
    public void stop() {
        if (!running) {
            return;
        }

        scheduler.shutdown();
        try {
            if (!scheduler.awaitTermination(5, TimeUnit.SECONDS)) {
                scheduler.shutdownNow();
            }
        } catch (InterruptedException e) {
            scheduler.shutdownNow();
            Thread.currentThread().interrupt();
        }

        running = false;
        System.out.println("✓ Планировщик очистки остановлен");
    }

    /** Выполняет очистку просроченных ссылок. Вызывается периодически планировщиком. */
    private void performCleanup() {
        try {
            int removed = repository.removeExpired();
            if (removed > 0) {
                System.out.println("🗑 Автоочистка: удалено " + removed + " просроченных ссылок");
            }
        } catch (Exception e) {
            // Логируем ошибку, но не останавливаем планировщик
            System.err.println("⚠ Ошибка при очистке: " + e.getMessage());
        }
    }

    /**
     * Принудительно запускает очистку (для тестирования или ручного вызова).
     *
     * @return количество удалённых ссылок
     */
    public int forceCleanup() {
        return repository.removeExpired();
    }

    public boolean isRunning() {
        return running;
    }
}
