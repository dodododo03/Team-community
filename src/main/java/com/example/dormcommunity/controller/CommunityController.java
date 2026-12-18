package com.example.dormcommunity.controller;

import com.example.dormcommunity.auth.LoginUser;
import com.example.dormcommunity.dto.CommunitySummaryDto;
import com.example.dormcommunity.service.CommunityService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class CommunityController {
    private final CommunityService communityService;

    // 홈 화면 커뮤니티 현황 (GET: /api/community/summary) - 누구나 조회 가능
    @GetMapping("/api/community/summary")
    public ResponseEntity<CommunitySummaryDto> summary(@LoginUser(required = false) Long userId) {
        return ResponseEntity.ok(communityService.summary(userId));
    }
}
