INSERT INTO tasks (title, text, difficulty)
SELECT 'Задача №1: Найти всех пользователей',
       'Напишите SQL-запрос, который выбирает все имена пользователей из таблицы users.',
       'BEGINNER'
WHERE NOT EXISTS (SELECT 1 FROM tasks WHERE title = 'Задача №1: Найти всех пользователей');

INSERT INTO tasks (title, text, difficulty)
SELECT 'Задача №2: Сортировка',
       'Выберите названия продуктов, отсортированные по цене по возрастанию.',
       'BEGINNER'
WHERE NOT EXISTS (SELECT 1 FROM tasks WHERE title = 'Задача №2: Сортировка');

INSERT INTO tasks (title, text, difficulty)
SELECT 'Задача №3: Фильтрация по возрасту',
       'Напишите запрос, который выбирает имена пользователей, возраст которых больше 25 лет, из таблицы users (предполагается колонка age).',
       'BEGINNER'
WHERE NOT EXISTS (SELECT 1 FROM tasks WHERE title = 'Задача №3: Фильтрация по возрасту');

INSERT INTO tasks (title, text, difficulty)
SELECT 'Задача №4: Топ-3 продукта',
       'Выберите названия продуктов и их цены, отсортированные по цене по убыванию, и ограничьте вывод первыми 3 записями.',
       'INTERMEDIATE'
WHERE NOT EXISTS (SELECT 1 FROM tasks WHERE title = 'Задача №4: Топ-3 продукта');

INSERT INTO tasks (title, text, difficulty)
SELECT 'Задача №5: Объединение таблиц',
       'Напишите запрос, который выводит имена пользователей и названия продуктов, которые они заказали. Таблицы: users (id, name), orders (user_id, product_name).',
       'INTERMEDIATE'
WHERE NOT EXISTS (SELECT 1 FROM tasks WHERE title = 'Задача №5: Объединение таблиц');