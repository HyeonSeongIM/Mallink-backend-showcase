package com.mallink.mallinkbe.core.domain.search

import com.mallink.mallinkbe.support.logging.TraceIdContext
import org.slf4j.Logger
import org.slf4j.LoggerFactory
import org.springframework.beans.factory.annotation.Value
import org.springframework.stereotype.Component
import java.util.concurrent.CompletableFuture
import java.util.concurrent.ExecutionException
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.function.Supplier

// 태그 매칭과 상품 벡터 매칭을 병렬로 호출하고, 실패/타임아웃이면 fallback 값으로 채워 반환
@Component
class SearchMatcher(
    private val featureMatcher: FeatureMatcher,
    private val productMatcher: ProductMatcher,
    @Value("\${search.parallel-timeout-ms:3000}") private val timeoutMs: Long = 3000,
) {
    private val log: Logger = LoggerFactory.getLogger(javaClass)

    // 외부 호출(임베딩/Qdrant) 대기 중 OS 스레드를 붙잡지 않게 가상 스레드 — 고정 풀이 장애 시 바닥나던 문제
    private val executor = Executors.newVirtualThreadPerTaskExecutor()

    fun match(text: String, parsedJson: ProductJson): SearchMatch {

        // 검색어 어절 태그 매칭과 visualQuery 벡터 검색 (병렬 실행)
        val featureFuture = CompletableFuture.supplyAsync(
            TraceIdContext.wrap(Supplier { featureMatcher.match(FeatureMatcher.ngrams(text)) }),
            executor
        ) // return : mappings, processedFeatures, tagScore
        val productFuture = CompletableFuture.supplyAsync(
            TraceIdContext.wrap(Supplier { productMatcher.match(parsedJson.visualQuery, parsedJson.category, parsedJson.clothType) }),
            executor
        ) // return : productId, score, features

        // TODO : 데드라인 어디론가 빼기
        val deadline = System.currentTimeMillis() + timeoutMs

        // 모델 호출 실패 시 fallback: 태그 없이 벡터 후보만 (LLM 키워드를 태그로 쓰면 목록 밖 태그가 들어감)
        val featureMatched = await(featureFuture, deadline, "태그 벡터 매칭") ?: ProductFeatures()
        val productMatched = await(productFuture, deadline, "상품 벡터 매칭").orEmpty() // List<VectorHit>

        return SearchMatch(featureMatched, productMatched)
    }

    // 실패/타임아웃이면 null — 호출부에서 fallback
    private fun <T> await(future: CompletableFuture<T>, deadline: Long, step: String): T? =
        try {
            future.get(maxOf(0, deadline - System.currentTimeMillis()), TimeUnit.MILLISECONDS)
        } catch (e: Exception) {
            future.cancel(true)
            log.warn("[검색] {} 실패, fallback 진행 : {}", step, (e as? ExecutionException)?.cause ?: e)
            null
        }
}
