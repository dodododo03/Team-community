package com.example.dormcommunity.controller;

import com.example.dormcommunity.dto.CommentRequestDto;
import com.example.dormcommunity.dto.CommentResponseDto;
import com.example.dormcommunity.service.CommentService;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/posts/{postId}/comments")
@RequiredArgsConstructor
public class CommentController {

    private final CommentService commentService;

    //댓글 작성 API (Post: /api/posts/{postId}/comments)
    @PostMapping
    public  ResponseEntity<Long> createComment(@PathVariable("postId")Long postId, @RequestBody CommentRequestDto requestDto){
        Long commentId = commentService.createComment(postId, requestDto);
        return ResponseEntity.ok(commentId);
    }

    //댓글 조회 API (GET: /api/posts/{postId}/comments)
    @GetMapping
    public ResponseEntity<List<CommentResponseDto>> getComments(@PathVariable("postId") Long postId){
        List<CommentResponseDto> comments = commentService.getCommentsByPostId(postId);
        return ResponseEntity.ok(comments);
    }
}
