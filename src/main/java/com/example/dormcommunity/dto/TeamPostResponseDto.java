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
        this.title = teamPost.getTitle(); //글 제목
        this.lectureName = teamPost.getLectureName(); //강의명
        this.content = teamPost.getContent(); // 글 내용
        this.maxMembers = teamPost.getMaxMembers(); // 최대 멤버

        // author(User)가 null이 아닐 때 이름을 가져옴.
        this.author = teamPost.getAuthor() != null ? teamPost.getAuthor() : "알 수 없음";
        this.authorName = this.author;

    }
}
