# 🔗 Short Link Generator

**Сервис сокращения ссылок** с ограничением количества переходов и времени жизни.

**Терминальное приложение которое генерирует уникальный код для переходов.**

Итоговый проект по дисциплине "Программирование на языке Java" (МИФИ).

## 📋 Описание

Сервис позволяет:
- Создавать короткие ссылки из длинных URL
- Устанавливать лимит на количество переходов
- Задавать время жизни ссылки (TTL)
- Управлять своими ссылками (просмотр, редактирование, удаление)

Каждый пользователь идентифицируется по UUID, который генерируется при первом использовании.

## 🏗 Архитектура

Проект построен по принципам Clean Architecture с чётким разделением слоёв:

```
ru.mifi.shortlink/
├── domain/           # Доменные модели (ShortLink, User)
├── repository/       # Слой данных (интерфейс + in-memory реализация с JSON)
├── service/          # Бизнес-логика (LinkService, CodeGenerator, CleanupScheduler)
├── config/           # Конфигурация из файла
├── exception/        # Пользовательские исключения
└── cli/              # Консольный интерфейс
```

**Основные паттерны:**
- Repository Pattern для абстракции хранилища
- Dependency Injection через конструкторы
- Strategy Pattern в валидации URL

## 🚀 Быстрый старт

### Требования
- Java 21+
- Maven 3.6+

### Сборка и запуск

```bash
# Клонировать репозиторий
git clone https://github.com/your-username/shortlink-generator.git
cd shortlink-generator

# Собрать проект
mvn clean package

# Запустить приложение
java -jar target/shortlink-generator-1.0.0-jar-with-dependencies.jar

# Или через Maven
mvn exec:java
```

### Запуск тестов

```bash
# Все тесты
mvn test
```

## 📖 Как пользоваться

### Первый запуск

При первом запуске выберите "Создать нового пользователя" — вам будет выдан временный UUID. 

Ваш UUID сохраняется в базу только после создания ссылки.
После чего **сохраните его** для повторного входа!

```
╔═══════════════════════════════════════════════════════════╗
║  Ваш временный UUID: 3338faca-6700-49bc-ba21-e78a9995ed76 ║
║                                                           ║
║  ⚠ ВАЖНО: UUID сохранится только при создании ссылки!     ║
║     Если не создадите ссылку — UUID будет потерян         ║
║                                                           ║
║ После создания ссылки сохраните UUID для входа            ║
╚═══════════════════════════════════════════════════════════╝
```

### Основные команды

| Команда | Описание |
|---------|----------|
| `create` или `1` | Создать короткую ссылку |
| `go` или `2` | Перейти по короткой ссылке (открывает браузер) |
| `list` или `3` | Показать все ваши ссылки |
| `edit` или `4` | Изменить лимит переходов ссылки |
| `delete` или `5` | Удалить ссылку |
| `info` или `6` | Информация о ссылке |
| `config` или `7` | Показать текущие настройки |
| `help` или `8` | Справка |
| `exit` или `0` | Выход |

### Пример сессии

```
Введите команду: create
Введите URL для сокращения: https://github.com/my-project
Задать лимит переходов? (Enter = по умолчанию 10): 5
Задать время жизни в секундах? (Enter = по умолчанию 86400): 

╔═══════════════════════════════════════════════════════════╗
║  ✓ Короткая ссылка создана!                               ║
╠═══════════════════════════════════════════════════════════╣
║  Код:     Ab3Kx9                                          ║
║  URL:     https://github.com/my-project                   ║
║  Лимит:   5 переходов                                     ║
║  Истекает: 2025-01-09T15:30:00Z                           ║
╚═══════════════════════════════════════════════════════════╝

Введите команду: Ab3Kx9
✓ Перенаправление на: https://github.com/my-project
✓ Ссылка открыта в браузере
```

## ⚙️ Конфигурация

Настройки можно изменить в файле `config.properties` (или `application.properties` в resources):

```properties
# Лимит переходов по умолчанию
default.click.limit=10

# Время жизни ссылки (в секундах)
# 86400 = 24 часа
default.ttl.seconds=86400

# Длина короткого кода
short.code.length=6

# Интервал автоочистки просроченных ссылок (в секундах)
cleanup.interval.seconds=60

# Файл для хранения данных
data.file.path=shortlinks_data.json
```

