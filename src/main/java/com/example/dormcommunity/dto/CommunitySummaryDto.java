package com.example.dormcommunity.dto;

import java.time.LocalDateTime;
import java.util.List;

// 홈 화면의 커뮤니티 현황 (상단 배너, 우측 레일, 이번 주 인기 모임)
public record CommunitySummaryDto(long memberCount,
                                  long postsToday,
                                  long postsThisWeek,
                                  long applicationsThisWeek,
                                  List<Activity> recentActivities,
                                  TeamPostResponseDto weeklyPick) {

    // type: POST(모임을 만듦) / APPLY(모임에 지원함)
    public record Activity(String type, String userName, Long postId, String postTitle, LocalDateTime createdAt) {
    }
}
