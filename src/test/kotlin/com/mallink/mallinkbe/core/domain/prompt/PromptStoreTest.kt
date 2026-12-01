package com.mallink.mallinkbe.core.domain.prompt

import com.mallink.mallinkbe.storage.db.core.ProductPromptRepository
import com.mallink.mallinkbe.storage.db.core.PromptRepository
import org.junit.jupiter.api.Test
import org.mockito.kotlin.any
import org.mockito.kotlin.doThrow
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest
import org.springframework.context.annotation.Import
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean
import org.springframework.transaction.annotation.Propagation
import org.springframework.transaction.annotation.Transactional
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

// 테스트 자체 트랜잭션을 끄고(NOT_SUPPORTED) PromptStore.save 의 트랜잭션 경계만 검증한다
@DataJpaTest
@Import(PromptStore::class)
@Transactional(propagation = Propagation.NOT_SUPPORTED)
class PromptStoreTest {

    @Autowired
    lateinit var promptStore: PromptStore

    @Autowired
    lateinit var promptRepository: PromptRepository

    @MockitoSpyBean
    lateinit var productPromptRepository: ProductPromptRepository

    @Test
    fun `상품 연결 저장이 실패하면 프롬프트 저장도 롤백된다`() {
        doThrow(IllegalStateException("연결 저장 실패"))
            .`when`(productPromptRepository).saveAll(any<List<com.mallink.mallinkbe.storage.db.core.ProductPromptEntity>>())

        assertFailsWith<IllegalStateException> { promptStore.save("치마", listOf(1L, 2L)) }

        assertEquals(0, promptRepository.count())
    }
}
