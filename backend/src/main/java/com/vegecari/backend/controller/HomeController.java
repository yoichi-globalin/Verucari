package com.vegecari.backend.controller;

import com.vegecari.backend.dto.home.HomeResponseDto;
import com.vegecari.backend.service.HomeService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/home")
@RequiredArgsConstructor
public class HomeController {

    private final HomeService homeService;

    // 검색은 메인이 아니라 상품 목록(/api/products)에서 한다. 메인 검색창은 목록 화면으로 이동만 함
    @GetMapping
    public HomeResponseDto getHome() {
        return homeService.getHome();
    }
}
