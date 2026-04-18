package com.taskmanager.controller

import com.taskmanager.dto.CreateTaskRequest
import com.taskmanager.dto.PageResponse
import com.taskmanager.dto.TaskResponse
import com.taskmanager.dto.UpdateStatusRequest
import com.taskmanager.exception.GlobalExceptionHandler
import com.taskmanager.exception.TaskNotFoundException
import com.taskmanager.model.TaskStatus
import com.taskmanager.service.TaskService
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.MethodSource
import org.mockito.kotlin.any
import org.mockito.kotlin.whenever
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest
import org.springframework.boot.test.mock.mockito.MockBean
import org.springframework.context.annotation.Import
import org.springframework.http.MediaType
import org.springframework.test.web.reactive.server.WebTestClient
import org.springframework.test.web.servlet.client.MockMvcWebTestClient
import org.springframework.web.context.WebApplicationContext
import reactor.core.publisher.Mono
import java.time.LocalDateTime
import java.util.stream.Stream

@WebMvcTest(TaskController::class)
@Import(GlobalExceptionHandler::class)
class TaskControllerTest {

    @Autowired
    private lateinit var wac: WebApplicationContext

    @MockBean
    private lateinit var taskService: TaskService

    private lateinit var client: WebTestClient

    @BeforeEach
    fun setUp() {
        client = MockMvcWebTestClient.bindToApplicationContext(wac).build()
    }

    private val now = LocalDateTime.of(2026, 3, 26, 12, 0, 0)

    companion object {
        @JvmStatic
        fun invalidTitles(): Stream<String> = Stream.of("", "ab", "a".repeat(101))
    }

    @Test
    fun `POST api-tasks returns 201 with created task`() {
        val request = CreateTaskRequest(title = "Prepare report", description = "Monthly financial report")
        whenever(taskService.createTask(any())).thenReturn(Mono.just(sampleResponse()))

        client.post().uri("/api/tasks")
            .contentType(MediaType.APPLICATION_JSON)
            .bodyValue(request)
            .exchange()
            .expectStatus().isCreated
            .expectBody()
            .jsonPath("$.id").isEqualTo(1)
            .jsonPath("$.status").isEqualTo("NEW")
            .jsonPath("$.title").isEqualTo("Prepare report")
    }

    @ParameterizedTest
    @MethodSource("invalidTitles")
    fun `POST api-tasks returns 400 for invalid title`(title: String) {
        client.post().uri("/api/tasks")
            .contentType(MediaType.APPLICATION_JSON)
            .bodyValue(mapOf("title" to title))
            .exchange()
            .expectStatus().isBadRequest
    }

    @Test
    fun `POST api-tasks returns 400 with message when title is blank`() {
        client.post().uri("/api/tasks")
            .contentType(MediaType.APPLICATION_JSON)
            .bodyValue(mapOf("title" to ""))
            .exchange()
            .expectStatus().isBadRequest
            .expectBody()
            .jsonPath("$.status").isEqualTo(400)
            .jsonPath("$.error").isEqualTo("Bad Request")
            .jsonPath("$.message").value<String> { assertTrue(it.contains("Title must not be blank")) }
    }

    @Test
    fun `POST api-tasks returns 400 with message when title is too short`() {
        client.post().uri("/api/tasks")
            .contentType(MediaType.APPLICATION_JSON)
            .bodyValue(mapOf("title" to "ab"))
            .exchange()
            .expectStatus().isBadRequest
            .expectBody()
            .jsonPath("$.message").value<String> { assertTrue(it.contains("Title must be between 3 and 100 characters")) }
    }

    @Test
    fun `GET api-tasks returns 200 with page`() {
        val page = PageResponse(
            content = listOf(sampleResponse()),
            page = 0,
            size = 10,
            totalElements = 1,
            totalPages = 1,
        )
        whenever(taskService.getTasks(0, 10, null)).thenReturn(Mono.just(page))

        client.get().uri("/api/tasks?page=0&size=10")
            .exchange()
            .expectStatus().isOk
            .expectBody()
            .jsonPath("$.content[0].id").isEqualTo(1)
            .jsonPath("$.totalElements").isEqualTo(1)
            .jsonPath("$.totalPages").isEqualTo(1)
    }

