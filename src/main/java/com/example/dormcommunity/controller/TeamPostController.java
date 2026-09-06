package com.example.dormcommunity.controller;

import com.example.dormcommunity.dto.TeamPostCreateRequestDto;
import com.example.dormcommunity.dto.TeamPostResponseDto;
import com.example.dormcommunity.service.TeamPostService; // 올바른 서비스 클래스 import
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/posts") // 공통 URL 매핑
@RequiredArgsConstructor
public class TeamPostController {

    // 변수명과 타입명을 'teamPostService'로 정확하게 일치시킴
    private final TeamPostService teamPostService;

    // 1. 게시글 작성 API (POST: /api/posts)
    @PostMapping
    public ResponseEntity<Long> createPost(@RequestBody TeamPostCreateRequestDto requestDto) {
        Long postId = teamPostService.createPost(requestDto);
        return ResponseEntity.ok(postId); // 생성된 게시글의 ID 반환
    }

    // 2. 전체 게시글 조회 API (GET: /api/posts)
    @GetMapping
    public ResponseEntity<List<TeamPostResponseDto>> getAllPosts() {
        List<TeamPostResponseDto> posts = teamPostService.getAllPosts();
        return ResponseEntity.ok(posts);
    }

    // 3. 특정 수업 이름으로 게시글 검색 API (GET: /api/posts/search?lectureName=자료구조)
    @GetMapping("/search")
    public ResponseEntity<List<TeamPostResponseDto>> searchPosts(@RequestParam("lectureName") String lectureName) {
        List<TeamPostResponseDto> posts = teamPostService.searchByLentureName(lectureName);
        return ResponseEntity.ok(posts);
    }

    //4. 게시글 상세 조회 API(GET: api/post/{id})
    @GetMapping("/{id}")
    public ResponseEntity<TeamPostResponseDto> getPostById(@PathVariable("id") Long id) {
        TeamPostResponseDto responseDto = teamPostService.getPostById(id);
        return ResponseEntity.ok(responseDto);
    }

    //5. 게시글 수정 API(PUT: api/posts/{id})
    @PutMapping("/{id}")
    public ResponseEntity<Long> updatePost(@PathVariable("id") Long id, @RequestBody TeamPostCreateRequestDto requestDto) {
        Long updatedId = teamPostService.updatePost(id, requestDto);
        return ResponseEntity.ok(updatedId);
    }

    //6. 게시글 삭제 API (DELETE: api/posts/{id})
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deletePost(@PathVariable("id") Long id) {
        teamPostService.deletePost(id);
        return ResponseEntity.ok().build();

    }
}