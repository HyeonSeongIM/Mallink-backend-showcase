package com.mallink.mallinkbe.support.logging

import jakarta.servlet.FilterChain
import jakarta.servlet.http.HttpServletRequest
import jakarta.servlet.http.HttpServletResponse
import org.springframework.core.Ordered
import org.springframework.core.annotation.Order
import org.springframework.stereotype.Component
import org.springframework.web.filter.OncePerRequestFilter

// 모든 요청에 traceId 부여 — 앞단(nginx/다른 서버)이 보낸 X-Trace-Id가 있으면 이어 쓰고, 없으면 새로 만듦
// JWT 필터보다 먼저 돌아야 인증 단계 로그에도 traceId가 찍힘
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
class TraceIdFilter : OncePerRequestFilter() {

    override fun doFilterInternal(request: HttpServletRequest, response: HttpServletResponse, chain: FilterChain) {
        // 외부 값이 로그에 그대로 찍히므로 형식이 맞을 때만 채택 (로그 인젝션 방지)
        val id = request.getHeader(TraceIdContext.HEADER)?.takeIf { VALID.matches(it) } ?: TraceIdContext.newId()

        TraceIdContext.set(id)
        response.setHeader(TraceIdContext.HEADER, id)
        try {
            chain.doFilter(request, response)
        } finally {
            TraceIdContext.clear() // 톰캣 스레드 재사용 — 안 지우면 다음 요청이 이 id를 씀
        }
    }

    companion object {
        private val VALID = Regex("[A-Za-z0-9-]{1,64}")
    }
}
