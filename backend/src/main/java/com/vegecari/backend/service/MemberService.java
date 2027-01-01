package com.vegecari.backend.service;

import com.vegecari.backend.domain.Member;
import com.vegecari.backend.dto.MemberSignUpRequest;
import com.vegecari.backend.dto.MemberSignUpResponse;
import com.vegecari.backend.repository.MemberRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.Optional;

@Service
@RequiredArgsConstructor
public class MemberService {
    private final MemberRepository memberRepository;
    private final PasswordEncoder passwordEncoder;

    public MemberSignUpResponse saveUser(MemberSignUpRequest dto){
        if (memberRepository.existsByEmail(dto.getEmail())){
            throw new IllegalArgumentException("이미 가입된 회원입니다.");
        }
        String encodedPassword = passwordEncoder.encode(dto.getPassword());
        dto.setPassword(encodedPassword);
        Member savedMember = memberRepository.save(new Member(dto));
        return new MemberSignUpResponse(savedMember);
    }

    public boolean isThisEmailExist(String email){
      return memberRepository.existsByEmail(email);
    }

    public Member findByEmail(String email){
        return memberRepository.findByEmail(email)
                .orElseThrow(() -> new BadCredentialsException("이메일 또는 비밀번호가 올바르지 않습니다."));
    }

    public Member findById(Long id){
        return memberRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("존재하지 않는 회원입니다. id=" + id));
    }
}
