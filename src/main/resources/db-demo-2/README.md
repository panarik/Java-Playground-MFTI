# Миграции БД через Liquibase и MR — материалы к семинару

Как изменение базы доезжает до продакшена
через Merge Request и почему его можно откатить.

## Скриншоты (сняты с живого прогона на нашем PostgreSQL)

1. `01-changelog-file.png` — файл миграций `changelog.sql` (лежит рядом, настоящий).
   Три changeset'а, у каждого свой `--rollback`.
2. `02-liquibase-update.png` — `liquibase update`: применились 3 changeset'а.
3. `03-databasechangelog.png` — служебная таблица `DATABASECHANGELOG`:
   Liquibase сам ведёт в базе журнал «что уже накачено» (id, автор, файл,
   время, md5-контрольная сумма). По ней он не накатывает changeset дважды
   и ловит правки старых миграций.
4. `04-rollback.png` — `liquibase rollback-count 1`: выполнился `--rollback`
   из changeset 3, колонка `score` исчезла, строка из журнала удалена.
5. `05-rollback-by-tag-diagram.png` — официальная диаграмма: откат по тегу
   (`rollback --tag=version1` снимает всё, что накачено после тега).

## Как это выглядит через MR

```
разработчик: ветка + changelog.sql  ->  Pull Request (ревью SQL)
   ->  merge в main  ->  CI (GitHub Actions): liquibase update
   ->  база обновлена, запись в DATABASECHANGELOG
```

- Миграция — обычный файл в git, ревьюится как код.
- После мержа CI запускает `liquibase update` — в базу едут только
  НОВЫЕ changeset'ы (старые видны в DATABASECHANGELOG и пропускаются).
- Пример репозитория с таким потоком: https://github.com/panarik/db-migrations-demo
  (ветка `feat/add-students` с миграцией, main защищён от прямых пушей).

## Откуда берётся откат

- В каждом changeset пишем `--rollback` (или Liquibase сам генерирует
  обратную операцию для XML/YAML-форматов: createTable -> dropTable).
- Откат не трогает git — наоборот, после отката миграцию надо убрать
  из changelog, иначе следующий `update` вернёт её обратно.
- Best practice в продакшене — «roll forward»: не откатывать, а делать
  новую миграцию, исправляющую проблему. Откат — для dev/test.

## Повторить прогон локально

```bash
docker start demo-postgres
docker run --rm --network bytebase-demo_default \
  -v $(pwd):/liquibase/changelog liquibase/liquibase:4.31 \
  --changelog-file=changelog/changelog.sql \
  --url=jdbc:postgresql://demo-postgres:5432/students_db \
  --username=admin --password=password \
  update            # или: rollback-count 1 / history
```

Документация: https://docs.liquibase.com (rollback, DATABASECHANGELOG).
