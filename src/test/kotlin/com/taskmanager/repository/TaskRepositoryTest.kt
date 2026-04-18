package com.taskmanager.repository

import com.taskmanager.model.Task
import com.taskmanager.model.TaskStatus
import com.taskmanager.repository.TaskRepository.Companion.SQL_COUNT_ALL
import com.taskmanager.repository.TaskRepository.Companion.SQL_COUNT_ALL_FILTERED
import com.taskmanager.repository.TaskRepository.Companion.SQL_DELETE_BY_ID
import com.taskmanager.repository.TaskRepository.Companion.SQL_FIND_ALL
import com.taskmanager.repository.TaskRepository.Companion.SQL_FIND_ALL_FILTERED
import com.taskmanager.repository.TaskRepository.Companion.SQL_FIND_BY_ID
import com.taskmanager.repository.TaskRepository.Companion.SQL_INSERT
import com.taskmanager.repository.TaskRepository.Companion.SQL_UPDATE_STATUS
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource
import org.mockito.kotlin.*
import org.springframework.jdbc.core.RowMapper
import org.springframework.jdbc.core.simple.JdbcClient
import java.time.LocalDateTime
import java.util.Optional

class TaskRepositoryTest {

    private val jdbcClient: JdbcClient = mock()
    private val repository = TaskRepository(jdbcClient)

    private val now = LocalDateTime.of(2026, 3, 26, 12, 0, 0)

    private fun sampleTask(id: Long = 1L) = Task(
        id = id,
        title = "Prepare report",
        description = "Monthly financial report",
        status = TaskStatus.NEW,
        createdAt = now,
        updatedAt = now,
    )

    @Test
    fun `save inserts task and returns task with generated id`() {
        val statementSpec: JdbcClient.StatementSpec = mock()
        val mappedQuerySpec: JdbcClient.MappedQuerySpec<Long> = mock()

        whenever(jdbcClient.sql(eq(SQL_INSERT))).thenReturn(statementSpec)
        whenever(statementSpec.param(any<String>(), any())).thenReturn(statementSpec)
        whenever(statementSpec.query(Long::class.java)).thenReturn(mappedQuerySpec)
        whenever(mappedQuerySpec.single()).thenReturn(42L)

        val result = repository.save(sampleTask(id = 0))

        assertEquals(42L, result.id)
        assertEquals("Prepare report", result.title)
        assertEquals(TaskStatus.NEW, result.status)
    }

    @Test
    fun `findById returns task when found`() {
        val statementSpec: JdbcClient.StatementSpec = mock()
        val mappedQuerySpec: JdbcClient.MappedQuerySpec<Task> = mock()

        whenever(jdbcClient.sql(eq(SQL_FIND_BY_ID))).thenReturn(statementSpec)
        whenever(statementSpec.param("id", 1L)).thenReturn(statementSpec)
        whenever(statementSpec.query(any<RowMapper<Task>>())).thenReturn(mappedQuerySpec)
        whenever(mappedQuerySpec.optional()).thenReturn(Optional.of(sampleTask()))

        val result = repository.findById(1L)

        assertNotNull(result)
        assertEquals(1L, result!!.id)
        assertEquals("Prepare report", result.title)
        assertEquals(TaskStatus.NEW, result.status)
    }

    @Test
    fun `findById returns null when not found`() {
        val statementSpec: JdbcClient.StatementSpec = mock()
        val mappedQuerySpec: JdbcClient.MappedQuerySpec<Task> = mock()

        whenever(jdbcClient.sql(eq(SQL_FIND_BY_ID))).thenReturn(statementSpec)
        whenever(statementSpec.param("id", 99L)).thenReturn(statementSpec)
        whenever(statementSpec.query(any<RowMapper<Task>>())).thenReturn(mappedQuerySpec)
        whenever(mappedQuerySpec.optional()).thenReturn(Optional.empty())

        assertNull(repository.findById(99L))
    }

