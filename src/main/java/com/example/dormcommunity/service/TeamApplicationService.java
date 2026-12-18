package com.example.dormcommunity.service;

import com.example.dormcommunity.dto.TeamApplicationRequestDto;
import com.example.dormcommunity.entity.TeamApplication;
import com.example.dormcommunity.entity.TeamPost;
import com.example.dormcommunity.entity.User;
import com.example.dormcommunity.repository.TeamApplicationRepository;
import com.example.dormcommunity.repository.TeamPostRepository;
import com.example.dormcommunity.repository.UserRepository;
import com.example.dormcommunity.exception.NotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.example.dormcommunity.dto.TeamApplicationResponseDto;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class TeamApplicationService {

    private final TeamApplicationRepository applicationRepository;
    private final TeamPostRepository teamPostRepository;
    private final UserRepository userRepository;

    // 팀 지원하기
    @Transactional
    public Long applyTeam(Long postId, TeamApplicationRequestDto requestDto) {
        TeamPost post = teamPostRepository.findById(postId)
                .orElseThrow(() -> new NotFoundException("해당 게시글이 존재하지 않습니다. id=" + postId));

        User user = userRepository.findById(requestDto.getUserId())
                .orElseThrow(() -> new NotFoundException("해당 유저가 존재하지 않습니다. id=" + requestDto.getUserId()));

        TeamApplication application = new TeamApplication();
        application.setTeamPost(post);
        application.setApplicant(user);
        application.setMessage(requestDto.getMessage());
        application.setStatus(TeamApplication.ApplicationStatus.PENDING);

        TeamApplication saved = applicationRepository.save(application);
        return saved.getId();
    }

    // 지원자 목록 조회
    @Transactional(readOnly = true)
    public List<TeamApplicationResponseDto> getApplications(Long postId){
        List<TeamApplication> applications = applicationRepository.findByTeamPostId(postId);
        return applications.stream()
                .map(TeamApplicationResponseDto::new)
                .collect(Collectors.toList());
    }

    // 지원 상태 변경 (승인/거절)
    @Transactional
    public void updateApplicationStatus(Long applicationId, String statusStr) {
        TeamApplication application = applicationRepository.findById(applicationId)
                .orElseThrow(() -> new NotFoundException("해당 지원 내역이 존재하지 않습니다. id=" + applicationId));

        TeamApplication.ApplicationStatus status;
        try {
            status = TeamApplication.ApplicationStatus.valueOf(statusStr.toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("잘못된 상태 값입니다: " + statusStr + " (PENDING, ACCEPTED, REJECTED 중 하나)");
        }
        application.setStatus(status);
    }
}