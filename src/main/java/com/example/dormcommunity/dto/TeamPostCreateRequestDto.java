package com.example.dormcommunity.dto;

import com.example.dormcommunity.entity.Category;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

// 게시글 작성/수정 요청 (작성자는 요청에 담지 않고 로그인 정보에서 가져옴)
@Getter
@NoArgsConstructor
public class TeamPostCreateRequestDto {
    private Category category;     // TEAM_PROJECT, STUDY, HOBBY, PROJECT
    private String title;
    private String content;
    private String lectureName;    // 선택
    private String schedule;       // 선택 (예: "11/18 (월) 19:00")
    private String place;          // 선택 (예: "도서관 3층")
    private LocalDate deadline;    // 선택 (예: "2026-12-31")
    private int maxMembers;        // 작성자 포함 인원
}
