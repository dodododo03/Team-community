package com.example.dormcommunity.dto;

import com.example.dormcommunity.entity.User;
import lombok.Getter;

// 유저 정보 응답 (비밀번호는 절대 포함하지 않음)
@Getter
public class UserResponseDto {
    private final Long id;
    private final String studentId;
    private final String username;
    private final String major;

    public UserResponseDto(User user) {
        this.id = user.getId();
        this.studentId = user.getStudentId();
        this.username = user.getUsername();
        this.major = user.getMajor();
    }
}
