package com.example.dormcommunity.controller;


import com.example.dormcommunity.dto.TeamApplicationRequestDto;
import com.example.dormcommunity.dto.TeamApplicationResponseDto;
import com.example.dormcommunity.entity.TeamApplication;
import com.example.dormcommunity.service.TeamApplicationService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequiredArgsConstructor
public class TeamApplicationController {
    private final TeamApplicationService applicationService;

    //1. 팀 지원하기 (Post: /api/posts/{postID}/applications
    @PostMapping("/api/posts/{postId}/applications")
    public ResponseEntity<Long> applyTeam(@PathVariable("postId") Long postId, @RequestBody TeamApplicationRequestDto requestDto) {
        Long appId = applicationService.applyTeam(postId, requestDto);
        return ResponseEntity.ok(appId);
    }

    //2. 게시글별 지원자 목록 조회(GET :/api/posts/{postId}/applications)
    @GetMapping("/api/posts/{postId}/applications")
    public ResponseEntity<List<TeamApplicationResponseDto>> getApplications(@PathVariable("postId") Long postId) {
        List<TeamApplicationResponseDto> apps = applicationService.getApplications(postId);
        return ResponseEntity.ok(apps);
    }

    // 3. 지원 승인/거절 처리 (PUT: /api/applications/{applicationId}/status?status=ACCEPTED)
    @PutMapping("/api/applications/{applicationId}/status")
    public ResponseEntity<Void> updateStatus(
            @PathVariable("applicationId") Long applicationId,
            @RequestParam("status") String status) {
        applicationService.updateApplicationStatus(applicationId, status);
        return ResponseEntity.ok().build();
    }
}

