--liquibase formatted sql
--changeset seed:002-seed-data context:dev

INSERT INTO tasks (title, description, status, created_at, updated_at) VALUES
    ('Prepare report',      'Monthly financial report',   'NEW',         now(), now()),
    ('Fix login bug',       'Users cannot log in via SSO','IN_PROGRESS', now(), now()),
    ('Deploy to staging',   'Release v1.2.0',             'DONE',        now(), now()),
    ('Update dependencies', null,                         'NEW',         now(), now()),
    ('Write unit tests',    'Cover service layer',        'CANCELLED',   now(), now());
