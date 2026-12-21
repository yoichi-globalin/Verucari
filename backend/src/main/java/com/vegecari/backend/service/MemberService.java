package com.vegecari.backend.service;

import com.vegecari.backend.domain.Member;
import com.vegecari.backend.dto.MemberSignUpRequest;
import com.vegecari.backend.dto.MemberSignUpResponse;
import com.vegecari.backend.repository.MemberRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class MemberService {
    private final MemberRepository memberRepository;

    public MemberSignUpResponse saveUser(MemberSignUpRequest dto){
        Member savedMember = memberRepository.save(new Member(dto));
        return new MemberSignUpResponse(savedMember);
    }
}
