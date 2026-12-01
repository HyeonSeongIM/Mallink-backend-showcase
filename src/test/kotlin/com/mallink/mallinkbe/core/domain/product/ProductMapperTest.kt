package com.mallink.mallinkbe.core.domain.product

import com.mallink.mallinkbe.storage.db.core.AdProductEntity
import com.mallink.mallinkbe.storage.db.core.MallEntity
import com.mallink.mallinkbe.storage.db.core.MallRepository
import com.mallink.mallinkbe.storage.db.core.ProductEntity
import com.mallink.mallinkbe.storage.db.core.enum.Category
import com.mallink.mallinkbe.storage.db.core.enum.ClothType
import com.mallink.mallinkbe.support.error.CoreException
import org.junit.jupiter.api.Test
import org.mockito.BDDMockito.given
import org.mockito.Mockito.mock
import java.util.Optional
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class ProductMapperTest {

    private val imageHandler = ImageHandler("https://cdn.example.com")
    private val mallRepository = mock(MallRepository::class.java)
    private val productMapper = ProductMapper(imageHandler, mallRepository)

    @Test
    fun `Product 엔티티를 ProductInfo로 변환하며 이미지 URL은 ImageHandler로 resolve 한다`() {
        val product = ProductEntity(
            mallId = 1L,
            price = 29000L,
            name = "페미닌 롱 스커트",
            imageUrl = "products/1.jpg",
            productLink = "https://www.musinsa.com/products/1",
            category = Category.BOTTOM,
            clothType = ClothType.LONG_SKIRT,
        )

        val productInfo = productMapper.toProductInfo(product)

        assertEquals(product.id, productInfo.productId)
        assertEquals(product.mallId, productInfo.mallId)
        assertEquals(product.price, productInfo.productPrice)
        assertEquals(product.name, productInfo.productName)
        assertEquals("https://cdn.example.com/products/1.jpg", productInfo.productImage)
        assertEquals(Category.BOTTOM.name, productInfo.productCategory)
        assertEquals(ClothType.LONG_SKIRT.name, productInfo.productClothType)
    }

    @Test
    fun `Product 엔티티를 ProductDetailInfo로 변환하며 쇼핑몰 링크와 상품 링크를 모두 포함한다`() {
        val product = ProductEntity(
            mallId = 1L,
            price = 29000L,
            name = "페미닌 롱 스커트",
            imageUrl = "products/1.jpg",
            productLink = "https://www.musinsa.com/products/1",
            category = Category.BOTTOM,
            clothType = ClothType.LONG_SKIRT,
        )
        val mall = MallEntity(name = "무신사", link = "https://www.musinsa.com")
        given(mallRepository.findById(1L)).willReturn(Optional.of(mall))

        val productDetailInfo = productMapper.toProductDetailInfo(product)

        assertEquals(product.id, productDetailInfo.productId)
        assertEquals(product.mallId, productDetailInfo.mallId)
        assertEquals("https://www.musinsa.com", productDetailInfo.mallLink)
        assertEquals("https://www.musinsa.com/products/1", productDetailInfo.productLink)
        assertEquals(product.price, productDetailInfo.productPrice)
        assertEquals(product.name, productDetailInfo.productName)
        assertEquals("https://cdn.example.com/products/1.jpg", productDetailInfo.productImage)
        assertEquals(Category.BOTTOM.name, productDetailInfo.productCategory)
        assertEquals(ClothType.LONG_SKIRT.name, productDetailInfo.productClothType)
    }

    @Test
    fun `AdProduct 엔티티를 참조 상품과 조인해 AdProductResponse로 변환한다`() {
        val product = ProductEntity(
            mallId = 1L,
            price = 29000L,
            name = "페미닌 롱 스커트",
            imageUrl = "products/1.jpg",
            productLink = "https://www.musinsa.com/products/1",
            category = Category.BOTTOM,
            clothType = ClothType.LONG_SKIRT,
        ).apply { id = 1L }
        val adProduct = AdProductEntity(productId = product.id, prompt = "행궁동에서 이쁜 여자들이 입는 치마")

        val response = productMapper.toAdProduct(adProduct, product)

        assertEquals(product.id, response.productId)
        assertEquals("행궁동에서 이쁜 여자들이 입는 치마", response.prompt)
        assertEquals(product.mallId, response.mallId)
        assertEquals(product.name, response.productName)
        assertEquals(product.price, response.productPrice)
        assertEquals("https://cdn.example.com/products/1.jpg", response.productImage)
        assertEquals(product.productLink, response.productLink)
        assertEquals(Category.BOTTOM.name, response.productCategory)
        assertEquals(ClothType.LONG_SKIRT.name, response.productClothType)
    }

    @Test
    fun `상품 상세 조회 시 mallId에 해당하는 쇼핑몰이 없으면 NOT_FOUND_DATA 예외를 던진다`() {
        val product = ProductEntity(
            mallId = 999L,
            price = 29000L,
            name = "페미닌 롱 스커트",
            imageUrl = "products/1.jpg",
            productLink = "https://www.musinsa.com/products/1",
            category = Category.BOTTOM,
            clothType = ClothType.LONG_SKIRT,
        )
        given(mallRepository.findById(999L)).willReturn(Optional.empty())

        assertFailsWith<CoreException> { productMapper.toProductDetailInfo(product) }
    }
}
