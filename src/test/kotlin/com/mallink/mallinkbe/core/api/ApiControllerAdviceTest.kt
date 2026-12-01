package com.mallink.mallinkbe.core.api

import ch.qos.logback.classic.Level
import ch.qos.logback.classic.Logger
import ch.qos.logback.classic.spi.ILoggingEvent
import ch.qos.logback.core.read.ListAppender
import com.mallink.mallinkbe.support.error.CoreException
import com.mallink.mallinkbe.support.error.ErrorType
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.slf4j.LoggerFactory
import org.springframework.dao.DataIntegrityViolationException
import org.springframework.http.HttpStatus
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class ApiControllerAdviceTest {

    private val advice = ApiControllerAdvice()
    private val logger = LoggerFactory.getLogger(ApiControllerAdvice::class.java) as Logger
    private val appender = ListAppender<ILoggingEvent>()

    @BeforeEach
    fun setUp() {
        appender.start()
        logger.addAppender(appender)
    }

    @AfterEach
    fun tearDown() {
        logger.detachAppender(appender)
        appender.stop()
    }

    @Test
    fun `INFO 레벨 CoreException은 스택 트레이스 없이 로깅된다`() {
        advice.handleCoreException(CoreException(ErrorType.INVALID_REFRESH_TOKEN))

        val event = appender.list.single()
        assertEquals(Level.INFO, event.level)
        assertNull(event.throwableProxy)
    }

    @Test
    fun `WARN 레벨 CoreException은 스택 트레이스 없이 로깅된다`() {
        advice.handleCoreException(CoreException(ErrorType.REFRESH_TOKEN_REUSED))

        val event = appender.list.single()
        assertEquals(Level.WARN, event.level)
        assertNull(event.throwableProxy)
    }

    @Test
    fun `ERROR 레벨 CoreException은 스택 트레이스를 남긴다`() {
        advice.handleCoreException(CoreException(ErrorType.NOT_FOUND_DATA))

        val event = appender.list.single()
        assertEquals(Level.ERROR, event.level)
        assertNotNull(event.throwableProxy)
    }

    @Test
    fun `잘못된 요청 계열 예외는 500이 아닌 400으로 응답한다`() {
        val response = advice.handleBadRequest(DataIntegrityViolationException("dup"))

        assertEquals(HttpStatus.BAD_REQUEST, response.statusCode)
        assertEquals(ErrorType.INVALID_REQUEST.code.name, response.body?.error?.code)
    }
}
