package com.example.dormcommunity.controller;

import com.example.dormcommunity.auth.LoginUser;
import com.example.dormcommunity.dto.CommentRequestDto;
import com.example.dormcommunity.dto.CommentResponseDto;
import com.example.dormcommunity.service.CommentService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/posts/{postId}/comments")
@RequiredArgsConstructor
public class CommentController {

    private final CommentService commentService;

    //댓글 작성 API (POST: /api/posts/{postId}/comments) - 로그인 필요
    @PostMapping
    public ResponseEntity<Long> createComment(@LoginUser Long userId, @PathVariable("postId") Long postId,
                                              @RequestBody CommentRequestDto requestDto) {
        return ResponseEntity.ok(commentService.createComment(postId, requestDto, userId));
    }

    //댓글 조회 API (GET: /api/posts/{postId}/comments)
    @GetMapping
    public ResponseEntity<List<CommentResponseDto>> getComments(@PathVariable("postId") Long postId) {
        return ResponseEntity.ok(commentService.getCommentsByPostId(postId));
    }
}
