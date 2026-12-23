package com.vegecari.backend.service;

import com.vegecari.backend.domain.Member;
import com.vegecari.backend.domain.OrderItem;
import com.vegecari.backend.domain.enums.OrderStatus;
import com.vegecari.backend.dto.member.MyPageResponseDto;
import com.vegecari.backend.exception.BusinessException;
import com.vegecari.backend.exception.ErrorCode;
import com.vegecari.backend.repository.MemberRepository;
import com.vegecari.backend.repository.OrderItemRepository;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.ZoneId;
import java.util.List;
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
    private final OrderItemRepository orderItemRepository;

    public MyPageResponseDto getMyPage(Long memberId) {
        // 로그인한 회원 정보가 있는지 확인
        if (memberId == null) {
            throw new BusinessException(ErrorCode.UNAUTHORIZED);
        }

        // 로그인은 되어 있는데 회원이 DB에 없으면(탈퇴 등) 다시 로그인하도록 401
        Member member = memberRepository.findById(memberId)
                .orElseThrow(() -> new BusinessException(ErrorCode.UNAUTHORIZED));

        // 취소하지 않은 내 주문 상품 전부 (주문 정보 포함)
        List<OrderItem> items =
                orderItemRepository.findAllByOrder_Member_IdAndOrder_StatusNot(memberId, EXCLUDED_STATUS);

        // 이번 달 범위: 이번 달 1일 0시(JST) 이상 ~ 다음 달 1일 0시(JST) 미만
        YearMonth thisMonth = YearMonth.now(JST);
        LocalDateTime start = toServerTime(thisMonth);
        LocalDateTime end = toServerTime(thisMonth.plusMonths(1));

        // 그중 이번 달에 주문한 것만
        List<OrderItem> monthItems = items.stream()
                .filter(item -> isBetween(item.getOrder().getCreatedAt(), start, end))
                .toList();

        // 이번 달 주문 수: 주문 상품들이 속한 주문을 겹치지 않게 센다 (농가별로 나뉜 주문은 각각 1건)
        long monthOrderCount = monthItems.stream()
                .map(item -> item.getOrder().getId())
                .distinct()
                .count();

        return MyPageResponseDto.builder()
                .name(member.getName())
                .email(member.getEmail())
                .role(member.getRole())
                .totalRescuedGram(sumGram(items))
                .monthRescuedGram(sumGram(monthItems))
                .monthOrderCount(Math.toIntExact(monthOrderCount)) // long → int (넘치면 오류로 알려 줌)
                .build();
    }

    /** 구한 채소 (그램) = Σ(무게 × 수량). 합계가 커질 수 있어 long으로 계산한다. */
    private long sumGram(List<OrderItem> items) {
        return items.stream()
                .mapToLong(item -> (long) item.getWeightGram() * item.getQuantity())
                .sum();
    }

    /** time이 start 이상 end 미만인지 */
    private boolean isBetween(LocalDateTime time, LocalDateTime start, LocalDateTime end) {
        return !time.isBefore(start) && time.isBefore(end);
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
