package com.example.dormcommunity.controller;

import com.example.dormcommunity.auth.LoginUser;
import com.example.dormcommunity.dto.TeamPostCreateRequestDto;
import com.example.dormcommunity.dto.TeamPostResponseDto;
import com.example.dormcommunity.service.TeamPostService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/posts") // 공통 URL 매핑
@RequiredArgsConstructor
public class TeamPostController {

    private final TeamPostService teamPostService;

    // 1. 게시글 작성 API (POST: /api/posts) - 로그인 필요
    @PostMapping
    public ResponseEntity<Long> createPost(@LoginUser Long userId, @RequestBody TeamPostCreateRequestDto requestDto) {
        Long postId = teamPostService.createPost(requestDto, userId);
        return ResponseEntity.ok(postId); // 생성된 게시글의 ID 반환
    }

    // 2. 전체 게시글 조회 API (GET: /api/posts)
    @GetMapping
    public ResponseEntity<List<TeamPostResponseDto>> getAllPosts(@LoginUser(required = false) Long userId) {
        return ResponseEntity.ok(teamPostService.getAllPosts(userId));
    }

    // 3. 특정 수업 이름으로 게시글 검색 API (GET: /api/posts/search?lectureName=자료구조)
    @GetMapping("/search")
    public ResponseEntity<List<TeamPostResponseDto>> searchPosts(@LoginUser(required = false) Long userId,
                                                                 @RequestParam("lectureName") String lectureName) {
        return ResponseEntity.ok(teamPostService.searchByLectureName(lectureName, userId));
    }

    //4. 게시글 상세 조회 API (GET: /api/posts/{id})
    @GetMapping("/{id}")
    public ResponseEntity<TeamPostResponseDto> getPostById(@LoginUser(required = false) Long userId,
                                                           @PathVariable("id") Long id) {
        return ResponseEntity.ok(teamPostService.getPostById(id, userId));
    }

    //5. 게시글 수정 API (PUT: /api/posts/{id}) - 작성자만
    @PutMapping("/{id}")
    public ResponseEntity<Long> updatePost(@LoginUser Long userId, @PathVariable("id") Long id,
                                           @RequestBody TeamPostCreateRequestDto requestDto) {
        return ResponseEntity.ok(teamPostService.updatePost(id, requestDto, userId));
    }

    //6. 게시글 삭제 API (DELETE: /api/posts/{id}) - 작성자만
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deletePost(@LoginUser Long userId, @PathVariable("id") Long id) {
        teamPostService.deletePost(id, userId);
        return ResponseEntity.ok().build();
    }
}
