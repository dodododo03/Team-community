package com.example.dormcommunity.dto;

import com.example.dormcommunity.entity.TeamApplication;
import com.example.dormcommunity.entity.User;
import lombok.Getter;

import java.time.LocalDateTime;

@Getter
public class TeamApplicationResponseDto {
    private final Long id;
    private final Long applicantId;
    private final String applicantUsername;
    private final String applicantMajor;
    private final String message;
    private final String status;
    private final LocalDateTime createdAt;

    public TeamApplicationResponseDto(TeamApplication teamApplication) {
        this.id = teamApplication.getId();
        User applicant = teamApplication.getApplicant();
        this.applicantId = applicant != null ? applicant.getId() : null;
        this.applicantUsername = applicant != null ? applicant.getUsername() : "알 수 없음";
        this.applicantMajor = applicant != null ? applicant.getMajor() : null;
        this.message = teamApplication.getMessage();
        this.status = teamApplication.getStatus().name();
        this.createdAt = teamApplication.getCreatedAt();
    }
}
