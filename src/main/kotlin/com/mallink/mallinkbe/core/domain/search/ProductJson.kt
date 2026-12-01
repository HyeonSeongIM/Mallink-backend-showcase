package com.mallink.mallinkbe.core.domain.search

import com.fasterxml.jackson.annotation.JsonIgnore
import com.fasterxml.jackson.annotation.JsonProperty
import com.mallink.mallinkbe.storage.db.core.enum.Category
import com.mallink.mallinkbe.storage.db.core.enum.ClothType

data class ProductJson (
    val category : Category?,
    val clothType : ClothType?,
    @JsonProperty("features") val rawFeatures : List<String> = emptyList(), // LLM 출력 키는 features 그대로
    val visualQuery : String? = null, // [#42] CLIP 검색용 짧은 영어 시각 문구
    @JsonIgnore val parseFailed : Boolean = false, // LLM 호출/파싱 실패로 fallback — LLM 출력으로는 못 켬, 검색 로그 고장 지표용
)