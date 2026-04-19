package org.example.taskmanager.service

import org.example.taskmanager.dto.request.CreateTaskRequest
import org.example.taskmanager.dto.response.TaskResponse
import org.example.taskmanager.exception.TaskNotFoundException
import org.example.taskmanager.mapper.TaskMapper.toResponse
import org.example.taskmanager.model.Task
import org.example.taskmanager.model.TaskStatus
import org.example.taskmanager.repository.TaskRepository
import org.example.taskmanager.dto.response.PageResponse
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Service
import reactor.core.publisher.Mono
import reactor.core.scheduler.Schedulers
import java.time.LocalDateTime

@Service
class TaskService(
    private val taskRepository: TaskRepository
) {
    private val log = LoggerFactory.getLogger(javaClass)

    fun createTask(request: CreateTaskRequest): Mono<TaskResponse> {
        log.debug("Creating new task with title: {}", request.title)

        val now = LocalDateTime.now()
        val task = Task(
            id = null,
            title = request.title,
            description = request.description,
            status = TaskStatus.NEW,
            createdAt = now,
            updatedAt = now
        )

        return taskRepository.save(task)
            .doOnSuccess { savedTask ->
                log.info("Task created successfully with id: {}", savedTask.id)
            }
            .doOnError { error ->
                log.error("Failed to create task: {}", error.message)
            }
            .map(this::toResponse)
            .subscribeOn(Schedulers.boundedElastic())
    }

    fun getTaskById(id: Long): Mono<TaskResponse> {
        log.debug("Fetching task by id: {}", id)

        return taskRepository.findById(id)
            .doOnNext { task ->
                log.debug("Task found: {}", task.id)
            }
            .map(this::toResponse)
            .switchIfEmpty(
                Mono.defer {
                    log.warn("Task not found with id: {}", id)
                    Mono.error(TaskNotFoundException(id))
                }
            )
            .subscribeOn(Schedulers.boundedElastic())
    }

    fun getTasks(page: Int, size: Int, status: TaskStatus?): Mono<PageResponse<TaskResponse>> {
        log.debug("Fetching tasks - page: {}, size: {}, status: {}", page, size, status)

        return Mono.zip(
            taskRepository.findAll(page, size, status)
                .map(this::toResponse)
                .collectList()
                .subscribeOn(Schedulers.boundedElastic()),
            taskRepository.count(status)
                .subscribeOn(Schedulers.boundedElastic())
        ).map { tuple ->
            PageResponse<TaskResponse>(
                content = tuple.t1,
                page = page,
                size = size,
                totalElements = tuple.t2
            )
        }.doOnNext { pageResponse ->
            log.debug("Returned {} tasks out of {}", pageResponse.content.size, pageResponse.totalElements)
        }.doOnError { error ->
            log.error("Failed to fetch tasks: {}", error.message)
        }
    }

    fun updateTaskStatus(id: Long, newStatus: TaskStatus): Mono<TaskResponse> {
        log.debug("Updating task {} status to: {}", id, newStatus)

        return validateTaskExists(id)
            .flatMap {
                updateStatusAndReturnTask(id, newStatus)
            }
            .doOnSuccess { task ->
                log.info("Task {} status updated to {}", id, newStatus)
            }
            .doOnError { error ->
                log.error("Failed to update task {} status: {}", id, error.message)
            }
    }

    fun deleteTask(id: Long): Mono<Void> {
        log.debug("Deleting task with id: {}", id)

        return validateTaskExists(id)
            .flatMap {
                taskRepository.deleteById(id)
                    .doOnSuccess { rowsDeleted ->
                        log.info("Task {} deleted successfully", id)
                    }
                    .then()
            }
            .doOnError { error ->
                log.error("Failed to delete task {}: {}", id, error.message)
            }
    }

    private fun validateTaskExists(id: Long): Mono<Boolean> {
        return taskRepository.existsById(id)
            .flatMap { exists ->
                if (exists) {
                    Mono.just(true)
                } else {
                    log.warn("Task not found with id: {}", id)
                    Mono.error(TaskNotFoundException(id))
                }
            }
    }

    private fun updateStatusAndReturnTask(id: Long, newStatus: TaskStatus): Mono<TaskResponse> {
        val updatedAt = LocalDateTime.now()

        return taskRepository.updateStatus(id, newStatus, updatedAt)
            .flatMap { rowsUpdated ->
                if (rowsUpdated > 0) {
                    getTaskById(id)
                } else {
                    log.error("Failed to update status for task {}, rows updated: {}", id, rowsUpdated)
                    Mono.error(TaskNotFoundException(id))
                }
            }
    }

    private fun toResponse(task: Task): TaskResponse = task.toResponse()

}