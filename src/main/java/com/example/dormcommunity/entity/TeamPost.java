package com.example.dormcommunity.entity;

import jakarta.persistence.*;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import java.time.LocalDateTime;

@Entity
@Getter @Setter
@NoArgsConstructor
@Table(name = "team_posts")
public class TeamPost {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private  Long id; //게시글 고유 PK

    @Column(nullable = false, length=200)
    private  String title; //글 제목

    @Column(nullable = false)
    private  String lectureName; // 수업명 (예: 자료구조)

    @Column(columnDefinition = "TEXT", nullable = false)
    private String content; // 글 내용



    @Column(nullable = false)
    private  int maxMembers; //최대 모집 인원(첫글자 소문자 관례)

    private  LocalDateTime createdAt = LocalDateTime.now();


    private  String author; //작성자 (팀플 조장) (User 엔티티와 연관관계 o)

    @Builder
    public  TeamPost(String title, String lectureName, String content, int maxMembers, String author){
        this.title = title;
        this.lectureName = lectureName;
        this.content = content;
        this.maxMembers = maxMembers;
        this.author = author;
    }

    //게시글 수정 기능을 위한 메서드
    public void update(String title, String content){
        this.title = title;
        this.content = content;
        this.lectureName = lectureName;
        this.maxMembers =maxMembers;
    }

    public void update(String title, String content, String lectureName, int maxMembers) {

        this.title = title;
        this.content =content;
        this.lectureName = lectureName;
        this.maxMembers = maxMembers;
    }

}
