package com.taskmanager.service

import com.taskmanager.dto.CreateTaskRequest
import com.taskmanager.dto.PageResponse
import com.taskmanager.dto.TaskResponse
import com.taskmanager.dto.toResponse
import com.taskmanager.exception.TaskNotFoundException
import com.taskmanager.model.Task
import com.taskmanager.model.TaskStatus
import com.taskmanager.repository.TaskRepository
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Service
import reactor.core.publisher.Mono
import reactor.core.scheduler.Schedulers
import java.time.LocalDateTime
import kotlin.math.ceil

@Service
class TaskService(private val taskRepository: TaskRepository) {

    private val log = LoggerFactory.getLogger(javaClass)

    fun createTask(request: CreateTaskRequest): Mono<TaskResponse> =
        Mono.fromCallable {
            log.info("Creating task: title='{}'", request.title)
            val now = LocalDateTime.now()
            taskRepository.save(
                Task(
                    id = 0,
                    title = request.title,
                    description = request.description,
                    status = TaskStatus.NEW,
                    createdAt = now,
                    updatedAt = now,
                )
            )
        }
            .map { it.toResponse() }
            .subscribeOn(Schedulers.boundedElastic())

    fun getTaskById(id: Long): Mono<TaskResponse> =
        Mono.fromCallable {
            taskRepository.findById(id) ?: throw TaskNotFoundException(id)
        }
            .map { it.toResponse() }
            .subscribeOn(Schedulers.boundedElastic())

    fun getTasks(page: Int, size: Int, status: TaskStatus?): Mono<PageResponse<TaskResponse>> =
        Mono.fromCallable {
            val tasks = taskRepository.findAll(page, size, status)
            val total = taskRepository.countAll(status)
            val totalPages = if (total == 0L) 0 else ceil(total.toDouble() / size).toInt()
            PageResponse(
                content = tasks.map { it.toResponse() },
                page = page,
                size = size,
                totalElements = total,
                totalPages = totalPages,
            )
        }
            .subscribeOn(Schedulers.boundedElastic())

    fun updateStatus(id: Long, status: TaskStatus): Mono<TaskResponse> =
        Mono.fromCallable {
            log.info("Updating task id={} status to {}", id, status)
            val affected = taskRepository.updateStatus(id, status)
            if (affected == 0) throw TaskNotFoundException(id)
            taskRepository.findById(id) ?: throw TaskNotFoundException(id)
        }
            .map { it.toResponse() }
            .subscribeOn(Schedulers.boundedElastic())

    fun deleteTask(id: Long): Mono<Void> =
        Mono.fromCallable {
            log.info("Deleting task id={}", id)
            val affected = taskRepository.deleteById(id)
            if (affected == 0) throw TaskNotFoundException(id)
        }
            .then()
            .subscribeOn(Schedulers.boundedElastic())
}
