package com.example.dormcommunity.entity;

import jakarta.persistence.*;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import java.time.LocalDateTime;

@Entity
@Getter
@NoArgsConstructor
@Table(name = "team_posts")
public class TeamPost {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id; //게시글 고유 PK

    @Column(nullable = false, length = 200)
    private String title; //글 제목

    @Column(nullable = false)
    private String lectureName; // 수업명 (예: 자료구조)

    @Column(columnDefinition = "TEXT", nullable = false)
    private String content; // 글 내용

    @Column(nullable = false)
    private int maxMembers; //최대 모집 인원

    private LocalDateTime createdAt = LocalDateTime.now();

    // 작성자 (팀플 조장): 문자열이 아니라 실제 회원과 연결
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "writer_id")
    private User writer;

    @Builder
    public TeamPost(String title, String lectureName, String content, int maxMembers, User writer) {
        this.title = title;
        this.lectureName = lectureName;
        this.content = content;
        this.maxMembers = maxMembers;
        this.writer = writer;
    }

    //게시글 수정
    public void update(String title, String content, String lectureName, int maxMembers) {
        this.title = title;
        this.content = content;
        this.lectureName = lectureName;
        this.maxMembers = maxMembers;
    }

    // 이 글의 작성자인지 확인
    public boolean isWrittenBy(Long userId) {
        return writer != null && writer.getId().equals(userId);
    }
}
