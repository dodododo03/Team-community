package com.example.dormcommunity.dto;

import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@NoArgsConstructor
public class TeamApplicationRequestDto {
    private  Long userId; // 지원하는 유저 Id
    private  String message; //지원 한마디 각오
}
