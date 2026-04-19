package org.example.taskmanager.repository

import org.example.taskmanager.model.Task
import org.example.taskmanager.model.TaskStatus
import org.springframework.jdbc.core.simple.JdbcClient
import org.springframework.stereotype.Repository
import reactor.core.publisher.Flux
import reactor.core.publisher.Mono
import reactor.core.scheduler.Scheduler
import java.sql.ResultSet
import java.time.LocalDateTime

@Repository
class TaskRepository(
    private val jdbcClient: JdbcClient,
    private val jdbcScheduler: Scheduler
) {

    fun save(task: Task): Mono<Task> {
        return Mono.fromCallable {
            val sql = """
                INSERT INTO tasks (title, description, status, created_at, updated_at)
                VALUES (:title, :description, :status, :createdAt, :updatedAt)
                RETURNING id, title, description, status, created_at, updated_at
            """.trimIndent()

            jdbcClient.sql(sql)
                .param("title", task.title)
                .param("description", task.description)
                .param("status", task.status.name)
                .param("createdAt", task.createdAt)
                .param("updatedAt", task.updatedAt)
                .query(this::mapRow)
                .single()
        }.subscribeOn(jdbcScheduler)
    }

    fun findById(id: Long): Mono<Task> {
        return Mono.fromCallable {
            val sql = """
                SELECT id, title, description, status, created_at, updated_at
                FROM tasks
                WHERE id = :id
            """.trimIndent()

            jdbcClient.sql(sql)
                .param("id", id)
                .query(this::mapRow)
                .single()
        }.onErrorResume { Mono.empty() }
            .subscribeOn(jdbcScheduler)
    }

    fun findAll(page: Int, size: Int, status: TaskStatus?): Flux<Task> {
        return Flux.defer {
            val sql = buildFindAllQuery(status)
            val offset = page * size

            val statementSpec = jdbcClient.sql(sql)
                .param("limit", size)
                .param("offset", offset)

            val finalStatement = if (status != null) {
                statementSpec.param("status", status.name)
            } else {
                statementSpec
            }

            Flux.fromIterable(
                finalStatement.query(this::mapRow).list()
            )
        }.subscribeOn(jdbcScheduler)
    }

    fun count(status: TaskStatus?): Mono<Long> {
        return Mono.fromCallable {
            val sql = buildCountQuery(status)

            val statementSpec = jdbcClient.sql(sql)

            val finalStatement = if (status != null) {
                statementSpec.param("status", status.name)
            } else {
                statementSpec
            }

            finalStatement.query(Long::class.java).single()
        }.subscribeOn(jdbcScheduler)
    }

    fun updateStatus(id: Long, status: TaskStatus, updatedAt: LocalDateTime): Mono<Int> {
        return Mono.fromCallable {
            val sql = """
                UPDATE tasks
                SET status = :status, updated_at = :updatedAt
                WHERE id = :id
            """.trimIndent()

            jdbcClient.sql(sql)
                .param("id", id)
                .param("status", status.name)
                .param("updatedAt", updatedAt)
                .update()
        }.subscribeOn(jdbcScheduler)
    }

    fun deleteById(id: Long): Mono<Int> {
        return Mono.fromCallable {
            val sql = """
                DELETE FROM tasks
                WHERE id = :id
            """.trimIndent()

            jdbcClient.sql(sql)
                .param("id", id)
                .update()
        }.subscribeOn(jdbcScheduler)
    }

    fun existsById(id: Long): Mono<Boolean> {
        return Mono.fromCallable {
            val sql = """
                SELECT EXISTS(SELECT 1 FROM tasks WHERE id = :id)
            """.trimIndent()

            val exists = jdbcClient.sql(sql)
                .param("id", id)
                .query(Boolean::class.java)
                .single()
            exists
        }.subscribeOn(jdbcScheduler)
    }

    private fun buildFindAllQuery(status: TaskStatus?): String {
        val baseSql = """
            SELECT id, title, description, status, created_at, updated_at
            FROM tasks
        """.trimIndent()

        val whereClause = if (status != null) {
            " WHERE status = :status"
        } else {
            ""
        }

        val orderBy = " ORDER BY created_at DESC"
        val limitOffset = " LIMIT :limit OFFSET :offset"

        return baseSql + whereClause + orderBy + limitOffset
    }

    private fun buildCountQuery(status: TaskStatus?): String {
        val baseSql = "SELECT COUNT(*) FROM tasks"

        return if (status != null) {
            "$baseSql WHERE status = :status"
        } else {
            baseSql
        }
    }

    private fun mapRow(rs: ResultSet, rowNum: Int): Task {
        return Task(
            id = rs.getLong("id"),
            title = rs.getString("title"),
            description = rs.getString("description"),
            status = TaskStatus.valueOf(rs.getString("status")),
            createdAt = rs.getTimestamp("created_at").toLocalDateTime(),
            updatedAt = rs.getTimestamp("updated_at").toLocalDateTime()
        )
    }
}