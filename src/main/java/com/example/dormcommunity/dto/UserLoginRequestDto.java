package com.example.dormcommunity.dto;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor

// 로그인
public class UserLoginRequestDto {
    private String studentId; //학번 (아이디 역할)
    private String password; // 비밀번호
}
