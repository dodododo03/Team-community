package com.example.dormcommunity.dto;

import com.example.dormcommunity.entity.TeamApplication;
import lombok.Getter;

@Getter
public class TeamApplicationResponseDto {
    private Long id;
    private String applicantUsername;
    private String message;
    private String status;

    //생성자 이름이 반드시 클래스명인 TeamaApplicatinResponseDto인지 확인
    public TeamApplicationResponseDto(TeamApplication teamApplication) {
        this.id = teamApplication.getId();
        this.applicantUsername = teamApplication.getApplicant() != null ? teamApplication.getApplicant().getUsername() : "알 수 없음";
        this.message = teamApplication.getMessage();
        this.status = teamApplication.getStatus().name();
    }
}