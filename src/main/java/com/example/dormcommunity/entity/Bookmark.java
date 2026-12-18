package com.example.dormcommunity.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

// 관심 모임 저장(북마크): 한 유저가 같은 글을 두 번 저장할 수 없도록 (user, team_post) 유니크
@Entity
@Getter
@NoArgsConstructor
@Table(name = "bookmarks",
        uniqueConstraints = @UniqueConstraint(columnNames = {"user_id", "team_post_id"}))
public class Bookmark {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id")
    private User user;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "team_post_id")
    private TeamPost teamPost;

    private LocalDateTime createdAt = LocalDateTime.now();

    public Bookmark(User user, TeamPost teamPost) {
        this.user = user;
        this.teamPost = teamPost;
    }
}
