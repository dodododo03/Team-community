package com.example.dormcommunity.dto;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor

//1. 회원 가입
public class UserJoinRequestDto {
    private String studentId; //학번
    private String password; // 비밀번호
    private String username; // 이름
    private String major; //전공

}
