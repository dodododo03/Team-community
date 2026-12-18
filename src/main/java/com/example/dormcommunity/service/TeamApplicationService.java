package com.example.dormcommunity.service;

import com.example.dormcommunity.dto.TeamApplicationRequestDto;
import com.example.dormcommunity.dto.TeamApplicationResponseDto;
import com.example.dormcommunity.entity.TeamApplication;
import com.example.dormcommunity.entity.TeamPost;
import com.example.dormcommunity.entity.User;
import com.example.dormcommunity.exception.DuplicateException;
import com.example.dormcommunity.exception.ForbiddenException;
import com.example.dormcommunity.exception.NotFoundException;
import com.example.dormcommunity.repository.TeamApplicationRepository;
import com.example.dormcommunity.repository.TeamPostRepository;
import com.example.dormcommunity.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class TeamApplicationService {

    private final TeamApplicationRepository applicationRepository;
    private final TeamPostRepository teamPostRepository;
    private final UserRepository userRepository;

    // 팀 지원하기 (지원자 = 로그인한 유저)
    @Transactional
    public Long applyTeam(Long postId, TeamApplicationRequestDto requestDto, Long loginUserId) {
        TeamPost post = findPost(postId);
        User user = userRepository.findById(loginUserId)
                .orElseThrow(() -> new NotFoundException("해당 유저가 존재하지 않습니다. id=" + loginUserId));

        if (post.isWrittenBy(loginUserId)) {
            throw new IllegalArgumentException("본인이 작성한 모집글에는 지원할 수 없습니다.");
        }
        if (applicationRepository.existsByTeamPostIdAndApplicantId(postId, loginUserId)) {
            throw new DuplicateException("이미 지원한 모집글입니다.");
        }

        TeamApplication application = new TeamApplication(post, user, requestDto.getMessage());
        return applicationRepository.save(application).getId();
    }

    // 지원자 목록 조회 (지원 메시지가 담겨 있으므로 글 작성자만 볼 수 있음)
    @Transactional(readOnly = true)
    public List<TeamApplicationResponseDto> getApplications(Long postId, Long loginUserId) {
        TeamPost post = findPost(postId);
        if (!post.isWrittenBy(loginUserId)) {
            throw new ForbiddenException("모집글 작성자만 지원자 목록을 볼 수 있습니다.");
        }
        return applicationRepository.findByTeamPostId(postId).stream()
                .map(TeamApplicationResponseDto::new)
                .toList();
    }

    // 지원 상태 변경 (승인/거절, 글 작성자만 가능)
    @Transactional
    public void updateApplicationStatus(Long applicationId, String statusStr, Long loginUserId) {
        TeamApplication application = applicationRepository.findById(applicationId)
                .orElseThrow(() -> new NotFoundException("해당 지원 내역이 존재하지 않습니다. id=" + applicationId));

        if (!application.getTeamPost().isWrittenBy(loginUserId)) {
            throw new ForbiddenException("모집글 작성자만 지원을 승인하거나 거절할 수 있습니다.");
        }

        TeamApplication.ApplicationStatus status;
        try {
            status = TeamApplication.ApplicationStatus.valueOf(statusStr.toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("잘못된 상태 값입니다: " + statusStr + " (PENDING, ACCEPTED, REJECTED 중 하나)");
        }
        application.setStatus(status);
    }

    private TeamPost findPost(Long postId) {
        return teamPostRepository.findById(postId)
                .orElseThrow(() -> new NotFoundException("해당 게시글이 존재하지 않습니다. id=" + postId));
    }
}
