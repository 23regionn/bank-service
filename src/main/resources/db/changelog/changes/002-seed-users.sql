--liquibase formatted sql

--changeset bank:2-seed-users
-- Password for all users: password123
INSERT INTO users (id, name, date_of_birth, password)
VALUES (1, 'Ivan Petrov', '1993-05-01', '$2a$10$/KnI5B8A0/RQLFxvjdKTXOjxRRcsqKgfIzGpbPOxqBXJdo9Bc0G/.'),
       (2, 'Anna Smirnova', '1988-11-23', '$2a$10$/KnI5B8A0/RQLFxvjdKTXOjxRRcsqKgfIzGpbPOxqBXJdo9Bc0G/.'),
       (3, 'Petr Ivanov', '2000-02-15', '$2a$10$/KnI5B8A0/RQLFxvjdKTXOjxRRcsqKgfIzGpbPOxqBXJdo9Bc0G/.');

INSERT INTO account (user_id, balance, initial_balance)
VALUES (1, 100.00, 100.00),
       (2, 250.50, 250.50),
       (3, 1000.00, 1000.00);

INSERT INTO email_data (user_id, email)
VALUES (1, 'ivan@example.com'),
       (1, 'ivan.work@example.com'),
       (2, 'anna@example.com'),
       (3, 'petr@example.com');

INSERT INTO phone_data (user_id, phone)
VALUES (1, '79207865432'),
       (2, '79161234567'),
       (2, '79031112233'),
       (3, '79995554433');

SELECT setval('users_id_seq', (SELECT MAX(id) FROM users));
