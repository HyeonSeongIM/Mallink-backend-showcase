package com.mallink.mallinkbe.support.logging

import okhttp3.Interceptor
import org.slf4j.MDC
import java.util.UUID
import java.util.function.Supplier

// 요청 하나를 여러 서버에 걸쳐 추적하는 id — ThreadLocal + MDC(로그 패턴 %X{traceId})
// 없을 때 자동 생성하지 않음 : 요청 밖 스레드(@Scheduled 등)는 재사용되므로 생성하면 같은 id가 계속 남음
object TraceIdContext {
    const val HEADER = "X-Trace-Id"
    private const val MDC_KEY = "traceId"

    private val threadLocal = ThreadLocal<String>()

    fun current(): String? = threadLocal.get()

    fun set(id: String) {
        threadLocal.set(id)
        MDC.put(MDC_KEY, id)
    }

    fun clear() {
        threadLocal.remove()
        MDC.remove(MDC_KEY)
    }

    fun newId(): String = UUID.randomUUID().toString().replace("-", "")

    // OkHttp로 나가는 요청에 X-Trace-Id — traceId가 없으면(요청 밖) 원 요청 그대로
    val interceptor = Interceptor { chain ->
        val id = current()
        chain.proceed(if (id == null) chain.request() else chain.request().newBuilder().header(HEADER, id).build())
    }

    // 다른 스레드로 넘기는 작업용 — 넘기는 시점의 traceId를 실행 스레드에 심고, 끝나면 지움
    fun wrap(task: Runnable): Runnable {
        val id = current()
        return Runnable { runWith(id) { task.run() } }
    }

    fun <T> wrap(task: Supplier<T>): Supplier<T> {
        val id = current()
        return Supplier { runWith(id) { task.get() } }
    }

    private inline fun <T> runWith(id: String?, block: () -> T): T {
        id?.let(::set)
        try {
            return block()
        } finally {
            clear()
        }
    }
}
