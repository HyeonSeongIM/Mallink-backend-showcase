package com.mallink.mallinkbe.support

import okhttp3.MediaType
import okhttp3.MediaType.Companion.toMediaType

// 외부 HTTP 호출 공통값
object HttpValues {
    val JSON: MediaType = "application/json; charset=utf-8".toMediaType()
}
