-- Скрипт для очистки всех данных из таблиц БД is_persons

-- Удаляем все данные
DELETE FROM import_history;
DELETE FROM persons;
DELETE FROM coordinates;
DELETE FROM locations;

-- Сбрасываем последовательности (автоинкремент) до 1
ALTER SEQUENCE import_history_id_seq RESTART WITH 1;
ALTER SEQUENCE persons_id_seq RESTART WITH 1;
ALTER SEQUENCE coordinates_id_seq RESTART WITH 1;
ALTER SEQUENCE locations_id_seq RESTART WITH 1;

-- Показываем результат
SELECT 'Все данные удалены, ID сброшены до 1' as status;
