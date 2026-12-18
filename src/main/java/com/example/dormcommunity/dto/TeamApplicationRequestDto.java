package com.example.dormcommunity.dto;

import lombok.Getter;
import lombok.NoArgsConstructor;

// 팀 지원 요청 (지원자는 로그인 정보에서 가져옴)
@Getter
@NoArgsConstructor
public class TeamApplicationRequestDto {
    private String message; //지원 한마디 각오
}
