package com.taskmanager.repository

import com.taskmanager.model.Task
import com.taskmanager.model.TaskStatus
import org.springframework.jdbc.core.simple.JdbcClient
import org.springframework.stereotype.Repository
import java.sql.ResultSet
import java.time.LocalDateTime

@Repository
class TaskRepository(private val jdbcClient: JdbcClient) {

    companion object {
        internal val SQL_INSERT = """
            INSERT INTO tasks (title, description, status, created_at, updated_at)
            VALUES (:title, :description, :status, :createdAt, :updatedAt)
            RETURNING id
        """.trimIndent()

        internal const val SQL_FIND_BY_ID = "SELECT * FROM tasks WHERE id = :id"

        internal val SQL_UPDATE_STATUS = """
            UPDATE tasks
            SET status = :status, updated_at = :updatedAt
            WHERE id = :id
        """.trimIndent()

        internal const val SQL_DELETE_BY_ID = "DELETE FROM tasks WHERE id = :id"

        private const val SELECT_BASE = "SELECT * FROM tasks"
        private const val COUNT_BASE = "SELECT COUNT(*) FROM tasks"
        private const val STATUS_FILTER = " WHERE status = :status"
        private const val ORDER_LIMIT = " ORDER BY created_at DESC LIMIT :size OFFSET :offset"

        internal const val SQL_FIND_ALL = "$SELECT_BASE$ORDER_LIMIT"
        internal const val SQL_FIND_ALL_FILTERED = "$SELECT_BASE$STATUS_FILTER$ORDER_LIMIT"
        internal const val SQL_COUNT_ALL = COUNT_BASE
        internal const val SQL_COUNT_ALL_FILTERED = "$COUNT_BASE$STATUS_FILTER"
    }

    fun save(task: Task): Task {
        val id = jdbcClient.sql(SQL_INSERT)
            .param("title", task.title)
            .param("description", task.description)
            .param("status", task.status.name)
            .param("createdAt", task.createdAt)
            .param("updatedAt", task.updatedAt)
            .query(Long::class.java)
            .single()
        return task.copy(id = id)
    }

    fun findById(id: Long): Task? =
        jdbcClient.sql(SQL_FIND_BY_ID)
            .param("id", id)
            .query(::mapRow)
            .optional()
            .orElse(null)

    fun findAll(page: Int, size: Int, status: TaskStatus?): List<Task> {
        val offset = page * size
        var spec = jdbcClient.sql(if (status != null) SQL_FIND_ALL_FILTERED else SQL_FIND_ALL)
        if (status != null) spec = spec.param("status", status.name)
        return spec.param("size", size).param("offset", offset).query(::mapRow).list()
    }

    fun countAll(status: TaskStatus?): Long {
        var spec = jdbcClient.sql(if (status != null) SQL_COUNT_ALL_FILTERED else SQL_COUNT_ALL)
        if (status != null) spec = spec.param("status", status.name)
        return spec.query(Long::class.java).single()
    }

    fun updateStatus(id: Long, status: TaskStatus): Int =
        jdbcClient.sql(SQL_UPDATE_STATUS)
            .param("status", status.name)
            .param("updatedAt", LocalDateTime.now())
            .param("id", id)
            .update()

    fun deleteById(id: Long): Int =
        jdbcClient.sql(SQL_DELETE_BY_ID)
            .param("id", id)
            .update()

    private fun mapRow(rs: ResultSet, @Suppress("UNUSED_PARAMETER") rowNum: Int) = Task(
        id = rs.getLong("id"),
        title = rs.getString("title"),
        description = rs.getString("description"),
        status = TaskStatus.valueOf(rs.getString("status")),
        createdAt = rs.getObject("created_at", LocalDateTime::class.java),
        updatedAt = rs.getObject("updated_at", LocalDateTime::class.java),
    )
}
