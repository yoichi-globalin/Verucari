package com.vegecari.backend.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;

/**
 * JPA Auditing 켜기 (BaseTimeEntity의 createdAt · updatedAt 자동 기록).
 * 메인 클래스가 아니라 여기 두는 이유: @WebMvcTest 같은 슬라이스 테스트에서 JPA 없이도 뜨게 하려고.
 */
@Configuration
@EnableJpaAuditing
public class JpaConfig {
}
