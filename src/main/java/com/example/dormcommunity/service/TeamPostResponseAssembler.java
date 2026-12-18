package com.example.dormcommunity.service;

import com.example.dormcommunity.dto.TeamPostResponseDto;
import com.example.dormcommunity.entity.TeamApplication;
import com.example.dormcommunity.entity.TeamApplication.ApplicationStatus;
import com.example.dormcommunity.entity.TeamPost;
import com.example.dormcommunity.repository.BookmarkRepository;
import com.example.dormcommunity.repository.TeamApplicationRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.*;
import java.util.stream.Collectors;

/**
 * 게시글 목록을 응답 DTO 로 바꿀 때 참여 인원, 멤버 이름, 내 북마크/지원 상태를 채워준다.
 * 글마다 쿼리를 날리지 않고 글 목록 전체에 대해 쿼리를 몇 번만 실행한다 (N+1 방지).
 */
@Component
@RequiredArgsConstructor
public class TeamPostResponseAssembler {

    private final TeamApplicationRepository applicationRepository;
    private final BookmarkRepository bookmarkRepository;

    public TeamPostResponseDto toResponse(TeamPost post, Long loginUserId) {
        return toResponses(List.of(post), loginUserId).get(0);
    }

    // loginUserId 가 null 이면 (비로그인) 북마크/지원 상태는 비워 둠
    public List<TeamPostResponseDto> toResponses(List<TeamPost> posts, Long loginUserId) {
        if (posts.isEmpty()) {
            return List.of();
        }
        List<Long> postIds = posts.stream().map(TeamPost::getId).toList();

        // 1) 글별 승인된 멤버 이름
        Map<Long, List<String>> acceptedNames = applicationRepository
                .findByTeamPostIdInAndStatus(postIds, ApplicationStatus.ACCEPTED).stream()
                .sorted(Comparator.comparing(TeamApplication::getId))
                .collect(Collectors.groupingBy(a -> a.getTeamPost().getId(),
                        Collectors.mapping(a -> a.getApplicant().getUsername(), Collectors.toList())));

        // 2) 내가 저장한 글, 3) 내 지원 상태
        Set<Long> bookmarked = new HashSet<>();
        Map<Long, String> myStatus = new HashMap<>();
        if (loginUserId != null) {
            bookmarked.addAll(bookmarkRepository.findBookmarkedPostIds(loginUserId, postIds));
            for (TeamApplication a : applicationRepository.findByApplicantIdAndTeamPostIdIn(loginUserId, postIds)) {
                myStatus.put(a.getTeamPost().getId(), a.getStatus().name());
            }
        }

        return posts.stream()
                .map(p -> new TeamPostResponseDto(p,
                        acceptedNames.getOrDefault(p.getId(), List.of()),
                        bookmarked.contains(p.getId()),
                        myStatus.get(p.getId())))
                .toList();
    }
}