    @Test
    fun `findAll without status queries all tasks with pagination`() {
        val statementSpec: JdbcClient.StatementSpec = mock()
        val mappedQuerySpec: JdbcClient.MappedQuerySpec<Task> = mock()

        whenever(jdbcClient.sql(eq(SQL_FIND_ALL))).thenReturn(statementSpec)
        whenever(statementSpec.param("size", 10)).thenReturn(statementSpec)
        whenever(statementSpec.param("offset", 0)).thenReturn(statementSpec)
        whenever(statementSpec.query(any<RowMapper<Task>>())).thenReturn(mappedQuerySpec)
        whenever(mappedQuerySpec.list()).thenReturn(listOf(sampleTask()))

        val result = repository.findAll(0, 10, null)

        assertEquals(1, result.size)
        assertEquals("Prepare report", result[0].title)
    }

    @Test
    fun `findAll with status queries filtered tasks`() {
        val statementSpec: JdbcClient.StatementSpec = mock()
        val mappedQuerySpec: JdbcClient.MappedQuerySpec<Task> = mock()

        whenever(jdbcClient.sql(eq(SQL_FIND_ALL_FILTERED))).thenReturn(statementSpec)
        whenever(statementSpec.param("status", "NEW")).thenReturn(statementSpec)
        whenever(statementSpec.param("size", 10)).thenReturn(statementSpec)
        whenever(statementSpec.param("offset", 0)).thenReturn(statementSpec)
        whenever(statementSpec.query(any<RowMapper<Task>>())).thenReturn(mappedQuerySpec)
        whenever(mappedQuerySpec.list()).thenReturn(listOf(sampleTask()))

        assertEquals(1, repository.findAll(0, 10, TaskStatus.NEW).size)
    }

    @Test
    fun `countAll without status returns total count`() {
        val statementSpec: JdbcClient.StatementSpec = mock()
        val mappedQuerySpec: JdbcClient.MappedQuerySpec<Long> = mock()

        whenever(jdbcClient.sql(eq(SQL_COUNT_ALL))).thenReturn(statementSpec)
        whenever(statementSpec.query(Long::class.java)).thenReturn(mappedQuerySpec)
        whenever(mappedQuerySpec.single()).thenReturn(5L)

        assertEquals(5L, repository.countAll(null))
    }

    @Test
    fun `countAll with status returns filtered count`() {
        val statementSpec: JdbcClient.StatementSpec = mock()
        val mappedQuerySpec: JdbcClient.MappedQuerySpec<Long> = mock()

        whenever(jdbcClient.sql(eq(SQL_COUNT_ALL_FILTERED))).thenReturn(statementSpec)
        whenever(statementSpec.param("status", "NEW")).thenReturn(statementSpec)
        whenever(statementSpec.query(Long::class.java)).thenReturn(mappedQuerySpec)
        whenever(mappedQuerySpec.single()).thenReturn(3L)

        assertEquals(3L, repository.countAll(TaskStatus.NEW))
    }

    @Test
    fun `updateStatus calls SQL with correct params and returns affected rows`() {
        val statementSpec: JdbcClient.StatementSpec = mock()

        whenever(jdbcClient.sql(eq(SQL_UPDATE_STATUS))).thenReturn(statementSpec)
        whenever(statementSpec.param(eq("status"), eq("DONE"))).thenReturn(statementSpec)
        whenever(statementSpec.param(eq("updatedAt"), any<LocalDateTime>())).thenReturn(statementSpec)
        whenever(statementSpec.param(eq("id"), eq(1L))).thenReturn(statementSpec)
        whenever(statementSpec.update()).thenReturn(1)

        assertEquals(1, repository.updateStatus(1L, TaskStatus.DONE))
        verify(statementSpec).param("status", "DONE")
        verify(statementSpec).param("id", 1L)
    }

    @ParameterizedTest
    @CsvSource("1, 1", "999, 0")
    fun `deleteById returns affected rows count`(id: Long, expected: Int) {
        val statementSpec: JdbcClient.StatementSpec = mock()

        whenever(jdbcClient.sql(eq(SQL_DELETE_BY_ID))).thenReturn(statementSpec)
        whenever(statementSpec.param("id", id)).thenReturn(statementSpec)
        whenever(statementSpec.update()).thenReturn(expected)

        assertEquals(expected, repository.deleteById(id))
    }
}
