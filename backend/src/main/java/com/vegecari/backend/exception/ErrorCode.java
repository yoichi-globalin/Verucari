package com.vegecari.backend.exception;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;

/**
 * 오류 종류 = HTTP 상태 + 화면에 그대로 보여 줄 일본어 메시지.
 * 이름은 frontend/README.md 계약에 나온 것을 따른다. 필요한 것은 각자 기능별로 추가한다.
 */
@Getter
@RequiredArgsConstructor
public enum ErrorCode {

    // 공통
    INVALID_INPUT(HttpStatus.BAD_REQUEST, "入力内容を確認してください。"),
    UNAUTHORIZED(HttpStatus.UNAUTHORIZED, "ログインしてください。"),
    FORBIDDEN(HttpStatus.FORBIDDEN, "権限がありません。"),
    NOT_FOUND(HttpStatus.NOT_FOUND, "お探しの情報が見つかりません。"),
    METHOD_NOT_ALLOWED(HttpStatus.METHOD_NOT_ALLOWED, "許可されていないリクエストです。"),
    INTERNAL_ERROR(HttpStatus.INTERNAL_SERVER_ERROR, "サーバーでエラーが発生しました。しばらくしてから再度お試しください。"),

    // 인증 · 회원
    AUTH_INVALID_CREDENTIALS(HttpStatus.UNAUTHORIZED, "メールアドレスまたはパスワードが正しくありません。"),
    MEMBER_EMAIL_DUPLICATED(HttpStatus.CONFLICT, "このメールアドレスはすでに登録されています。"),

    // 장바구니
    CART_OUT_OF_STOCK(
            HttpStatus.CONFLICT,
            "商品の在庫が不足しています。"
    ),

    CART_PRODUCT_UNAVAILABLE(
            HttpStatus.CONFLICT,
            "現在、この商品はカートに追加できません。"
    ),
    // 주문
    ORDER_OUT_OF_STOCK(HttpStatus.CONFLICT, "在庫が不足しています。"), // 상품명 · 남은 수량은 message를 직접 넣어서 던진다
    ORDER_NOT_CANCELABLE(HttpStatus.CONFLICT, "発送準備に入った注文はキャンセルできません。"),
    ORDER_STATUS_CONFLICT(HttpStatus.CONFLICT, "注文の状態を変更できません。"),

    // 리뷰
    REVIEW_NOT_ALLOWED(HttpStatus.FORBIDDEN, "取引完了した注文のみレビューを書けます。"),
    REVIEW_ALREADY_EXISTS(HttpStatus.CONFLICT, "この商品のレビューはすでに投稿済みです。");

    private final HttpStatus status;
    private final String message;
}
