package com.example.dormcommunity.service;

import com.example.dormcommunity.dto.CommunitySummaryDto;
import com.example.dormcommunity.dto.CommunitySummaryDto.Activity;
import com.example.dormcommunity.dto.TeamPostResponseDto;
import com.example.dormcommunity.repository.TeamApplicationRepository;
import com.example.dormcommunity.repository.TeamPostRepository;
import com.example.dormcommunity.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

// 홈 화면 커뮤니티 현황 (회원 수, 오늘/이번 주 통계, 최근 활동, 이번 주 인기 모임)
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CommunityService {
    private static final int RECENT_ACTIVITY_COUNT = 4;

    private final UserRepository userRepository;
    private final TeamPostRepository teamPostRepository;
    private final TeamApplicationRepository applicationRepository;
    private final TeamPostResponseAssembler assembler;

    public CommunitySummaryDto summary(Long loginUserId) {
        LocalDateTime todayStart = LocalDate.now().atStartOfDay();
        LocalDateTime weekAgo = LocalDateTime.now().minusDays(7);

        // 최근 활동: 최근 모임 생성 + 최근 지원을 합쳐 시간순 정렬
        List<Activity> activities = new ArrayList<>();
        teamPostRepository.findTop5ByOrderByCreatedAtDesc().forEach(p -> activities.add(
                new Activity("POST", p.getWriter() != null ? p.getWriter().getUsername() : "알 수 없음",
                        p.getId(), p.getTitle(), p.getCreatedAt())));
        applicationRepository.findTop5ByOrderByCreatedAtDesc().forEach(a -> activities.add(
                new Activity("APPLY", a.getApplicant().getUsername(),
                        a.getTeamPost().getId(), a.getTeamPost().getTitle(), a.getCreatedAt())));
        activities.sort(Comparator.comparing(Activity::createdAt, Comparator.nullsLast(Comparator.reverseOrder())));

        return new CommunitySummaryDto(
                userRepository.count(),
                teamPostRepository.countByCreatedAtAfter(todayStart),
                teamPostRepository.countByCreatedAtAfter(weekAgo),
                applicationRepository.countByCreatedAtAfter(weekAgo),
                activities.stream().limit(RECENT_ACTIVITY_COUNT).toList(),
                weeklyPick(weekAgo, loginUserId));
    }

    // 최근 7일 안에 올라온 글 중 지원이 가장 많은 글 (없으면 null)
    private TeamPostResponseDto weeklyPick(LocalDateTime since, Long loginUserId) {
        return applicationRepository.findPopularPostIdsSince(since).stream()
                .findFirst()
                .flatMap(teamPostRepository::findById)
                .map(post -> assembler.toResponse(post, loginUserId))
                .orElse(null);
    }
}
