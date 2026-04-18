package com.taskmanager.service

import com.taskmanager.dto.CreateTaskRequest
import com.taskmanager.exception.TaskNotFoundException
import com.taskmanager.model.Task
import com.taskmanager.model.TaskStatus
import com.taskmanager.repository.TaskRepository
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.mockito.kotlin.*
import reactor.test.StepVerifier
import java.time.LocalDateTime

class TaskServiceTest {

    private val taskRepository: TaskRepository = mock()
    private val taskService = TaskService(taskRepository)

    private val now = LocalDateTime.of(2026, 3, 26, 12, 0, 0)

    @Test
    fun `createTask saves task and returns TaskResponse`() {
        val request = CreateTaskRequest(title = "Prepare report", description = "Monthly financial report")
        whenever(taskRepository.save(any())).thenReturn(sampleTask())

        StepVerifier.create(taskService.createTask(request))
            .assertNext { response ->
                assertEquals(1L, response.id)
                assertEquals("Prepare report", response.title)
                assertEquals(TaskStatus.NEW, response.status)
            }
            .verifyComplete()

        verify(taskRepository).save(any())
    }

    @Test
    fun `getTaskById returns TaskResponse when task exists`() {
        whenever(taskRepository.findById(1L)).thenReturn(sampleTask())

        StepVerifier.create(taskService.getTaskById(1L))
            .assertNext { response ->
                assertEquals(1L, response.id)
                assertEquals("Prepare report", response.title)
            }
            .verifyComplete()
    }

    @Test
    fun `getTaskById throws TaskNotFoundException when task not found`() {
        whenever(taskRepository.findById(99L)).thenReturn(null)

        StepVerifier.create(taskService.getTaskById(99L))
            .expectErrorMatches { it is TaskNotFoundException && it.message!!.contains("99") }
            .verify()
    }

    @Test
    fun `updateStatus updates task status and returns updated TaskResponse`() {
        whenever(taskRepository.updateStatus(eq(1L), eq(TaskStatus.DONE))).thenReturn(1)
        whenever(taskRepository.findById(1L)).thenReturn(sampleTask(status = TaskStatus.DONE))

        StepVerifier.create(taskService.updateStatus(1L, TaskStatus.DONE))
            .assertNext { response ->
                assertEquals(TaskStatus.DONE, response.status)
            }
            .verifyComplete()
    }

    @Test
    fun `updateStatus throws TaskNotFoundException when task not found`() {
        whenever(taskRepository.updateStatus(eq(99L), any())).thenReturn(0)

        StepVerifier.create(taskService.updateStatus(99L, TaskStatus.DONE))
            .expectErrorMatches { it is TaskNotFoundException && it.message!!.contains("99") }
            .verify()
    }

    @Test
    fun `deleteTask deletes task and completes`() {
        whenever(taskRepository.deleteById(1L)).thenReturn(1)

        StepVerifier.create(taskService.deleteTask(1L))
            .verifyComplete()

        verify(taskRepository).deleteById(1L)
    }

    @Test
    fun `deleteTask throws TaskNotFoundException when task not found`() {
        whenever(taskRepository.deleteById(99L)).thenReturn(0)

        StepVerifier.create(taskService.deleteTask(99L))
            .expectErrorMatches { it is TaskNotFoundException && it.message!!.contains("99") }
            .verify()
    }

    @Test
    fun `getTasks returns paginated list filtered by status`() {
        val tasks = listOf(sampleTask(1L), sampleTask(2L))
        whenever(taskRepository.findAll(0, 10, TaskStatus.NEW)).thenReturn(tasks)
        whenever(taskRepository.countAll(TaskStatus.NEW)).thenReturn(2L)

        StepVerifier.create(taskService.getTasks(0, 10, TaskStatus.NEW))
            .assertNext { page ->
                assertEquals(2, page.content.size)
                assertEquals(2L, page.totalElements)
                assertEquals(1, page.totalPages)
                assertEquals(0, page.page)
                assertEquals(10, page.size)
            }
            .verifyComplete()
    }

    @Test
    fun `getTasks returns all tasks without status filter`() {
        val tasks = listOf(sampleTask(1L), sampleTask(2L, TaskStatus.DONE))
        whenever(taskRepository.findAll(0, 10, null)).thenReturn(tasks)
        whenever(taskRepository.countAll(null)).thenReturn(2L)

        StepVerifier.create(taskService.getTasks(0, 10, null))
            .assertNext { page ->
                assertEquals(2, page.content.size)
                assertEquals(2L, page.totalElements)
                assertEquals(1, page.totalPages)
            }
            .verifyComplete()
    }

    @Test
    fun `getTasks returns empty page when no tasks exist`() {
        whenever(taskRepository.findAll(0, 10, null)).thenReturn(emptyList())
        whenever(taskRepository.countAll(null)).thenReturn(0L)

        StepVerifier.create(taskService.getTasks(0, 10, null))
            .assertNext { page ->
                assertTrue(page.content.isEmpty())
                assertEquals(0L, page.totalElements)
                assertEquals(0, page.totalPages)
            }
            .verifyComplete()
    }

    private fun sampleTask(
        id: Long = 1L,
        status: TaskStatus = TaskStatus.NEW,
    ) = Task(
        id = id,
        title = "Prepare report",
        description = "Monthly financial report",
        status = status,
        createdAt = now,
        updatedAt = now,
    )
}
