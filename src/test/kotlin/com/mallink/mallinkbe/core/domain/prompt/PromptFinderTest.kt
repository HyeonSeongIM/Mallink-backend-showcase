package com.mallink.mallinkbe.core.domain.prompt

import com.mallink.mallinkbe.core.domain.product.ProductMapper
import com.mallink.mallinkbe.core.api.v1.response.ProductInfo
import com.mallink.mallinkbe.storage.db.core.ProductEntity
import com.mallink.mallinkbe.storage.db.core.ProductPromptEntity
import com.mallink.mallinkbe.storage.db.core.ProductPromptRepository
import com.mallink.mallinkbe.storage.db.core.ProductRepository
import com.mallink.mallinkbe.storage.db.core.PromptEntity
import com.mallink.mallinkbe.storage.db.core.PromptRepository
import com.mallink.mallinkbe.storage.db.core.enum.Category
import com.mallink.mallinkbe.storage.db.core.enum.ClothType
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import org.mockito.BDDMockito.given
import org.mockito.Mock
import org.mockito.junit.jupiter.MockitoExtension
import org.mockito.kotlin.any
import kotlin.test.assertEquals

@ExtendWith(MockitoExtension::class)
class PromptFinderTest {

    @Mock
    lateinit var promptRepository: PromptRepository

    @Mock
    lateinit var productPromptRepository: ProductPromptRepository

    @Mock
    lateinit var productRepository: ProductRepository

    @Mock
    lateinit var productMapper: ProductMapper

    @Test
    fun `한 프롬프트에 매칭된 상품이 3개를 초과하면 3개까지만 반환한다`() {
        val finder = PromptFinder(promptRepository, productPromptRepository, productRepository, productMapper)

        val prompt = PromptEntity(prompt = "행궁동에서 이쁜 여자들이 입는 치마").apply { id = 1L }
        val products = (1L..4L).map { productId ->
            ProductEntity(
                mallId = 1L,
                price = 29000L,
                name = "상품 $productId",
                imageUrl = "products/$productId.jpg",
                productLink = "https://www.musinsa.com/products/$productId",
                category = Category.BOTTOM,
                clothType = ClothType.LONG_SKIRT,
            ).apply { id = productId }
        }
        val productPrompts = products.map { ProductPromptEntity(productId = it.id, promptId = prompt.id) }
        val productInfo = ProductInfo(
            productId = 0L,
            mallId = 1L,
            productPrice = 29000L,
            productName = "상품",
            productImage = "https://cdn.example.com/products/1.jpg",
            productCategory = Category.BOTTOM.name,
            productClothType = ClothType.LONG_SKIRT.name,
        )

        given(promptRepository.findTop20ByOrderByCreatedAtDesc()).willReturn(listOf(prompt))
        given(productPromptRepository.findByPromptIdIn(listOf(prompt.id))).willReturn(productPrompts)
        given(productRepository.findAllById(listOf(1L, 2L, 3L, 4L))).willReturn(products)
        given(productMapper.toProductInfo(any())).willReturn(productInfo)

        val result = finder.findRecentPromptProducts()

        assertEquals(1, result.size)
        assertEquals(3, result[0].products.size)
    }
}
