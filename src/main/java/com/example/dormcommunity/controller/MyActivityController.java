package com.example.dormcommunity.controller;

import com.example.dormcommunity.auth.LoginUser;
import com.example.dormcommunity.dto.MyApplicationResponseDto;
import com.example.dormcommunity.dto.TeamPostResponseDto;
import com.example.dormcommunity.service.MyActivityService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

// 내 활동 (로그인 필요)
@RestController
@RequestMapping("/api/users/me")
@RequiredArgsConstructor
public class MyActivityController {
    private final MyActivityService myActivityService;

    // 내가 만든 모임 (GET: /api/users/me/posts)
    @GetMapping("/posts")
    public ResponseEntity<List<TeamPostResponseDto>> myPosts(@LoginUser Long userId) {
        return ResponseEntity.ok(myActivityService.myPosts(userId));
    }

    // 내가 지원한 모임 (GET: /api/users/me/applications)
    @GetMapping("/applications")
    public ResponseEntity<List<MyApplicationResponseDto>> myApplications(@LoginUser Long userId) {
        return ResponseEntity.ok(myActivityService.myApplications(userId));
    }

    // 내가 저장한 모임 (GET: /api/users/me/bookmarks)
    @GetMapping("/bookmarks")
    public ResponseEntity<List<TeamPostResponseDto>> myBookmarks(@LoginUser Long userId) {
        return ResponseEntity.ok(myActivityService.myBookmarks(userId));
    }
}
