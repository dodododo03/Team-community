package com.example.dormcommunity.dto;
//클라이언트(Postman)로부터 데이터를 받아올 때 사용할 RequestDTO와,
//클라이언트에 결과를 돌려줄 떄 사용할 RequestDto

import lombok.Getter;
import lombok.NoArgsConstructor;

//DTO 클래스 생성 (요청 및 응답용)
@Getter //접근 제어자
@NoArgsConstructor
public class TeamPostCreateRequestDto {
    private String title;
    private String content;
    private String author;
    private int maxMembers;
    private String lectureName;

    public String getLectureName() {
        return lectureName;
    }
}
