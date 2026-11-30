# Учебная платформа ORM и Hibernate

Серверная платформа для ведения курсов, расписания, домашних работ и квизов. Студенты записываются на курс, получают материалы, сдают работы и видят успеваемость. Преподаватели управляют своими курсами и проверяют решения.

Проект использует Java 21, Spring Boot 3.5, Spring Data JPA, Hibernate, PostgreSQL, Liquibase, Spring Security и Maven. Интеграционные тесты по умолчанию используют H2 с режимом PostgreSQL.

## Быстрый запуск

Понадобятся Docker с Compose, Bash, OpenSSL, curl и jq. Запустите обе команды из корня проекта.

```bash
./scripts/dev-up.sh
./scripts/smoke.sh
```

Первый скрипт создаёт локальный `.env` со случайными паролями и запускает PostgreSQL и приложение. Liquibase создаёт схему, Hibernate проверяет её соответствие модели. По умолчанию API доступен по адресу `http://127.0.0.1:8080`, состояние приложения проверяется через `GET /actuator/health`. Порт можно задать через `APP_PORT`.

| Учётная запись | Пароль из `.env` | Демо-данные |
| --- | --- | --- |
| `admin@example.test` | `ADMIN_PASSWORD` | Управление категориями, тегами и аккаунтами |
| `teacher@example.test` | `DEMO_PASSWORD` | Два курса, модули, уроки, занятие, домашняя работа и квиз |
| `student@example.test` | `DEMO_PASSWORD` | Завершённый курс, отзыв, оценка 9/10 и квиз 1/1 |
| `learner@example.test` | `DEMO_PASSWORD` | Активная запись, доступ к урокам и незаполненные работы |

Smoke-тест входит под тремя демо-аккаунтами, проверяет расписание, контент, оценки и квиз, записывает студента на второй курс и отписывает его. Данные сохраняются в Docker-томе при `docker compose down`.

### Запуск с существующей PostgreSQL

Понадобятся JDK 21 и пустая база PostgreSQL, например `orm_course`. Пользователю БД нужны права на создание таблиц и индексов в целевой схеме.

| Переменная | Назначение |
| --- | --- |
| `DB_URL` | JDBC URL, по умолчанию `jdbc:postgresql://localhost:5432/orm_course` |
| `DB_USER` | Пользователь БД, по умолчанию `orm_course` |
| `DB_PASSWORD` | Обязательный пароль БД |
| `ADMIN_EMAIL`, `ADMIN_PASSWORD` | Создание начального администратора при первом запуске с этими параметрами |
| `DEMO_ENABLED`, `DEMO_PASSWORD` | Демо-данные включаются значением `true` и паролем |
| `SESSION_SECURE` | Значение `true` включает Secure у сессионной cookie при доступе через HTTPS |

Укажите параметры в окружении и запустите `./mvnw spring-boot:run`. Профиль `dev` включается по умолчанию. Для запуска готового артефакта выполните `./mvnw verify`, затем `java -jar target/orm-course-1.0.0.jar`. Пароли аккаунтов должны содержать от 12 символов до 72 байт в UTF-8. Повторный запуск сохраняет существующие данные и пароль администратора.

### Email-уведомления

В профиле `dev` задайте `MAIL_ENABLED=true`, `MAIL_FROM`, `SMTP_HOST`, `SMTP_PORT` (по умолчанию 587), при необходимости `SMTP_USER` и `SMTP_PASSWORD`. `SMTP_AUTH` и `SMTP_STARTTLS` по умолчанию включены. Студенты получают письмо при добавлении задания, автор решения получает письмо после выставления оценки. Отправка асинхронна и начинается после коммита. Ошибка SMTP записывается в журнал. Доставка зависит от SMTP, повторных попыток в приложении нет.

## REST API

Вход использует серверную сессию. `GET /api/csrf` возвращает `headerName` и `token`. Для `POST`, `PUT` и `DELETE` передавайте заголовок с этим токеном вместе с cookie сессии. После входа запрашивайте новый CSRF-токен. Тела запросов передаются как JSON. Форма входа использует `application/x-www-form-urlencoded`.

### Вход и запись на курс через curl

В примере используется демо-аккаунт `learner@example.test`. Задайте `DEMO_PASSWORD` в окружении.

