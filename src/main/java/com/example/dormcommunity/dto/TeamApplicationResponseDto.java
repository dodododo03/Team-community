package com.example.dormcommunity.dto;

import com.example.dormcommunity.entity.TeamApplication;
import lombok.Getter;

@Getter
public class TeamApplicationResponseDto {
    private Long id;
    private String applicantUsername;
    private String message;
    private String status;

    public TeamApplicationResponseDto(TeamApplication teamApplication) {
        this.id = teamApplication.getId();
        this.applicantUsername = teamApplication.getApplicant() != null ? teamApplication.getApplicant().getUsername() : "알 수 없음";
        this.message = teamApplication.getMessage();
        this.status = teamApplication.getStatus().name();
    }
}