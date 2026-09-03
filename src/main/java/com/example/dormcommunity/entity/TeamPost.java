package com.example.dormcommunity.entity;

import jakarta.persistence.*;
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
    private  Long id;

    @Column(nullable = false)
    private  String title; //글 제목

    @Column(nullable = false)
    private  String lectureName; // 수업명 (예: 자료구조, 환경윤리)

    @Column(columnDefinition = "TEXT", nullable = false)
    private String content; // 글 내용

    @Column(nullable = false)
    private  int MaxMembers; //최대 모집 인원

    private  LocalDateTime createdAt = LocalDateTime.now();

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id")

    private  User author; //작성자 (팀플 조장)

}
