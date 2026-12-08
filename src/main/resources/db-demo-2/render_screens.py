#!/usr/bin/env python3
"""Рендерит текстовые выводы в PNG в стиле терминала macOS."""
from PIL import Image, ImageDraw, ImageFont

OUT = "/Users/aalevin/Project/Java-Playground-MFTI/src/main/resources/db-demo-2"
FONT = "/System/Library/Fonts/Menlo.ttc"

BG = "#1e1f24"
FG = "#d4d4d4"
GREEN = "#6a9955"
YELLOW = "#d7ba7d"
BLUE = "#569cd6"
GRAY = "#808080"

SCREENS = [
    ("01-changelog-file.png", "zsh — liquibase demo", [
        ("$ cat changelog.sql", GRAY),
        ("", None),
        ("--liquibase formatted sql", GRAY),
        ("", None),
        ("--changeset panarik:1", YELLOW),
        ("CREATE TABLE students (", None),
        ("    id SERIAL PRIMARY KEY,", None),
        ("    full_name TEXT NOT NULL", None),
        (");", None),
        ("--rollback DROP TABLE students;", GREEN),
        ("", None),
        ("--changeset panarik:2", YELLOW),
        ("INSERT INTO students (full_name) VALUES ('Иван Иванов');", None),
        ("--rollback DELETE FROM students WHERE full_name = 'Иван Иванов';", GREEN),
        ("", None),
        ("--changeset panarik:3", YELLOW),
        ("ALTER TABLE students ADD COLUMN score INT DEFAULT 0;", None),
        ("--rollback ALTER TABLE students DROP COLUMN score;", GREEN),
    ]),
    ("02-liquibase-update.png", "zsh — liquibase update", [
        ("$ liquibase --changelog-file=changelog.sql update", GRAY),
        ("", None),
        ("Running Changeset: changelog/changelog.sql::1::panarik", None),
        ("Running Changeset: changelog/changelog.sql::2::panarik", None),
        ("Running Changeset: changelog/changelog.sql::3::panarik", None),
        ("", None),
        ("UPDATE SUMMARY", None),
        ("Run:                          3", None),
        ("Previously run:               0", None),
        ("Filtered out:                 0", None),
        ("-------------------------------", None),
        ("Total change sets:            3", None),
        ("", None),
        ("Liquibase: Update has been successful.", BLUE),
    ]),
    ("03-databasechangelog.png", "psql — как база хранит версии", [
        ("$ psql students_db -c \"select id, author, filename, exectype, md5sum", GRAY),
        ("    from databasechangelog order by orderexecuted;\"", GRAY),
        ("", None),
        (" id | author  |        filename         | exectype |            md5sum", YELLOW),
        ("----+---------+-------------------------+----------+--------------------", None),
        ("  1 | panarik | changelog/changelog.sql | EXECUTED | 9:00d1064a6d9e1bb...", None),
        ("  2 | panarik | changelog/changelog.sql | EXECUTED | 9:b0c665800d4c40a...", None),
        ("  3 | panarik | changelog/changelog.sql | EXECUTED | 9:1c4a8a197123838...", None),
        ("(3 rows)", GRAY),
        ("", None),
        ("# Liquibase сам создал служебную таблицу DATABASECHANGELOG.", GREEN),
        ("# По ней он знает, какие changeset уже применены (не накатит", GREEN),
        ("# повторно), а md5sum ловит правки старых changeset'ов.", GREEN),
    ]),
    ("04-rollback.png", "zsh — откат на прошлую версию", [
        ("$ liquibase rollback-count 1", GRAY),
        ("", None),
        ("Rolling Back Changeset: changelog/changelog.sql::3::panarik", None),
        ("Liquibase command 'rollback-count' was executed successfully.", BLUE),
        ("", None),
        ("$ psql students_db -c \"\\d students\"", GRAY),
        ("  Column   |  Type   | Nullable |               Default", YELLOW),
        ("-----------+---------+----------+--------------------------------------", None),
        (" id        | integer | not null | nextval('students_id_seq'::regclass)", None),
        (" full_name | text    | not null |", None),
        ("", None),
        ("# Колонка score исчезла: выполнился --rollback из changeset 3,", GREEN),
        ("# а строка про changeset 3 удалилась из DATABASECHANGELOG.", GREEN),
    ]),
]


def render(filename, title, lines):
    pad, line_h = 28, 26
    font = ImageFont.truetype(FONT, 17, index=0)
    bold = ImageFont.truetype(FONT, 17, index=1)
    width = max(font.getlength(t) for t, _ in lines) + 2 * pad + 20
    height = line_h * len(lines) + 2 * pad + 46
    img = Image.new("RGB", (int(width), int(height)), BG)
    d = ImageDraw.Draw(img)
    # заголовок окна с тремя кнопками
    for i, c in enumerate(("#ff5f57", "#febc2e", "#28c840")):
        d.ellipse((pad + i * 24, 16, pad + i * 24 + 14, 30), fill=c)
    tw = bold.getlength(title)
    d.text(((img.width - tw) / 2, 15), title, font=bold, fill=GRAY)
    y = 46 + pad
    for text, color in lines:
        d.text((pad, y), text, font=font, fill=color or FG)
        y += line_h
    img.save(f"{OUT}/{filename}")
    print("ok", filename, img.size)


for args in SCREENS:
    render(*args)
