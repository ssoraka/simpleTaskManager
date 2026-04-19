-- Создание таблицы tasks со всеми дефолтными значениями
CREATE TABLE IF NOT EXISTS tasks (
    id BIGSERIAL PRIMARY KEY,
    title VARCHAR(100) NOT NULL,
    description TEXT,
    status VARCHAR(20) NOT NULL DEFAULT 'NEW',
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,

    -- Ограничения прямо в таблице
    CONSTRAINT chk_title_length CHECK (LENGTH(TRIM(title)) BETWEEN 3 AND 100),
    CONSTRAINT chk_status_values CHECK (status IN ('NEW', 'IN_PROGRESS', 'DONE', 'CANCELLED')),
    CONSTRAINT chk_dates CHECK (updated_at >= created_at)
);

-- Комментарии к таблице и колонкам
COMMENT ON TABLE tasks IS 'Таблица задач';
COMMENT ON COLUMN tasks.id IS 'Уникальный идентификатор задачи';
COMMENT ON COLUMN tasks.title IS 'Заголовок задачи (от 3 до 100 символов)';
COMMENT ON COLUMN tasks.description IS 'Описание задачи (опционально)';
COMMENT ON COLUMN tasks.status IS 'Статус задачи: NEW, IN_PROGRESS, DONE, CANCELLED';
COMMENT ON COLUMN tasks.created_at IS 'Дата и время создания задачи';
COMMENT ON COLUMN tasks.updated_at IS 'Дата и время последнего обновления задачи';