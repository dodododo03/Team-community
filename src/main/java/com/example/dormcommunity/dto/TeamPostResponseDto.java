package com.example.dormcommunity.dto;

import com.example.dormcommunity.entity.TeamPost;
import lombok.Getter;

@Getter
public class TeamPostResponseDto {
    private final String content;
    private  Long id;
    private  String title;
    private  String lectureName; //전공 강의명
    private  String author; // 작성자
    private  int maxMembers;
    private  String authorName; //작성자 이름 또는 학번


    //Entity를 DTO로 변환해 주는 생성자
    public TeamPostResponseDto(TeamPost teamPost){
        this.id = teamPost.getId();
        this.title = teamPost.getTitle();
        this.lectureName = teamPost.getLectureName();
        this.content = teamPost.getContent();
        this.maxMembers = teamPost.getMaxMembers();

        // author(User)가 null이 아닐 때 이름을 가져옴.
        this.authorName = teamPost.getAuthor() !=null ? teamPost.getAuthor() : "알 수 없음";

    }
}
