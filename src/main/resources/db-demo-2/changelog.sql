--liquibase formatted sql

--changeset panarik:1
--comment: создаем таблицу students
CREATE TABLE students (
    id SERIAL PRIMARY KEY,
    full_name TEXT NOT NULL
);
--rollback DROP TABLE students;

--changeset panarik:2
--comment: добавляем первого студента
INSERT INTO students (full_name) VALUES ('Иван Иванов');
--rollback DELETE FROM students WHERE full_name = 'Иван Иванов';

--changeset panarik:3
--comment: добавляем колонку score
ALTER TABLE students ADD COLUMN score INT DEFAULT 0;
--rollback ALTER TABLE students DROP COLUMN score;
