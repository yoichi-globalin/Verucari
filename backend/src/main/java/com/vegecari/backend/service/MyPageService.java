package com.vegecari.backend.service;

import com.vegecari.backend.domain.Member;
import com.vegecari.backend.domain.enums.OrderStatus;
import com.vegecari.backend.dto.member.MyPageResponseDto;
import com.vegecari.backend.exception.BusinessException;
import com.vegecari.backend.exception.ErrorCode;
import com.vegecari.backend.repository.MemberRepository;
import com.vegecari.backend.repository.OrderItemRepository;
import com.vegecari.backend.repository.OrderRepository;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.ZoneId;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** 화면 09 마이페이지. 회원 정보와 "구한 채소" 집계를 모아서 돌려준다. */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true) // 조회만 하므로 읽기 전용
public class MyPageService {

    /** "이번 달"을 정하는 기준 시간대 (일본 시간) */
    private static final ZoneId JST = ZoneId.of("Asia/Tokyo");

    /** 구한 채소에서 빼는 주문 상태. 취소한 주문만 뺀다. */
    private static final OrderStatus EXCLUDED_STATUS = OrderStatus.CANCELED;

    private final MemberRepository memberRepository;
    private final OrderRepository orderRepository;
    private final OrderItemRepository orderItemRepository;

    public MyPageResponseDto getMyPage(Long memberId) {
        Member member = memberRepository.findById(memberId)
                .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND));

        // 이번 달 범위: 이번 달 1일 0시(JST) 이상 ~ 다음 달 1일 0시(JST) 미만
        YearMonth thisMonth = YearMonth.now(JST);
        LocalDateTime start = toServerTime(thisMonth);
        LocalDateTime end = toServerTime(thisMonth.plusMonths(1));

        long totalRescuedGram = orderItemRepository.sumRescuedGram(memberId, EXCLUDED_STATUS);
        long monthRescuedGram = orderItemRepository.sumRescuedGramBetween(memberId, EXCLUDED_STATUS, start, end);
        long monthOrderCount = orderRepository.countOrdersBetween(memberId, EXCLUDED_STATUS, start, end);

        return MyPageResponseDto.builder()
                .name(member.getName())
                .email(member.getEmail())
                .role(member.getRole())
                .totalRescuedGram(totalRescuedGram)
                .monthRescuedGram(monthRescuedGram)
                .monthOrderCount(Math.toIntExact(monthOrderCount)) // long → int (넘치면 오류로 알려 줌)
                .build();
    }

    /**
     * 그 달 1일 0시(JST)를 서버 시간대의 시각으로 바꾼다.
     * createdAt은 서버 시간대로 저장되므로, 서버가 일본 시간이 아니어도 범위가 어긋나지 않게 맞춘다.
     */
    private LocalDateTime toServerTime(YearMonth month) {
        return month.atDay(1).atStartOfDay(JST)
                .withZoneSameInstant(ZoneId.systemDefault())
                .toLocalDateTime();
    }
}
