package com.example.dormcommunity.entity;

import jakarta.persistence.*;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Getter
@NoArgsConstructor
@Table(name = "team_posts")
public class TeamPost {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id; //게시글 고유 PK

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Category category; // 모임 카테고리 (팀플, 스터디, 취미, 프로젝트)

    @Column(nullable = false, length = 200)
    private String title; //글 제목

    private String lectureName; // 수업명 (예: 자료구조) - 팀플이 아니면 비워둘 수 있음

    @Column(columnDefinition = "TEXT", nullable = false)
    private String content; // 글 내용

    @Column(length = 100)
    private String schedule; // 일정 (예: 11/18 (월) 19:00, 매주 화요일 저녁)

    @Column(length = 100)
    private String place; // 장소 (예: 도서관 3층, 온라인)

    private LocalDate deadline; // 모집 마감일 (없으면 상시 모집)

    @Column(nullable = false)
    private int maxMembers; // 최대 인원 (작성자 포함)

    private LocalDateTime createdAt = LocalDateTime.now();

    // 작성자 (팀플 조장): 문자열이 아니라 실제 회원과 연결
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "writer_id")
    private User writer;

    @Builder
    public TeamPost(Category category, String title, String lectureName, String content, String schedule,
                    String place, LocalDate deadline, int maxMembers, User writer) {
        this.category = category;
        this.title = title;
        this.lectureName = lectureName;
        this.content = content;
        this.schedule = schedule;
        this.place = place;
        this.deadline = deadline;
        this.maxMembers = maxMembers;
        this.writer = writer;
    }

    //게시글 수정
    public void update(Category category, String title, String lectureName, String content, String schedule,
                       String place, LocalDate deadline, int maxMembers) {
        this.category = category;
        this.title = title;
        this.lectureName = lectureName;
        this.content = content;
        this.schedule = schedule;
        this.place = place;
        this.deadline = deadline;
        this.maxMembers = maxMembers;
    }

    // 이 글의 작성자인지 확인
    public boolean isWrittenBy(Long userId) {
        return writer != null && writer.getId().equals(userId);
    }

    // 모집 마감일이 지났는지 (마감일 당일까지는 모집 중)
    public boolean isDeadlinePassed() {
        return deadline != null && deadline.isBefore(LocalDate.now());
    }
}
