package ru.mifi.shortlink.repository;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.TypeAdapter;
import com.google.gson.reflect.TypeToken;
import com.google.gson.stream.JsonReader;
import com.google.gson.stream.JsonWriter;
import ru.mifi.shortlink.domain.ShortLink;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.lang.reflect.Type;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

/**
 * In-memory реализация репозитория с сохранением в JSON файл.
 *
 * Данные сохраняются в JSON при каждом изменении и загружаются при старте.
 */
public class InMemoryLinkRepository implements LinkRepository {

    // ConcurrentHashMap для потокобезопасности
    private final Map<String, ShortLink> linksByCode = new ConcurrentHashMap<>();
    private final Path dataFilePath;
    private final Gson gson;

    public InMemoryLinkRepository(String dataFilePath) {
        this.dataFilePath = Path.of(dataFilePath);
        this.gson = createGson();
        loadFromFile();
    }

    /**
     * Создаём Gson с адаптером для Instant (Java 8+ Date/Time API).
     * Стандартный Gson не умеет сериализовать Instant из коробки.
     */
    private Gson createGson() {
        return new GsonBuilder()
                .setPrettyPrinting()
                .registerTypeAdapter(Instant.class, new InstantTypeAdapter())
                .create();
    }

    @Override
    public void save(ShortLink link) {
        linksByCode.put(link.getShortCode(), link);
        saveToFile();
    }

    @Override
    public Optional<ShortLink> findByShortCode(String shortCode) {
        return Optional.ofNullable(linksByCode.get(shortCode));
    }

    @Override
    public List<ShortLink> findByOwner(UUID ownerUuid) {
        return linksByCode.values().stream()
                .filter(link -> link.getOwnerUuid().equals(ownerUuid))
                .collect(Collectors.toList());
    }

    @Override
    public boolean delete(String shortCode) {
        ShortLink removed = linksByCode.remove(shortCode);
        if (removed != null) {
            saveToFile();
            return true;
        }
        return false;
    }

    @Override
    public int removeExpired() {
        List<String> expiredCodes = linksByCode.entrySet().stream()
                .filter(entry -> entry.getValue().isExpired())
                .map(Map.Entry::getKey)
                .collect(Collectors.toList());

        expiredCodes.forEach(linksByCode::remove);

        if (!expiredCodes.isEmpty()) {
            saveToFile();
        }

        return expiredCodes.size();
    }

    @Override
    public boolean existsByShortCode(String shortCode) {
        return linksByCode.containsKey(shortCode);
    }

    @Override
    public List<ShortLink> findAll() {
        return new ArrayList<>(linksByCode.values());
    }

    @Override
    public int count() {
        return linksByCode.size();
    }

    /**
     * Сохраняет все ссылки в JSON файл.
     * Вызывается при каждом изменении данных.
     */
    private void saveToFile() {
        try {
            // Преобразуем в DTO для корректной сериализации
            List<LinkDto> dtos = linksByCode.values().stream()
                    .map(this::toDto)
                    .collect(Collectors.toList());

            try (Writer writer = Files.newBufferedWriter(dataFilePath)) {
                gson.toJson(dtos, writer);
            }
        } catch (IOException e) {
            System.err.println("⚠ Ошибка сохранения данных: " + e.getMessage());
        }
    }

    /**
     * Загружает ссылки из JSON файла при старте.
     */
    private void loadFromFile() {
        if (!Files.exists(dataFilePath)) {
            System.out.println("✓ Файл данных не найден, начинаем с чистого хранилища");
            return;
        }

        try (Reader reader = Files.newBufferedReader(dataFilePath)) {
            Type listType = new TypeToken<List<LinkDto>>(){}.getType();
            List<LinkDto> dtos = gson.fromJson(reader, listType);

            if (dtos != null) {
                for (LinkDto dto : dtos) {
                    ShortLink link = fromDto(dto);
                    // Не загружаем уже истёкшие ссылки
                    if (!link.isExpired()) {
                        linksByCode.put(link.getShortCode(), link);
                    }
                }
                System.out.println("✓ Загружено ссылок из файла: " + linksByCode.size());
            }
        } catch (IOException e) {
            System.err.println("⚠ Ошибка загрузки данных: " + e.getMessage());
        } catch (Exception e) {
            System.err.println("⚠ Файл данных повреждён, начинаем с чистого хранилища");
        }
    }

    // DTO для сериализации (отделяем внутреннюю структуру от формата хранения)
    private LinkDto toDto(ShortLink link) {
        LinkDto dto = new LinkDto();
        dto.shortCode = link.getShortCode();
        dto.originalUrl = link.getOriginalUrl();
        dto.ownerUuid = link.getOwnerUuid().toString();
        dto.clickLimit = link.getClickLimit();
        dto.currentClicks = link.getCurrentClicks();
        dto.createdAt = link.getCreatedAt().toString();
        dto.expiresAt = link.getExpiresAt().toString();
        return dto;
    }

    private ShortLink fromDto(LinkDto dto) {
        return new ShortLink(
                dto.shortCode,
                dto.originalUrl,
                UUID.fromString(dto.ownerUuid),
                dto.clickLimit,
                dto.currentClicks,
                Instant.parse(dto.createdAt),
                Instant.parse(dto.expiresAt)
        );
    }

    /**
     * DTO для JSON сериализации.
     * Используем простые типы чтобы Gson мог сериализовать без проблем.
     */
    private static class LinkDto {
        String shortCode;
        String originalUrl;
        String ownerUuid;
        int clickLimit;
        int currentClicks;
        String createdAt;
        String expiresAt;
    }

    /**
     * TypeAdapter для сериализации/десериализации Instant.
     */
    private static class InstantTypeAdapter extends TypeAdapter<Instant> {
        @Override
        public void write(JsonWriter out, Instant value) throws IOException {
            out.value(value != null ? value.toString() : null);
        }

        @Override
        public Instant read(JsonReader in) throws IOException {
            String value = in.nextString();
            return value != null ? Instant.parse(value) : null;
        }
    }
}