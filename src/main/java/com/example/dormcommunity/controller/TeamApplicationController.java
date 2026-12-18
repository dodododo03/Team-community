package com.example.dormcommunity.controller;

import com.example.dormcommunity.auth.LoginUser;
import com.example.dormcommunity.dto.TeamApplicationRequestDto;
import com.example.dormcommunity.dto.TeamApplicationResponseDto;
import com.example.dormcommunity.service.TeamApplicationService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequiredArgsConstructor
public class TeamApplicationController {
    private final TeamApplicationService applicationService;

    //1. 팀 지원하기 (POST: /api/posts/{postId}/applications) - 로그인 필요
    @PostMapping("/api/posts/{postId}/applications")
    public ResponseEntity<Long> applyTeam(@LoginUser Long userId, @PathVariable("postId") Long postId,
                                          @RequestBody TeamApplicationRequestDto requestDto) {
        return ResponseEntity.ok(applicationService.applyTeam(postId, requestDto, userId));
    }

    //2. 게시글별 지원자 목록 조회 (GET: /api/posts/{postId}/applications) - 글 작성자만
    @GetMapping("/api/posts/{postId}/applications")
    public ResponseEntity<List<TeamApplicationResponseDto>> getApplications(@LoginUser Long userId,
                                                                            @PathVariable("postId") Long postId) {
        return ResponseEntity.ok(applicationService.getApplications(postId, userId));
    }

    // 3. 지원 승인/거절 처리 (PUT: /api/applications/{applicationId}/status?status=ACCEPTED) - 글 작성자만
    @PutMapping("/api/applications/{applicationId}/status")
    public ResponseEntity<Void> updateStatus(@LoginUser Long userId,
                                             @PathVariable("applicationId") Long applicationId,
                                             @RequestParam("status") String status) {
        applicationService.updateApplicationStatus(applicationId, status, userId);
        return ResponseEntity.ok().build();
    }
}
