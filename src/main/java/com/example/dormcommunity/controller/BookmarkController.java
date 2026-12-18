package com.example.dormcommunity.controller;

import com.example.dormcommunity.auth.LoginUser;
import com.example.dormcommunity.service.BookmarkService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

// 관심 모임 저장 / 취소 (로그인 필요)
@RestController
@RequestMapping("/api/posts/{postId}/bookmark")
@RequiredArgsConstructor
public class BookmarkController {
    private final BookmarkService bookmarkService;

    // 저장 (PUT: /api/posts/{postId}/bookmark) - 여러 번 호출해도 결과는 같음
    @PutMapping
    public ResponseEntity<Void> save(@LoginUser Long userId, @PathVariable("postId") Long postId) {
        bookmarkService.save(postId, userId);
        return ResponseEntity.ok().build();
    }

    // 저장 취소 (DELETE: /api/posts/{postId}/bookmark)
    @DeleteMapping
    public ResponseEntity<Void> remove(@LoginUser Long userId, @PathVariable("postId") Long postId) {
        bookmarkService.remove(postId, userId);
        return ResponseEntity.ok().build();
    }
}
