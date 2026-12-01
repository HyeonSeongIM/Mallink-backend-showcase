package com.mallink.mallinkbe.support

data class Page<T>(
    val content: List<T>,
    val hasNext: Boolean,
) {
    // [#23] feat : 소환된 페이지의 내용을 원래 틀에 갖다 넣음
    fun <R> map(transform: (T) -> R): Page<R> = Page(content.map(transform), hasNext)
}
