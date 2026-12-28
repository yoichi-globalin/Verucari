package com.vegecari.backend.controller;

import com.vegecari.backend.dto.home.HomeResponseDto;
import com.vegecari.backend.service.HomeService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/home")
@RequiredArgsConstructor
public class HomeController {

    private final HomeService homeService;

    // GET /api/home?keyword=きゅうり  (keyword는 없어도 됨: required = false)
    @GetMapping
    public HomeResponseDto getHome(@RequestParam(required = false) String keyword) {
        return homeService.getHome(keyword);
    }
}
