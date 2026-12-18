package com.example.dormcommunity.service;

import com.example.dormcommunity.dto.TeamPostCreateRequestDto;
import com.example.dormcommunity.dto.TeamPostResponseDto;
import com.example.dormcommunity.entity.TeamPost;
import com.example.dormcommunity.repository.CommentRepository;
import com.example.dormcommunity.repository.TeamApplicationRepository;
import com.example.dormcommunity.repository.TeamPostRepository;
import com.example.dormcommunity.exception.NotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)

public class TeamPostService {
    private final TeamPostRepository teamPostRepository;
    private final CommentRepository commentRepository;
    private final TeamApplicationRepository teamApplicationRepository;

    //1. 게시글 작성
    @Transactional
    public Long createPost(TeamPostCreateRequestDto requestDto) {
        TeamPost teamPost = TeamPost.builder()
                .title(requestDto.getTitle()) // 글 제목
                .lectureName(requestDto.getLectureName()) //전공 강의명
                .content(requestDto.getContent()) // 글 내용 작성
                .maxMembers(requestDto.getMaxMembers()) //최대 인원
                .author(requestDto.getAuthor()) //작성자
                .build();

        TeamPost savedPost = teamPostRepository.save(teamPost);
        return savedPost.getId();


    }

    //2. 전체 게시글 조회
    public List<TeamPostResponseDto> getAllPosts() {

        return teamPostRepository.findAll().stream()
                .map(TeamPostResponseDto::new)
                .collect(Collectors.toList());
    }

    //3. 특정 수업 이름으로 게시글 검색
    public List<TeamPostResponseDto> searchByLentureName(String lectureName) {

        return teamPostRepository.findByLectureNameContaining(lectureName).stream()
                .map(TeamPostResponseDto::new)
                .collect(Collectors.toList());
    }

    // 4. 게시글 상세 조회
    public TeamPostResponseDto getPostById(Long id) {
        TeamPost post = teamPostRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("해당 게시글이 존재하지 않습니다. id=" + id));
        return new TeamPostResponseDto(post);
    }

    //5. 게시글 구성
    @Transactional
    public Long updatePost(Long id, TeamPostCreateRequestDto requestDto) {
        TeamPost post = teamPostRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("해당 게시글이 존재하지 않습니다. id=" + id));

        post.update(requestDto.getTitle(), requestDto.getContent(), requestDto.getLectureName(), requestDto.getMaxMembers());

        return id;


    }

    //6. 게시글 삭제 (댓글, 지원서를 먼저 지워야 외래키 제약에 걸리지 않음)
    @Transactional
    public void deletePost(Long id){
        TeamPost post = teamPostRepository.findById(id)
                .orElseThrow(()-> new NotFoundException("해당 게시글이 존재하지 않습니다. id=" + id));

        commentRepository.deleteByTeamPostId(id);
        teamApplicationRepository.deleteByTeamPostId(id);
        teamPostRepository.delete(post);
    }
}


