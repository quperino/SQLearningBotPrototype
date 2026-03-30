# SQLearningBotPrototype
Прототип Telegram‑бота для изучения SQL с проверкой решений через Ollama.

## Требования
- Java 21+
- Maven
- Docker и Docker Compose

## Быстрый старт
### 1. Клонируйте репозиторий
```bash
git clone https://github.com/your-username/SQLearningBotPrototype.git
cd SQLearningBotPrototype
```

### 2. Настройте переменные окружения для Docker
Скопируйте файл `.env.example` в .env и отредактируйте его, указав свои значения.
```bash
cp .env.example .env
```
Пример содержимого .env.example:
```env
POSTGRES_USER=*your_postgres_user*
POSTGRES_PASSWORD=*your_postgres_password*
POSTGRES_DB=*your_postgres_db*
RABBITMQ_DEFAULT_USER=*your_rabbitmq_user*
RABBITMQ_DEFAULT_PASS=*your_rabbitmq_password*
```
Замените звёздочки на реальные данные.

### 3. Настройте конфигурацию приложения
Скопируйте файл-пример секретов в рабочую конфигурацию:
```bash
cp app/src/main/resources/application-secret.properties.example app/src/main/resources/application-secret.properties
```
Отредактируйте `application_secret.properties`:
```properties
server.port=8080
bot.token=*your_bot_token*
bot.username=*your_bot_username*
spring.rabbitmq.host=localhost
spring.rabbitmq.port=5672
spring.rabbitmq.username=*your_rabbitmq_user*
spring.rabbitmq.password=*your_rabbitmq_password*
spring.datasource.url=JDBC:postgresql://localhost:5432/*your_db_name*
spring.datasource.username=*your_postgres_user*
spring.datasource.password=*your_postgres_password*
```
`bot.token` – токен Telegram‑бота (получите у BotFather).\
`bot.username` – username бота (без символа @).\
Остальные параметры должны совпадать с теми, что вы указали в .env.

### 4. Алгоритм запуска проекта
Скрипты подготовят и запустят контейнеры PostgreSQL, RabbitMQ, Ollama, а также загрузят модель qwen3:4b.
1. Очистка контейнеров и томов, которые указаны в `docker-compose.yml` (опционально):
    - **Linux/macOS:** `./scripts/reset_docker.sh`
    - **Windows:** `scripts\reset_docker.bat`
2. Запустите инфраструктуру:
    - **Linux/macOS:** `./scripts/setup_docker.sh`
    - **Windows:** `scripts\setup_docker.bat`
3. Запуск приложения:
    - **Linux/macOS:** `./scripts/run_app.sh`
    - **Windows:** `scripts\run_app.bat`\
      Приложение соберётся с помощью Maven и запустится.

## Структура проекта
- `SQLearningBot/`
  - `app/` - основной Spring Boot модуль
  - `dispatcher/` - обработка обновлений Telegram
  - `node/` - бизнес-логика, работа с БД и AI
  - `common-jpa/` - сущности и репозитории
  - `common-rabbitmq/` - общие константы для очередей
  - `scripts/` - вспомогательные скрипты запуска
  - `docker-compose.yml` - описание инфраструктурных сервисов
  - `.env.example` - пример переменных окружения
  - `README.md` - основная информация о проекте

## Примечания
- После запуска Docker‑контейнеров убедитесь, что все сервисы доступны:
  - **PostgreSQL:** `localhost:5432`
  - **RabbitMQ:** `localhost:5672` (менеджмент: `localhost:15672`)
  - **Ollama:** `localhost:11434`
- Если модель qwen3:4b не загрузилась автоматически, выполните:
    ```bash
    docker exec sqlearning_ollama ollama pull qwen3:4b
    ```
- Для работы бота используется long polling.