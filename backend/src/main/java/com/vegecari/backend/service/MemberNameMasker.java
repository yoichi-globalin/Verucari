package com.vegecari.backend.service;

/**
 * 공용: 화면에 보여 줄 회원 이름 일부 가리기
 * 사용하는 곳: 판매 농가 리뷰 목록(화면 05), 마이페이지 리뷰, 판매자 주문의 buyerName(화면 13)
 *
 * 규칙 (이름 글자 수가 드러나지 않게 ＊는 항상 3개)
 * - 성과 이름 사이에 공백이 있으면 성은 그대로, 이름은 ＊＊＊  (山田 太郎 → 山田 ＊＊＊)
 * - 공백이 없으면 첫 글자만 그대로, 뒤에 ＊＊＊           (山田太郎 → 山＊＊＊)
 * - 한 글자면 ＊＊＊, 비어 있으면 빈 문자열
 */
public final class MemberNameMasker {

    private static final String MASK = "＊＊＊"; // 전각 별표 3개 고정 (일본어 화면에 맞춤)
    private static final String BUYER_PREFIX = "購入者"; // 화면 설계: 「購入者 〇〇」
    private static final char FULL_WIDTH_SPACE = '\u3000'; // 전각 공백(　)

    private MemberNameMasker() {
        // 객체를 만들지 않고 MemberNameMasker.mask(...)처럼 바로 쓰는 클래스
    }

    /** 이름 일부를 ＊＊＊로 가린다 */
    public static String mask(String name) {
        if (name == null || name.isBlank()) {
            return "";
        }

        String trimmed = name.strip();
        int spaceIndex = indexOfSpace(trimmed);

        // 공백이 있으면 성(공백 앞)만 남긴다
        if (spaceIndex > 0) {
            return trimmed.substring(0, spaceIndex) + " " + MASK;
        }

        // 공백이 없으면 첫 글자만 남긴다 (한 글자면 전부 가림)
        if (trimmed.codePointCount(0, trimmed.length()) == 1) {
            return MASK;
        }
        int firstCharEnd = trimmed.offsetByCodePoints(0, 1); // 특수 한자(𠮷 등)도 1글자로 자름
        return trimmed.substring(0, firstCharEnd) + MASK;
    }

    /** 구매자 표시용 이름: 「購入者 山田 ＊＊＊」. 이름이 비어 있으면 「購入者」만 */
    public static String buyerName(String name) {
        String masked = mask(name);
        return masked.isEmpty() ? BUYER_PREFIX : BUYER_PREFIX + " " + masked;
    }

    /** 반각 공백 또는 전각 공백 중 먼저 나오는 위치. 없으면 -1 */
    private static int indexOfSpace(String text) {
        int halfWidth = text.indexOf(' ');
        int fullWidth = text.indexOf(FULL_WIDTH_SPACE);
        if (halfWidth < 0) {
            return fullWidth;
        }
        if (fullWidth < 0) {
            return halfWidth;
        }
        return Math.min(halfWidth, fullWidth);
    }
}
