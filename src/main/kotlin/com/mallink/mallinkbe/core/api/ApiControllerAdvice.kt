package com.mallink.mallinkbe.core.api

import com.mallink.mallinkbe.support.error.CoreException
import com.mallink.mallinkbe.support.error.ErrorType
import com.mallink.mallinkbe.support.response.ApiResponse
import org.slf4j.Logger
import org.slf4j.LoggerFactory
import org.springframework.boot.logging.LogLevel
import org.springframework.dao.DataIntegrityViolationException
import org.springframework.http.ResponseEntity
import org.springframework.http.converter.HttpMessageNotReadableException
import org.springframework.web.HttpRequestMethodNotSupportedException
import org.springframework.web.bind.MissingServletRequestParameterException
import org.springframework.web.bind.annotation.ExceptionHandler
import org.springframework.web.bind.annotation.RestControllerAdvice
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException
import org.springframework.web.servlet.resource.NoResourceFoundException

@RestControllerAdvice
class ApiControllerAdvice {
    private val log: Logger = LoggerFactory.getLogger(javaClass)

    @ExceptionHandler(CoreException::class)
    fun handleCoreException(e: CoreException): ResponseEntity<ApiResponse<Any>> {
        when (e.errorType.logLevel) {
            // CoreException 은 우리가 제어하는 도메인 시그널이라 throw 지점만 담긴 스택 트레이스는 노이즈다.
            // ERROR 만 트레이스를 남기고, INFO/WARN 은 메시지·코드·상태로 충분하다.
            LogLevel.ERROR -> log.error("CoreException : {}", e.message, e)
            LogLevel.WARN -> log.warn("CoreException : {}", e.message)
            else -> log.info("CoreException : {}", e.message)
        }
        return ResponseEntity(ApiResponse.error(e.errorType, e.data), e.errorType.status)
    }

    // 잘못된 경로변수·쿼리파라미터·요청 형식은 클라이언트 오류(400)이지 서버 오류(500)가 아니다.
    @ExceptionHandler(
        MethodArgumentTypeMismatchException::class,
        HttpMessageNotReadableException::class,
        MissingServletRequestParameterException::class,
        HttpRequestMethodNotSupportedException::class,
        NoResourceFoundException::class,
        DataIntegrityViolationException::class,
    )
    fun handleBadRequest(e: Exception): ResponseEntity<ApiResponse<Any>> {
        log.warn("잘못된 요청 : {}", e.message)
        return ResponseEntity(ApiResponse.error(ErrorType.INVALID_REQUEST), ErrorType.INVALID_REQUEST.status)
    }

    @ExceptionHandler(Exception::class)
    fun handleException(e: Exception): ResponseEntity<ApiResponse<Any>> {
        log.error("Exception : {}", e.message, e)
        return ResponseEntity(ApiResponse.error(ErrorType.DEFAULT_ERROR), ErrorType.DEFAULT_ERROR.status)
    }
}