    @Test
    fun `GET api-tasks with status filter passes status to service`() {
        val page = PageResponse(
            content = listOf(sampleResponse()),
            page = 0,
            size = 10,
            totalElements = 1,
            totalPages = 1,
        )
        whenever(taskService.getTasks(0, 10, TaskStatus.NEW)).thenReturn(Mono.just(page))

        client.get().uri("/api/tasks?page=0&size=10&status=NEW")
            .exchange()
            .expectStatus().isOk
            .expectBody()
            .jsonPath("$.content[0].status").isEqualTo("NEW")
    }

    @Test
    fun `GET api-tasks-id returns 200 with task`() {
        whenever(taskService.getTaskById(1L)).thenReturn(Mono.just(sampleResponse()))

        client.get().uri("/api/tasks/1")
            .exchange()
            .expectStatus().isOk
            .expectBody()
            .jsonPath("$.id").isEqualTo(1)
    }

    @Test
    fun `GET api-tasks-id returns 404 when task not found`() {
        whenever(taskService.getTaskById(99L)).thenReturn(Mono.error(TaskNotFoundException(99L)))

        client.get().uri("/api/tasks/99")
            .exchange()
            .expectStatus().isNotFound
            .expectBody()
            .jsonPath("$.status").isEqualTo(404)
    }

    @Test
    fun `PATCH api-tasks-id-status returns 200 with updated task`() {
        val updated = sampleResponse(status = TaskStatus.DONE)
        val request = UpdateStatusRequest(status = TaskStatus.DONE)
        whenever(taskService.updateStatus(1L, TaskStatus.DONE)).thenReturn(Mono.just(updated))

        client.patch().uri("/api/tasks/1/status")
            .contentType(MediaType.APPLICATION_JSON)
            .bodyValue(request)
            .exchange()
            .expectStatus().isOk
            .expectBody()
            .jsonPath("$.status").isEqualTo("DONE")
    }

    @Test
    fun `PATCH api-tasks-id-status returns 400 for invalid status value`() {
        client.patch().uri("/api/tasks/1/status")
            .contentType(MediaType.APPLICATION_JSON)
            .bodyValue(mapOf("status" to "INVALID_STATUS"))
            .exchange()
            .expectStatus().isBadRequest
    }

    @Test
    fun `PATCH api-tasks-id-status returns 404 when task not found`() {
        val request = UpdateStatusRequest(status = TaskStatus.DONE)
        whenever(taskService.updateStatus(99L, TaskStatus.DONE))
            .thenReturn(Mono.error(TaskNotFoundException(99L)))

        client.patch().uri("/api/tasks/99/status")
            .contentType(MediaType.APPLICATION_JSON)
            .bodyValue(request)
            .exchange()
            .expectStatus().isNotFound
    }

    @Test
    fun `DELETE api-tasks-id returns 204`() {
        whenever(taskService.deleteTask(1L)).thenReturn(Mono.empty())

        client.delete().uri("/api/tasks/1")
            .exchange()
            .expectStatus().isNoContent
    }

    @Test
    fun `DELETE api-tasks-id returns 404 when task not found`() {
        whenever(taskService.deleteTask(99L)).thenReturn(Mono.error(TaskNotFoundException(99L)))

        client.delete().uri("/api/tasks/99")
            .exchange()
            .expectStatus().isNotFound
    }

    private fun sampleResponse(
        id: Long = 1L,
        status: TaskStatus = TaskStatus.NEW,
    ) = TaskResponse(
        id = id,
        title = "Prepare report",
        description = "Monthly financial report",
        status = status,
        createdAt = now,
        updatedAt = now,
    )
}