```bash
base=http://127.0.0.1:8080
cookies=$(mktemp)
csrf=$(curl -fsS -b "$cookies" -c "$cookies" "$base/api/csrf" |
  jq -r '.headerName + ": " + .token')
printf '%s' "$DEMO_PASSWORD" | curl -fsS -b "$cookies" -c "$cookies" -H "$csrf" \
  --data-urlencode 'email=learner@example.test' --data-urlencode 'password@-' "$base/api/session"

student=$(curl -fsS -b "$cookies" "$base/api/users/me" | jq -r '.id')
course=$(curl -fsS -b "$cookies" "$base/api/courses" |
  jq -r '.[] | select(.title == "Практикум по ORM") | .id')
csrf=$(curl -fsS -b "$cookies" -c "$cookies" "$base/api/csrf" |
  jq -r '.headerName + ": " + .token')
curl -fsS -b "$cookies" -H "$csrf" -X POST "$base/api/courses/$course/enroll?user=$student"
curl -fsS -b "$cookies" "$base/api/users/$student/courses"
curl -fsS -b "$cookies" -H "$csrf" -X DELETE "$base/api/courses/$course/enroll?user=$student"
rm "$cookies"
```

### Маршруты

Все пути в таблице начинаются с `/api`. Идентификаторы берутся из ответов API. Формат дат `YYYY-MM-DD`, формат времени ISO 8601 с часовым поясом, например `2030-01-01T10:00:00Z`.

| Методы и пути | Доступ и тело запроса |
| --- | --- |
| `GET /csrf`, `POST /session`, `POST /session/logout` | CSRF, вход `email, password` и выход |
| `POST /users` | Самостоятельная регистрация студента, `name, email, password` |
| `POST /admin/users` | Администратор, `{account: {name, email, password}, role}` |
| `GET /users`, `DELETE /users/{id}` | Администратор, аккаунт с учебными записями защищён внешними ключами |
| `GET /users/me`, `GET/PUT /users/{id}` | Владелец или администратор. Для изменения имени отправьте `{name}` |
| `GET/PUT/DELETE /users/{id}/profile` | Владелец или администратор, `bio, avatarUrl` |
| `GET/POST /categories`, `GET/PUT/DELETE /categories/{id}` | Чтение после входа, изменение администратором. Тело `{name}` |
| `GET/POST /tags`, `GET/PUT/DELETE /tags/{id}` | Чтение после входа, изменение администратором. Тело `{name}` |
| `GET /courses?categoryId={id}`, `GET /courses/{id}` | Каталог и программа курса после входа. Фильтр категории необязателен |
| `POST /courses`, `PUT/DELETE /courses/{id}` | Преподаватель управляет своим курсом. Администратор может менять преподавателя. Тело `title, description, categoryId, teacherId, duration, startDate, tagIds` |
| `POST /courses/{id}/modules`, `GET/PUT/DELETE /modules/{id}` | Чтение после входа. Изменение владельцем курса или администратором, `title, orderIndex, description` |
| `POST /modules/{id}/lessons`, `GET/PUT/DELETE /lessons/{id}` | Материалы доступны участникам. Изменение владельцем курса или администратором, `title, content, videoUrl` |
| `GET /courses/{id}/schedule`, `POST /lessons/{id}/sessions`, `GET/PUT/DELETE /sessions/{id}` | Расписание доступно участникам. Изменение владельцем курса или администратором, `startsAt, endsAt, location` |
| `POST/DELETE /courses/{id}/enroll?user={id}`, `GET /users/{id}/courses` | Запись студента, отписка, список его курсов |
| `GET /courses/{id}/students`, `PUT /courses/{id}/enrollments/{studentId}` | Владелец курса или администратор. Тело изменения статуса `{status: "COMPLETED"}` или `ACTIVE` |
| `GET/POST /courses/{id}/reviews`, `PUT/DELETE /courses/{id}/reviews/me` | Отзывы видны после входа. Автор создаёт один отзыв после завершения курса, `rating, comment` |
| `GET/POST /lessons/{id}/assignments`, `GET/PUT/DELETE /assignments/{id}` | Участники читают задания. Изменение владельцем курса или администратором, `title, description, dueDate, maxScore` |
| `POST /assignments/{id}/submit`, `GET /users/{id}/assignments`, `GET /users/{id}/submissions` | Студент, `{studentId, content}`. Решение можно отправить один раз до дедлайна |
| `GET /submissions/{id}`, `GET /assignments/{id}/submissions`, `PUT /submissions/{id}/grade` | Владелец курса или администратор. Отдельное решение также видит его автор. Для оценки отправьте `{score, feedback}` |
| `GET/POST /modules/{id}/quiz`, `GET/PUT/DELETE /quizzes/{id}` | Участники читают вопросы. Изменение владельцем курса или администратором, `title, timeLimit` в минутах |
| `POST /quizzes/{id}/questions`, `PUT/DELETE /questions/{id}` | Владелец курса или администратор. Тело `text, type, options`. Тип `SINGLE` или `MULTIPLE`, вариант содержит `text, correct` |
| `POST /quizzes/{id}/start`, `POST /quizzes/{id}/submit` | Записанный студент. Сервер фиксирует время. Для сдачи отправьте `{"answers":{"12":[51],"13":[54,55]}}`, где ключи — ID вопросов |
| `GET /quizzes/{id}/results`, `GET /users/{id}/quiz-results` | Завершённые результаты доступны владельцу курса и студенту в пределах его собственных результатов |
| `GET /courses/{id}/students/{studentId}/progress` | Студент, владелец курса или администратор. Количество работ, баллы и проценты по проверенным заданиям и завершённым квизам |

