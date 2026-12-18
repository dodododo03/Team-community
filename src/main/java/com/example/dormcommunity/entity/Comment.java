package com.example.dormcommunity.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Getter
@NoArgsConstructor
public class Comment {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id; //id

    @Column(nullable = false)
    private String content; //댓글 내용

    // 작성자: 로그인한 회원과 연결
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "writer_id")
    private User writer;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "team_post_id")
    private TeamPost teamPost;

    private LocalDateTime createdAt = LocalDateTime.now(); // 작성 시각


    public Comment(String content, User writer, TeamPost teamPost) {
        this.content = content;
        this.writer = writer;
        this.teamPost = teamPost;
    }
}
