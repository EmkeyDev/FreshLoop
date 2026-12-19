# FreshLoop

FreshLoop — это сервис для небольших кафе и пекарен. Он помогает им меньше выбрасывать еду и больше на ней зарабатывать. Каждое утро владелец кафе решает, сколько печь круассанов, булочек и сэндвичей. Испёк слишком много: вечером остатки в мусор, а это потерянные деньги. Испёк слишком мало: всё раскупили, клиенты ушли, и это тоже потерянные деньги.

Три части сервиса:
1. **Прогноз** — сколько готовить завтра (модель по дню недели, погоде, температуре и праздникам).
2. **Сюрприз-пакеты** — остатки со скидкой для покупателей рядом.
3. **Аналитика** — что продаётся, сколько уходит в остатки, сколько сэкономлено.

## Структура репозитория

```
backend/    Spring Boot 4.2 (Java 25+): REST API, база, импорт Excel, модель прогноза
frontend/   React 19 + Vite: веб-панель кафе
docs/       Документация: API, импорт Excel, правила веток, образцы файлов
```

Пакеты бэкенда (`backend/src/main/java/com/freshloop`):

```
controller/            REST-контроллеры /api/... и единый формат ошибок
model/                 сущности базы: Product, DailySale, SurpriseBag, Booking, Weather
repository/            доступ к базе (Spring Data JPA)
service/
  excel/               импорт отчётов и шаблон Excel
  forecast/            модель прогноза и праздники
  analytics/           сводка для владельца
  bag/                 сюрприз-пакеты и брони
config/                общие настройки (часовой пояс, CORS)
demo/                  тестовые данные для разработки
```

Фронтенд — см. [frontend/README.md](frontend/README.md).

## Запуск

Нужны Java 25 или новее и Node.js. Maven ставить не нужно — его скачивает `mvnw`.

```bash
cd backend
./mvnw spring-boot:run        # Windows: mvnw.cmd spring-boot:run
```

API — http://localhost:8080. При пустой базе загружаются тестовые продажи за 180 дней (выключить: `freshloop.demo-data=false`). База — файл H2 в `backend/data/`, таблицы: http://localhost:8080/h2-console.

```bash
cd frontend
npm install
npm run dev
```

Панель — http://localhost:5173, запросы `/api` проксируются на бэкенд.

Тесты: `cd backend && ./mvnw test`, проверка фронтенда: `cd frontend && npm run lint`.

В IntelliJ IDEA бэкенд подключается как Maven-проект из `backend/pom.xml` (если не подхватился сам — правой кнопкой по файлу → Add as Maven Project).

## Документация

- [API](docs/api.md)
- [Импорт продаж из Excel](docs/import-excel.md) и образцы в [docs/samples](docs/samples)
- [Ветки и коммиты](docs/branches.md)

## Что дальше

- Вход для кафе и покупателей (Spring Security), несколько кафе в одной базе.
- PostgreSQL вместо H2: профиль `postgres` уже есть (`application-postgres.properties`).
- Погода из архива (например, Open-Meteo), чтобы не вводить её в Excel.
- Учитывать дни, когда всё раскупили: настоящий спрос в такие дни был выше продаж.
- Мобильное приложение для покупателей с картой.
