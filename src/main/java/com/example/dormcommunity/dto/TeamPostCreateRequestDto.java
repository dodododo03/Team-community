package com.example.dormcommunity.dto;

import lombok.Getter;
import lombok.NoArgsConstructor;

// 게시글 작성/수정 요청 (작성자는 요청에 담지 않고 로그인 정보에서 가져옴)
@Getter
@NoArgsConstructor
public class TeamPostCreateRequestDto {
    private String title;
    private String content;
    private int maxMembers;
    private String lectureName;
}
