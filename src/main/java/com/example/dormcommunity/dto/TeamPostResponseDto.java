package com.example.dormcommunity.dto;

import com.example.dormcommunity.entity.TeamPost;
import com.example.dormcommunity.entity.User;
import lombok.Getter;

import java.time.LocalDateTime;

@Getter
public class TeamPostResponseDto {
    private final Long id;
    private final String title;
    private final String lectureName; //전공 강의명
    private final String content;
    private final int maxMembers;
    private final String author;   // 작성자 이름
    private final Long authorId;   // 작성자 회원 id (본인 글인지 화면에서 확인할 때 사용)
    private final LocalDateTime createdAt;

    //Entity를 DTO로 변환해 주는 생성자
    public TeamPostResponseDto(TeamPost teamPost) {
        this.id = teamPost.getId();
        this.title = teamPost.getTitle();
        this.lectureName = teamPost.getLectureName();
        this.content = teamPost.getContent();
        this.maxMembers = teamPost.getMaxMembers();
        this.createdAt = teamPost.getCreatedAt();

        User writer = teamPost.getWriter();
        this.author = writer != null ? writer.getUsername() : "알 수 없음";
        this.authorId = writer != null ? writer.getId() : null;
    }
}
