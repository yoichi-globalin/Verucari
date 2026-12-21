package com.vegecari.backend.domain;

import com.vegecari.backend.domain.enums.Role;

import com.vegecari.backend.dto.MemberSignUpRequest;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;

import lombok.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.Collection;
import java.util.List;
import java.util.Set;

import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/** 회원 (구매자 · 판매자 · 관리자). 판매자만 farmName · activityArea를 쓴다. */
@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Member extends BaseTimeEntity implements UserDetails {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(updatable = false)
    private Long id;

    @Column(nullable = false, unique = true)
    private String email; // 로그인 ID

    @Column(nullable = false)
    private String password; // BCrypt

    @Column(nullable = false, length = 50)
    private String name;

    @Column(nullable = false, length = 20)
    private String phone;

    @Column(nullable = false)
    private String address; // 都道府県 · 市区町村

    @Column(nullable = false)
    private String addressDetail; // 番地 · 建物

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR) // DB enum 타입이 아니라 VARCHAR(20)으로 (ERD 기준)
    @Column(nullable = false, length = 20)
    private Role role;

    @Column(length = 100)
    private String farmName; // 판매자만, null 가능

    @Column(length = 100)
    private String activityArea; // 판매자만, null 가능

    @Builder
    private Member(String email, String password, String name, String phone, String address,
                   String addressDetail, Role role, String farmName, String activityArea) {
        this.email = email;
        this.password = password;
        this.name = name;
        this.phone = phone;
        this.address = address;
        this.addressDetail = addressDetail;
        this.role = role;
        this.farmName = farmName;
        this.activityArea = activityArea;
    }
    // dto로 Member 만들기
    public Member(MemberSignUpRequest request){
        this.email = request.getEmail();
        this.password = request.getPassword();
        this.name = request.getName();
        this.phone = request.getPhone();
        this.address = request.getAddress();
        this.addressDetail = request.getAddressDetail();
        this.role = request.getRole();
        this.farmName = request.getFarmName();
        this.activityArea = request.getActivityArea();
    }


    // UserDetails 구현
    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        // 해당 유저의 권한을 반환
        return Set.of(new SimpleGrantedAuthority("ROLE_"+this.role));

    }

    @Override
    public String getUsername() {
        return this.getEmail(); // 여기는 id 반환임
    }

    // Future Work: 계정 만료 기간 설정
    @Override
    public boolean isAccountNonExpired() {
        return true;
    }

    @Override
    public boolean isAccountNonLocked() {
        return true;
    }

    @Override
    public boolean isCredentialsNonExpired() {
        return true;
    }

    @Override
    public boolean isEnabled() {
        return true;
    }
}