`201` означает создание ресурса, `200` — чтение или обновление, `204` — удаление, вход или выход. Ошибки возвращаются в формате `application/problem+json`. Код `400` используется для некорректных параметров и тела запроса, `401` для отсутствующей сессии, `403` для нарушения доступа или проверки CSRF, `404` для отсутствующего ресурса, `409` для дубликатов, просроченных попыток и нарушений ограничений. Ошибки полей передаются в `errors`.

## Архитектура и данные

- `domain` содержит 17 JPA-сущностей. Связи 1:1 представлены парой User–Profile и парой Module–Quiz. Связи 1:N формируют программу Course → Module → Lesson, задания и вопросы. Связи M:N выражены сущностями Enrollment, CourseTag, Submission, QuizSubmission и CourseReview.
- `repository` предоставляет 17 Spring Data репозиториев. Liquibase версионирует схему, составные уникальные ограничения и внешние ключи.
- `service` проверяет роли, владение курсом, запись студента и дедлайны. Установка оценки и изменение максимального балла сериализуются блокировкой задания. Начало попытки и изменение вопросов сериализуются блокировкой квиза.
- `web` и `dto` определяют JSON-контракт и единый формат ошибок. `config` содержит Spring Security, демозаполнение и SMTP.
- Каскадное удаление курса удаляет его контент, записи студентов и результаты. Категории, теги и аккаунты сохраняются. Отписка удаляет только Enrollment, у студента остаются ранее полученные оценки.
- За квиз начисляется один балл за вопрос при точном совпадении набора вариантов. Пропуск даёт ноль. После первой попытки редактирование квиза и вопросов закрывается. Повторный запуск открытой попытки возвращает исходный срок. После завершения или истечения времени повторная попытка закрыта.

[План реализации и ER-диаграмма](docs/design.md).

### Ленивая загрузка

Коллекции явно обозначены `LAZY`, `open-in-view` выключен. Сервисы собирают DTO внутри транзакций, используют EntityGraph для списков и вопросов с вариантами и пакетную загрузку коллекций для дерева курса. Интеграционный тест сначала получает необработанную сущность Course и проверяет `LazyInitializationException` после завершения транзакции, затем читает те же уроки из DTO.

## Проверки и CI/CD

```bash
./mvnw verify
```

Команда запускает юнит-тесты, интеграционные тесты REST и ORM, собирает исполняемый JAR и проверяет предупреждения компилятора. Maven Wrapper скачивает Maven 3.9.13 при первом запуске. С установленным Maven 3.9.x доступна команда `mvn verify`.

Для прогона тех же тестов на PostgreSQL подготовьте отдельную тестовую БД и укажите её параметры в окружении.

```bash
TEST_DB_URL=jdbc:postgresql://localhost:5432/orm_course_test \
TEST_DB_USER=orm_test TEST_DB_PASSWORD="$DB_TEST_PASSWORD" ./mvnw test
```

GitHub Actions запускает проверки на H2 и PostgreSQL проверяет пробелы и отступы в исходниках и запускает Docker Compose с HTTP-проверкой. После успешных проверок тега `v*` workflow публикует образ в GitHub Container Registry.

[Отчёт о проверке](docs/verification.md).
