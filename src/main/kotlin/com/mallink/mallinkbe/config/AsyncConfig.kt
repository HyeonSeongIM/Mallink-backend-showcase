package com.mallink.mallinkbe.config

import com.mallink.mallinkbe.support.logging.TraceIdContext
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.core.task.TaskDecorator
import org.springframework.scheduling.annotation.EnableAsync

@Configuration
@EnableAsync
class AsyncConfig {

    // @Async 작업에 요청의 traceId 전달 — Boot 기본 async 실행기가 TaskDecorator 빈을 자동 적용
    @Bean
    fun traceIdTaskDecorator(): TaskDecorator = TaskDecorator { TraceIdContext.wrap(it) }
}
