package com.example.dormcommunity.dto;

import com.example.dormcommunity.entity.TeamApplication;

import java.time.LocalDateTime;

// 내가 지원한 모임 목록의 한 줄
public record MyApplicationResponseDto(Long id, Long postId, String postTitle, String categoryLabel,
                                       String message, String status, LocalDateTime createdAt) {

    public MyApplicationResponseDto(TeamApplication application) {
        this(application.getId(),
                application.getTeamPost().getId(),
                application.getTeamPost().getTitle(),
                application.getTeamPost().getCategory().getLabel(),
                application.getMessage(),
                application.getStatus().name(),
                application.getCreatedAt());
    }
}
