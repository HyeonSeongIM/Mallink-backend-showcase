package com.mallink.mallinkbe.core.api.v1.response

import java.time.LocalDateTime

/**
 * GET /api/v1/product/sitemap — one row per catalog product, just enough for the
 * frontend to build `sitemap.xml` (`<loc>` from the id, `<lastmod>` from
 * `updatedAt`). No name/image/price so the payload stays small.
 */
data class ProductSitemapEntry(
    val productId: Long,
    val updatedAt: LocalDateTime,
)
