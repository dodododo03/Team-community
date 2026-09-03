package com.example.dormcommunity.dto;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor


public class UserLoginRequestDto {
    private String studentId; //학번 (아이디 역할)
    private String password; // 비밀번호
}
