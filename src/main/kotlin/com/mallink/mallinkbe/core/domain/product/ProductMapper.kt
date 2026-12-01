package com.mallink.mallinkbe.core.domain.product

import com.mallink.mallinkbe.core.api.v1.response.AdProductResponse
import com.mallink.mallinkbe.core.api.v1.response.ProductDetailInfo
import com.mallink.mallinkbe.core.api.v1.response.ProductInfo
import com.mallink.mallinkbe.storage.db.core.AdProductEntity
import com.mallink.mallinkbe.storage.db.core.MallRepository
import com.mallink.mallinkbe.storage.db.core.ProductEntity
import com.mallink.mallinkbe.support.error.CoreException
import com.mallink.mallinkbe.support.error.ErrorType
import org.springframework.stereotype.Component

@Component
class ProductMapper (
    private val imageHandler: ImageHandler,
    private val mallRepository: MallRepository,
){
    // [#12] feat : 이미지 URL 생성
    fun toProductInfo(product: ProductEntity): ProductInfo {
        return ProductInfo(
            productId = product.id,
            mallId = product.mallId,
            productPrice = product.price,
            productName = product.name,
            productImage = imageHandler.resolve(product.imageUrl),
            productCategory = product.category.name,
            productClothType = product.clothType.name,
        )
    }

    // 상품 상세 조회용 : 쇼핑몰 링크 + 상품 링크 포함
    fun toProductDetailInfo(product: ProductEntity): ProductDetailInfo {
        val mall = mallRepository.findById(product.mallId).orElseThrow { CoreException(ErrorType.NOT_FOUND_DATA) }

        return ProductDetailInfo(
            productId = product.id,
            mallId = product.mallId,
            mallLink = mall.link,
            productLink = product.productLink,
            productPrice = product.price,
            productName = product.name,
            productImage = imageHandler.resolve(product.imageUrl),
            productCategory = product.category.name,
            productClothType = product.clothType.name,
        )
    }

    // 광고 상품 : 광고 메타데이터(prompt)와 참조 상품 정보를 조인
    fun toAdProduct(adProduct: AdProductEntity, product: ProductEntity): AdProductResponse {
        return AdProductResponse(
            productId = product.id,
            prompt = adProduct.prompt,
            mallId = product.mallId,
            productName = product.name,
            productPrice = product.price,
            productImage = imageHandler.resolve(product.imageUrl),
            productLink = product.productLink,
            productCategory = product.category.name,
            productClothType = product.clothType.name,
        )
    }
}