// [#23] feat : 문의 접수 로직과 접수 번호 발급 - 에러 타입 추가

package com.mallink.mallinkbe.support.error

import org.springframework.boot.logging.LogLevel
import org.springframework.http.HttpStatus

enum class ErrorType(val status: HttpStatus, val code: ErrorCode, val message: String, val logLevel: LogLevel) {
    DEFAULT_ERROR(HttpStatus.INTERNAL_SERVER_ERROR, ErrorCode.E500, "알 수 없는 오류가 발생했습니다. 잠시 후 다시 시도해주세요.", LogLevel.ERROR),
    INVALID_REQUEST(HttpStatus.BAD_REQUEST, ErrorCode.E400, "요청이 올바르지 않습니다.", LogLevel.INFO),
    NOT_FOUND_DATA(HttpStatus.BAD_REQUEST, ErrorCode.E401, "해당 데이터를 찾을 수 없습니다.", LogLevel.ERROR),

    // 주문
    ORDER_ALREADY_PAID(HttpStatus.BAD_REQUEST, ErrorCode.E1000, "이미 결제가 완료된 주문입니다.", LogLevel.INFO),

    // 결제
    PAYMENT_INVALID_STATE(HttpStatus.BAD_REQUEST, ErrorCode.E2000, "결제 상태가 유효하지 않습니다.", LogLevel.INFO),
    PAYMENT_AMOUNT_MISMATCH(HttpStatus.BAD_REQUEST, ErrorCode.E2001, "결제 금액이 일치하지 않습니다.", LogLevel.INFO),
    PAYMENT_INVALID_AMOUNT(HttpStatus.BAD_REQUEST, ErrorCode.E2002, "결제 금액이 0보다 작을 수 없습니다.", LogLevel.INFO),

    // 상품
    PRODUCT_MISMATCH_IN_ORDER(HttpStatus.BAD_REQUEST, ErrorCode.E3000, "요청한 상품 정보와 일치하지 않습니다.", LogLevel.INFO),
    SEARCH_UNAVAILABLE(HttpStatus.SERVICE_UNAVAILABLE, ErrorCode.E3001, "검색이 일시적으로 원활하지 않습니다. 잠시 후 다시 시도해주세요.", LogLevel.WARN),

    // 쿠폰
    COUPON_NOT_FOUND_OR_EXPIRED(HttpStatus.BAD_REQUEST, ErrorCode.E4000, "쿠폰을 찾을 수 없거나 만료되었습니다.", LogLevel.INFO),
    COUPON_ALREADY_DOWNLOADED(HttpStatus.BAD_REQUEST, ErrorCode.E4001, "이미 다운로드한 쿠폰입니다.", LogLevel.INFO),

    // 소유 쿠폰
    OWNED_COUPON_INVALID(HttpStatus.BAD_REQUEST, ErrorCode.E5000, "사용할 수 없는 쿠폰입니다.", LogLevel.INFO),

    // 포인트
    POINT_EXCEEDS_BALANCE(HttpStatus.BAD_REQUEST, ErrorCode.E6000, "보유 포인트를 초과하여 사용할 수 없습니다.", LogLevel.INFO),

    // 리뷰
    REVIEW_HAS_NOT_ORDER(HttpStatus.BAD_REQUEST, ErrorCode.E7000, "리뷰 작성 가능한 주문이 없습니다.", LogLevel.INFO),
    REVIEW_ALREADY_REVIEWED(HttpStatus.BAD_REQUEST, ErrorCode.E7001, "이미 리뷰를 작성한 상품입니다.", LogLevel.INFO),
    REVIEW_UPDATE_EXPIRED(HttpStatus.BAD_REQUEST, ErrorCode.E7002, "리뷰를 수정 기간이 만료 되었습니다.", LogLevel.INFO),

    // 문의
    INQUIRY_INVALID_EMAIL(HttpStatus.BAD_REQUEST, ErrorCode.E9000, "답변받으실 이메일 주소를 올바르게 입력해주세요.", LogLevel.INFO),
    INQUIRY_EMPTY_CONTENT(HttpStatus.BAD_REQUEST, ErrorCode.E9001, "문의 내용을 입력해주세요.", LogLevel.INFO),
    INQUIRY_CONTENT_TOO_LONG(HttpStatus.BAD_REQUEST, ErrorCode.E9002, "문의 내용은 2000자를 넘을 수 없습니다.", LogLevel.INFO),
    INQUIRY_PRODUCT_INFO_REQUIRED(HttpStatus.BAD_REQUEST, ErrorCode.E9003, "상품·주문 문의는 브랜드명과 상품 링크가 필요합니다.", LogLevel.INFO),
    INQUIRY_INVALID_PRODUCT_URL(HttpStatus.BAD_REQUEST, ErrorCode.E9004, "상품 링크는 http:// 또는 https:// 로 시작해야 합니다.", LogLevel.INFO),
    INQUIRY_BRAND_NAME_TOO_LONG(HttpStatus.BAD_REQUEST, ErrorCode.E9006, "브랜드명은 100자를 넘을 수 없습니다.", LogLevel.INFO),
    INQUIRY_PRODUCT_URL_TOO_LONG(HttpStatus.BAD_REQUEST, ErrorCode.E9007, "상품 링크는 500자를 넘을 수 없습니다.", LogLevel.INFO),

    // 인증
    KAKAO_LOGIN_FAILED(HttpStatus.UNAUTHORIZED, ErrorCode.E8000, "카카오 로그인에 실패했습니다.", LogLevel.WARN),
    INVALID_ACCESS_TOKEN(HttpStatus.UNAUTHORIZED, ErrorCode.E8001, "유효하지 않은 access 토큰입니다.", LogLevel.INFO),
    INVALID_REFRESH_TOKEN(HttpStatus.UNAUTHORIZED, ErrorCode.E8002, "유효하지 않은 refresh 토큰입니다.", LogLevel.INFO),
    REFRESH_TOKEN_REUSED(HttpStatus.UNAUTHORIZED, ErrorCode.E8003, "재사용된 refresh 토큰이 감지되어 모든 세션이 종료되었습니다.", LogLevel.WARN),
    ACCESS_DENIED(HttpStatus.FORBIDDEN, ErrorCode.E8004, "접근 권한이 없습니다.", LogLevel.WARN),
    KAKAO_UNLINK_FAILED(HttpStatus.BAD_GATEWAY, ErrorCode.E8005, "카카오 계정 연결 끊기에 실패했습니다.", LogLevel.WARN),
}