## 🧪 Тестирование

Проект содержит **18+ тестов** с покрытием основных сценариев:

### Unit-тесты
- `CodeGeneratorTest` — генерация уникальных кодов
- `UrlValidatorTest` — валидация URL
- `ShortLinkTest` — доменная модель
- `LinkServiceTest` — бизнес-логика

### Интеграционные тесты
- `ShortLinkIntegrationTest` — полные сценарии из ТЗ:
    - Создание → переходы → блокировка при исчерпании лимита
    - Уникальность кодов для разных пользователей
    - Истечение TTL и автоудаление
    - Изоляция данных пользователей
    - Персистентность между запусками

## 📁 Структура проекта

```
shortlink-generator/
├── pom.xml                                    # Maven конфигурация
├── README.md                                  # Документация
├── config.properties                          # Внешняя конфигурация
├── .github/
│   └── workflows/
│       └── ci.yml                             # GitHub Actions CI
└── src/
    ├── main/
    │   ├── java/ru/mifi/shortlink/
    │   │   ├── ShortLinkApplication.java      # Entry point
    │   │   ├── domain/
    │   │   │   ├── ShortLink.java             # Модель ссылки
    │   │   │   └── User.java                  # Модель пользователя
    │   │   ├── repository/
    │   │   │   ├── LinkRepository.java        # Интерфейс репозитория
    │   │   │   └── InMemoryLinkRepository.java# Реализация с JSON
    │   │   ├── service/
    │   │   │   ├── LinkService.java           # Интерфейс сервиса
    │   │   │   ├── LinkServiceImpl.java       # Реализация
    │   │   │   ├── CodeGenerator.java         # Генератор кодов
    │   │   │   ├── CleanupScheduler.java      # Автоочистка
    │   │   │   └── UrlValidator.java          # Валидация URL
    │   │   ├── config/
    │   │   │   └── AppConfig.java             # Загрузка конфигурации
    │   │   ├── cli/
    │   │   │   └── ConsoleInterface.java      # CLI
    │   │   └── exception/
    │   │       ├── LinkNotFoundException.java
    │   │       ├── LinkExpiredException.java
    │   │       ├── AccessDeniedException.java
    │   │       └── InvalidUrlException.java
    │   └── resources/
    │       └── application.properties          # Конфигурация по умолчанию
    └── test/
        └── java/ru/mifi/shortlink/
            ├── domain/
            │   └── ShortLinkTest.java
            ├── service/
            │   ├── CodeGeneratorTest.java
            │   ├── UrlValidatorTest.java
            │   └── LinkServiceTest.java
            └── integration/
                └── ShortLinkIntegrationTest.java
```

## ✅ Соответствие ТЗ

| Критерий | Баллы | Реализация |
|----------|-------|------------|
| Алгоритм сокращения + уникальность | 5 | `CodeGenerator` с проверкой коллизий |
| Редирект из консоли | 2 | `Desktop.getDesktop().browse()` |
| Лимит переходов | 5 | `AtomicInteger` счётчик в `ShortLink` |
| Время жизни + автоудаление | 6 | `CleanupScheduler` + `ScheduledExecutorService` |
| UUID-идентификация + права | 6 | `User` модель + проверки в `LinkServiceImpl` |
| Конфигурация из файла | 3 | `AppConfig` + `application.properties` |
| Мультипользовательский режим | 3 | Изоляция в `findByOwner()` |
| Уведомления лимит/TTL | 3 | `LinkExpiredException.Reason` |
| Редактирование параметров | 3 | `updateLinkLimit()` |
| Обработка ошибок | 2 | 4 типа исключений + валидация |
| UX CLI | 2 | Меню, help, дружелюбные сообщения |
| Тестирование | 3 | 18+ тестов (unit + integration) |
| Архитектура | 3 | Clean Architecture, SOLID, DI |
| Документация | 2 | README с примерами |
| Автоматизация | 2 | GitHub Actions CI |

**Итого: 50/50 баллов**

## 📝 Лицензия

MIT License. Проект создан в учебных целях.

## 👤 Автор

Студент МИФИ, Солонский Михаил, 2025