package com.example.dormcommunity.service;

import com.example.dormcommunity.dto.TeamPostCreateRequestDto;
import com.example.dormcommunity.dto.TeamPostResponseDto;
import com.example.dormcommunity.entity.TeamPost;
import com.example.dormcommunity.entity.User;
import com.example.dormcommunity.exception.ForbiddenException;
import com.example.dormcommunity.exception.NotFoundException;
import com.example.dormcommunity.repository.CommentRepository;
import com.example.dormcommunity.repository.TeamApplicationRepository;
import com.example.dormcommunity.repository.TeamPostRepository;
import com.example.dormcommunity.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class TeamPostService {
    private final TeamPostRepository teamPostRepository;
    private final CommentRepository commentRepository;
    private final TeamApplicationRepository teamApplicationRepository;
    private final UserRepository userRepository;

    //1. 게시글 작성 (작성자 = 로그인한 유저)
    @Transactional
    public Long createPost(TeamPostCreateRequestDto requestDto, Long loginUserId) {
        User writer = userRepository.findById(loginUserId)
                .orElseThrow(() -> new NotFoundException("해당 유저가 존재하지 않습니다. id=" + loginUserId));

        TeamPost teamPost = TeamPost.builder()
                .title(requestDto.getTitle())
                .lectureName(requestDto.getLectureName())
                .content(requestDto.getContent())
                .maxMembers(requestDto.getMaxMembers())
                .writer(writer)
                .build();

        return teamPostRepository.save(teamPost).getId();
    }

    //2. 전체 게시글 조회
    public List<TeamPostResponseDto> getAllPosts() {
        return teamPostRepository.findAll().stream()
                .map(TeamPostResponseDto::new)
                .toList();
    }

    //3. 특정 수업 이름으로 게시글 검색
    public List<TeamPostResponseDto> searchByLectureName(String lectureName) {
        return teamPostRepository.findByLectureNameContaining(lectureName).stream()
                .map(TeamPostResponseDto::new)
                .toList();
    }

    // 4. 게시글 상세 조회
    public TeamPostResponseDto getPostById(Long id) {
        return new TeamPostResponseDto(findPost(id));
    }

    //5. 게시글 수정 (작성자만 가능)
    @Transactional
    public Long updatePost(Long id, TeamPostCreateRequestDto requestDto, Long loginUserId) {
        TeamPost post = findPost(id);
        checkWriter(post, loginUserId, "본인이 작성한 글만 수정할 수 있습니다.");

        post.update(requestDto.getTitle(), requestDto.getContent(), requestDto.getLectureName(), requestDto.getMaxMembers());
        return id;
    }

    //6. 게시글 삭제 (작성자만 가능 / 댓글, 지원서를 먼저 지워야 외래키 제약에 걸리지 않음)
    @Transactional
    public void deletePost(Long id, Long loginUserId) {
        TeamPost post = findPost(id);
        checkWriter(post, loginUserId, "본인이 작성한 글만 삭제할 수 있습니다.");

        commentRepository.deleteByTeamPostId(id);
        teamApplicationRepository.deleteByTeamPostId(id);
        teamPostRepository.delete(post);
    }

    private TeamPost findPost(Long id) {
        return teamPostRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("해당 게시글이 존재하지 않습니다. id=" + id));
    }

    private void checkWriter(TeamPost post, Long loginUserId, String message) {
        if (!post.isWrittenBy(loginUserId)) {
            throw new ForbiddenException(message);
        }
    }
}
