package com.example.dormcommunity.service;

import com.example.dormcommunity.dto.TeamPostCreateRequestDto;
import com.example.dormcommunity.dto.TeamPostResponseDto;
import com.example.dormcommunity.entity.TeamApplication.ApplicationStatus;
import com.example.dormcommunity.entity.TeamPost;
import com.example.dormcommunity.entity.User;
import com.example.dormcommunity.exception.ForbiddenException;
import com.example.dormcommunity.exception.NotFoundException;
import com.example.dormcommunity.repository.BookmarkRepository;
import com.example.dormcommunity.repository.CommentRepository;
import com.example.dormcommunity.repository.TeamApplicationRepository;
import com.example.dormcommunity.repository.TeamPostRepository;
import com.example.dormcommunity.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class TeamPostService {
    private static final int MIN_MEMBERS = 2;
    private static final int MAX_MEMBERS = 50;
    private static final String DEFAULT_CONTENT = "아직 소개를 작성하지 않았어요. 함께 채워가요.";

    private final TeamPostRepository teamPostRepository;
    private final CommentRepository commentRepository;
    private final TeamApplicationRepository teamApplicationRepository;
    private final BookmarkRepository bookmarkRepository;
    private final UserRepository userRepository;
    private final TeamPostResponseAssembler assembler;

    //1. 게시글 작성 (작성자 = 로그인한 유저)
    @Transactional
    public Long createPost(TeamPostCreateRequestDto dto, Long loginUserId) {
        validate(dto);
        User writer = userRepository.findById(loginUserId)
                .orElseThrow(() -> new NotFoundException("해당 유저가 존재하지 않습니다. id=" + loginUserId));

        TeamPost teamPost = TeamPost.builder()
                .category(dto.getCategory())
                .title(dto.getTitle().trim())
                .lectureName(blankToNull(dto.getLectureName()))
                .content(contentOrDefault(dto.getContent()))
                .schedule(blankToNull(dto.getSchedule()))
                .place(blankToNull(dto.getPlace()))
                .deadline(dto.getDeadline())
                .maxMembers(dto.getMaxMembers())
                .writer(writer)
                .build();

        return teamPostRepository.save(teamPost).getId();
    }

    //2. 전체 게시글 조회 (최신 글 먼저)
    public List<TeamPostResponseDto> getAllPosts(Long loginUserId) {
        return assembler.toResponses(teamPostRepository.findAllByOrderByIdDesc(), loginUserId);
    }

    //3. 특정 수업 이름으로 게시글 검색
    public List<TeamPostResponseDto> searchByLectureName(String lectureName, Long loginUserId) {
        return assembler.toResponses(teamPostRepository.findByLectureNameContaining(lectureName), loginUserId);
    }

    // 4. 게시글 상세 조회
    public TeamPostResponseDto getPostById(Long id, Long loginUserId) {
        return assembler.toResponse(findPost(id), loginUserId);
    }

    //5. 게시글 수정 (작성자만 가능)
    // 인원을 줄이는 도중 다른 지원이 승인되지 않도록 글을 잠그고 처리 (TeamApplicationService 설명 참고)
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public Long updatePost(Long id, TeamPostCreateRequestDto dto, Long loginUserId) {
        TeamPost post = findPostForUpdate(id);
        checkWriter(post, loginUserId, "본인이 작성한 글만 수정할 수 있습니다.");
        validate(dto);

        // 이미 승인한 인원보다 적게 줄일 수는 없음
        long joined = 1 + teamApplicationRepository.countByTeamPostIdAndStatus(id, ApplicationStatus.ACCEPTED);
        if (dto.getMaxMembers() < joined) {
            throw new IllegalArgumentException("이미 " + joined + "명이 참여 중이라 모집 인원을 그보다 줄일 수 없습니다.");
        }

        post.update(dto.getCategory(), dto.getTitle().trim(), blankToNull(dto.getLectureName()),
                contentOrDefault(dto.getContent()), blankToNull(dto.getSchedule()), blankToNull(dto.getPlace()),
                dto.getDeadline(), dto.getMaxMembers());
        return id;
    }

    //6. 게시글 삭제 (작성자만 가능 / 댓글, 지원서, 북마크를 먼저 지워야 외래키 제약에 걸리지 않음)
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void deletePost(Long id, Long loginUserId) {
        TeamPost post = findPostForUpdate(id);
        checkWriter(post, loginUserId, "본인이 작성한 글만 삭제할 수 있습니다.");

        commentRepository.deleteByTeamPostId(id);
        teamApplicationRepository.deleteByTeamPostId(id);
        bookmarkRepository.deleteByTeamPostId(id);
        teamPostRepository.delete(post);
    }

    private void validate(TeamPostCreateRequestDto dto) {
        if (dto.getCategory() == null) {
            throw new IllegalArgumentException("카테고리를 선택해주세요.");
        }
        if (dto.getTitle() == null || dto.getTitle().isBlank()) {
            throw new IllegalArgumentException("모임 제목을 입력해주세요.");
        }
        if (dto.getTitle().trim().length() > 200) {
            throw new IllegalArgumentException("모임 제목은 200자 이하로 입력해주세요.");
        }
        if (dto.getMaxMembers() < MIN_MEMBERS || dto.getMaxMembers() > MAX_MEMBERS) {
            throw new IllegalArgumentException("모집 인원은 " + MIN_MEMBERS + "명에서 " + MAX_MEMBERS + "명 사이로 정해주세요.");
        }
        if (tooLong(dto.getSchedule()) || tooLong(dto.getPlace())) {
            throw new IllegalArgumentException("일정과 장소는 100자 이하로 입력해주세요.");
        }
    }

    private boolean tooLong(String value) {
        return value != null && value.trim().length() > 100;
    }

    private String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private String contentOrDefault(String content) {
        return content == null || content.isBlank() ? DEFAULT_CONTENT : content.trim();
    }

    private TeamPost findPostForUpdate(Long id) {
        return teamPostRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new NotFoundException("해당 게시글이 존재하지 않습니다. id=" + id));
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
