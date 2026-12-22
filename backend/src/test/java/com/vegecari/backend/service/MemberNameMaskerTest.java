package com.vegecari.backend.service;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** MemberNameMasker 단위 테스트 (Spring 없이 바로 실행) */
class MemberNameMaskerTest {

    @Test
    @DisplayName("성과 이름 사이에 공백이 있으면 이름을 ＊＊＊로 가린다")
    void maskGivenNameWhenSpaceExists() {
        assertThat(MemberNameMasker.mask("山田 太郎")).isEqualTo("山田 ＊＊＊");
        assertThat(MemberNameMasker.mask("佐藤\u3000花子")).isEqualTo("佐藤 ＊＊＊"); // 전각 공백
        assertThat(MemberNameMasker.mask("  山田  太郎  ")).isEqualTo("山田 ＊＊＊"); // 앞뒤 · 여러 공백
    }

    @Test
    @DisplayName("이름 글자 수와 상관없이 ＊는 항상 3개")
    void maskCountIsFixed() {
        assertThat(MemberNameMasker.mask("山田 太")).isEqualTo("山田 ＊＊＊");
        assertThat(MemberNameMasker.mask("山田 太郎次郎")).isEqualTo("山田 ＊＊＊");
    }

    @Test
    @DisplayName("공백이 없으면 첫 글자만 남기고 가린다")
    void maskAfterFirstCharWhenNoSpace() {
        assertThat(MemberNameMasker.mask("山田太郎")).isEqualTo("山＊＊＊");
        assertThat(MemberNameMasker.mask("𠮷田")).isEqualTo("𠮷＊＊＊"); // 특수 한자도 1글자
    }

    @Test
    @DisplayName("한 글자면 전부 가린다")
    void maskSingleChar() {
        assertThat(MemberNameMasker.mask("山")).isEqualTo("＊＊＊");
    }

    @Test
    @DisplayName("비어 있거나 null이면 빈 문자열")
    void emptyWhenNullOrBlank() {
        assertThat(MemberNameMasker.mask(null)).isEmpty();
        assertThat(MemberNameMasker.mask("  ")).isEmpty();
    }

    @Test
    @DisplayName("구매자 표시용 이름은 앞에 購入者를 붙인다")
    void buyerName() {
        assertThat(MemberNameMasker.buyerName("山田 太郎")).isEqualTo("購入者 山田 ＊＊＊");
        assertThat(MemberNameMasker.buyerName(null)).isEqualTo("購入者");
    }
}
