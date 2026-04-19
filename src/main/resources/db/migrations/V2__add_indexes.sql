-- Индекс для сортировки по created_at (используется в GET /api/tasks)
CREATE INDEX IF NOT EXISTS idx_tasks_created_at ON tasks(created_at DESC);

-- Индекс для фильтрации по статусу
CREATE INDEX IF NOT EXISTS idx_tasks_status ON tasks(status);

-- Составной индекс для оптимизации запросов с фильтром по статусу и сортировкой
CREATE INDEX IF NOT EXISTS idx_tasks_status_created_at ON tasks(status, created_at DESC);