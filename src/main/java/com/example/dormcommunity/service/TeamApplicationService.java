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
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class TeamApplicationService {
    // 인원을 확인하고 저장하는 메서드는 글을 먼저 잠그고(findPostForUpdate) READ_COMMITTED 로 실행한다.
    // MySQL 기본값(REPEATABLE READ)은 락을 기다린 뒤에도 트랜잭션 초반 시점의 데이터를 읽어서,
    // 방금 다른 요청이 승인한 인원이 보이지 않을 수 있기 때문이다.

    private final TeamApplicationRepository applicationRepository;
    private final TeamPostRepository teamPostRepository;
    private final UserRepository userRepository;

    // 팀 지원하기 (지원자 = 로그인한 유저)
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public Long applyTeam(Long postId, TeamApplicationRequestDto requestDto, Long loginUserId) {
        TeamPost post = findPostForUpdate(postId);
        User user = userRepository.findById(loginUserId)
                .orElseThrow(() -> new NotFoundException("해당 유저가 존재하지 않습니다. id=" + loginUserId));

        if (post.isWrittenBy(loginUserId)) {
            throw new IllegalArgumentException("본인이 작성한 모집글에는 지원할 수 없습니다.");
        }
        if (applicationRepository.existsByTeamPostIdAndApplicantId(postId, loginUserId)) {
            throw new DuplicateException("이미 지원한 모집글입니다.");
        }
        if (post.isDeadlinePassed()) {
            throw new IllegalArgumentException("모집 기간이 끝난 모임입니다.");
        }
        if (isFull(post)) {
            throw new IllegalArgumentException("모집 인원이 가득 찬 모임입니다.");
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
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void updateApplicationStatus(Long applicationId, String statusStr, Long loginUserId) {
        // 지원서를 먼저 읽으면 락을 기다리는 동안 낡은 값이 되므로, 글을 잠근 다음에 읽는다
        Long postId = applicationRepository.findTeamPostIdById(applicationId)
                .orElseThrow(() -> applicationNotFound(applicationId));
        TeamPost post = findPostForUpdate(postId);
        TeamApplication application = applicationRepository.findById(applicationId)
                .orElseThrow(() -> applicationNotFound(applicationId));

        if (!post.isWrittenBy(loginUserId)) {
            throw new ForbiddenException("모집글 작성자만 지원을 승인하거나 거절할 수 있습니다.");
        }

        TeamApplication.ApplicationStatus status;
        try {
            status = TeamApplication.ApplicationStatus.valueOf(statusStr.toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("잘못된 상태 값입니다: " + statusStr + " (PENDING, ACCEPTED, REJECTED 중 하나)");
        }
        // 새로 승인할 때 인원이 이미 가득 찼으면 막음 (작성자 포함 maxMembers 명까지)
        if (status == TeamApplication.ApplicationStatus.ACCEPTED
                && application.getStatus() != TeamApplication.ApplicationStatus.ACCEPTED
                && isFull(post)) {
            throw new IllegalArgumentException("모집 인원이 가득 차서 더 승인할 수 없습니다.");
        }
        application.setStatus(status);
    }

    // 현재 인원(작성자 1 + 승인된 지원자)이 최대 인원에 도달했는지
    private boolean isFull(TeamPost post) {
        long joined = 1 + applicationRepository.countByTeamPostIdAndStatus(post.getId(), TeamApplication.ApplicationStatus.ACCEPTED);
        return joined >= post.getMaxMembers();
    }

    private NotFoundException applicationNotFound(Long applicationId) {
        return new NotFoundException("해당 지원 내역이 존재하지 않습니다. id=" + applicationId);
    }

    private TeamPost findPostForUpdate(Long postId) {
        return teamPostRepository.findByIdForUpdate(postId)
                .orElseThrow(() -> new NotFoundException("해당 게시글이 존재하지 않습니다. id=" + postId));
    }

    private TeamPost findPost(Long postId) {
        return teamPostRepository.findById(postId)
                .orElseThrow(() -> new NotFoundException("해당 게시글이 존재하지 않습니다. id=" + postId));
    }
}
