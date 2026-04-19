package org.example.taskmanager.exception

import jakarta.validation.ConstraintViolationException
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.ExceptionHandler
import org.springframework.web.bind.annotation.RestControllerAdvice
import org.springframework.web.bind.support.WebExchangeBindException
import org.springframework.web.server.ServerWebExchange
import org.springframework.web.server.ServerWebInputException
import reactor.core.publisher.Mono
import java.time.LocalDateTime

@RestControllerAdvice
class GlobalExceptionHandler {

    @ExceptionHandler(TaskNotFoundException::class)
    fun handleTaskNotFound(
        ex: TaskNotFoundException,
        exchange: ServerWebExchange
    ): Mono<ResponseEntity<ErrorResponse>> {
        return Mono.just(ResponseEntity
            .status(HttpStatus.NOT_FOUND)
            .body(
                createErrorResponse(
                    status = HttpStatus.NOT_FOUND,
                    message = ex.message,
                    exchange = exchange,
                )
            )
        )
    }

    @ExceptionHandler(org.springframework.web.server.ServerWebInputException::class)
    fun handleServerWebInputException(
        ex: ServerWebInputException,
        exchange: ServerWebExchange
    ): Mono<ResponseEntity<ErrorResponse>> {
        return Mono.just(ResponseEntity
            .status(HttpStatus.BAD_REQUEST)
            .body(
                createErrorResponse(
                    status = HttpStatus.BAD_REQUEST,
                    message = ex.message,
                    exchange = exchange
                )
            )
        )
    }

    @ExceptionHandler(WebExchangeBindException::class)
    fun handleValidationExceptions(
        ex: WebExchangeBindException,
        exchange: ServerWebExchange
    ): Mono<ResponseEntity<ErrorResponse>> {
        val details = ex.bindingResult.fieldErrors.associate {
            it.field to (it.defaultMessage ?: "Invalid value")
        }

        return Mono.just(ResponseEntity
            .status(HttpStatus.BAD_REQUEST)
            .body(
                createErrorResponse(
                    status = HttpStatus.BAD_REQUEST,
                    message = ex.message,
                    exchange = exchange,
                    details = details
                )
            )
        )
    }

    @ExceptionHandler(ConstraintViolationException::class)
    fun handleConstraintViolation(
        ex: ConstraintViolationException,
        exchange: ServerWebExchange
    ): Mono<ResponseEntity<ErrorResponse>> {
        val details = ex.constraintViolations.associate {
            it.propertyPath.toString() to it.message
        }

        return Mono.just(ResponseEntity
            .status(HttpStatus.BAD_REQUEST)
            .body(
                createErrorResponse(
                    status = HttpStatus.BAD_REQUEST,
                    message = ex.message,
                    exchange = exchange,
                    details = details
                )
            )
        )
    }

    @ExceptionHandler(IllegalArgumentException::class)
    fun handleIllegalArgument(
        ex: IllegalArgumentException,
        exchange: ServerWebExchange
    ): Mono<ResponseEntity<ErrorResponse>> {
        return Mono.just(ResponseEntity
            .status(HttpStatus.BAD_REQUEST)
            .body(
                createErrorResponse(
                    status = HttpStatus.BAD_REQUEST,
                    message = ex.message,
                    exchange = exchange,
                )
            )
        )
    }

    @ExceptionHandler(Exception::class)
    fun handleGenericException(
        ex: Exception,
        exchange: ServerWebExchange
    ): Mono<ResponseEntity<ErrorResponse>> {
        return Mono.just(ResponseEntity
            .status(HttpStatus.INTERNAL_SERVER_ERROR)
            .body(
                createErrorResponse(
                    status = HttpStatus.INTERNAL_SERVER_ERROR,
                    message = ex.message,
                    exchange = exchange,
                )
            )
        )
    }

    private fun createErrorResponse(
        status: HttpStatus,
        message: String?,
        exchange: ServerWebExchange,
        details: Map<String, String>? = null,
    ): ErrorResponse = ErrorResponse(
        timestamp = LocalDateTime.now().toString(),
        status = status.value(),
        error = status.reasonPhrase,
        message = message ?: status.name,
        path = exchange.request.path.value(),
        details = details
    )


}