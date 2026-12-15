# Локальный стенд Bytebase + PostgreSQL для семинара

Демонстрация GitOps-потока изменений базы: разработчик открывает Pull Request
с SQL-миграцией, после мержа Bytebase автоматически применяет её в PostgreSQL.

## Текущее состояние стенда (уже поднято)

- Bytebase: http://localhost:8080 (контейнер `bytebase`)
- PostgreSQL: localhost:5432, база `students_db`, логин `admin`, пароль `password` (контейнер `demo-postgres`)
- Внешний адрес для вебхуков GitHub: **https://99b6669c43436b.app.lhr.life**
  (туннель localhost.run, живёт, пока запущен процесс ssh)

Важно: адрес туннеля временный. localhost.run периодически меняет домен
прямо на живом соединении (уже случилось один раз), а при перезапуске туннеля
адрес меняется всегда. Поэтому всё демо лучше провести за один заход, не закрывая
ноутбук. Если адрес сменился, новый виден в логе туннеля или в выводе ssh,
и его нужно обновить в трёх местах: EXTERNAL_URL в compose, GitHub OAuth App,
Git Provider в Bytebase. Команда перезапуска туннеля:

```bash
ssh -R 80:localhost:8080 localhost.run
# новый адрес появится в выводе, затем:
cd bytebase-demo
EXTERNAL_URL=https://НОВЫЙ-АДРЕС docker compose up -d bytebase
```

## Ручные шаги в браузере (разово, ~5 минут)

### 1. Bytebase: первый вход

Открыть http://localhost:8080 и создать учётку администратора.

### 2. GitHub: OAuth App

https://github.com/settings/developers -> OAuth Apps -> New OAuth App:

- Application name: `Bytebase seminar demo`
- Homepage URL: `https://99b6669c43436b.app.lhr.life`
- Authorization callback URL: `https://99b6669c43436b.app.lhr.life`

Скопировать Client ID и сгенерировать Client Secret.

### 3. Bytebase: подключить GitHub и базу

1. Workspace -> Integration -> Git Provider -> GitHub.com, вставить Client ID / Secret.
2. Добавить инстанс PostgreSQL: хост `demo-postgres`, порт `5432`, логин `admin`, пароль `password`.
3. Создать проект `University Demo`, перенести в него базу `students_db`.
4. В проекте: Version Control -> Version Control Workflow -> подключить репозиторий `db-migrations-demo`, шаблон пути оставить стандартный:
   `{{ENV_NAME}}/{{DB_NAME}}/{{VERSION}}__{{TYPE}}__{{DESCRIPTION}}.sql`

### 4. GitHub: защита main

В репозитории db-migrations-demo: Settings -> Branches -> Add rule -> `main` ->
Require a pull request before merging. Пушить напрямую в main станет нельзя.

## Сценарий живого демо

1. Показать, что в Bytebase у роли Developer нет прав менять схему напрямую.
2. Ветка `feat/add-students` с миграцией `prod/students_db/2026120801__migrate__create_students.sql` уже готова в репозитории.
3. Открыть PR: https://github.com/panarik/db-migrations-demo/compare/main...feat/add-students
4. Показать, что без ревью не смержить (branch protection).
5. Approve + Merge от лица преподавателя.
6. В Bytebase автоматически появляется Issue, миграция применяется, в `students` появляется Иван Иванов.
7. Проверка результата руками: `docker exec demo-postgres psql -U admin -d students_db -c "select * from students;"`

## Остановка после семинара

```bash
docker compose down          # остановить контейнеры
docker compose down -v       # + удалить данные PostgreSQL
rm -rf ~/.bytebase/data      # + удалить данные Bytebase
pkill -f "ssh -R 80:localhost:8080"   # закрыть туннель
```
