package com.example.dormcommunity.entity;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Getter @Setter
@NoArgsConstructor
@Table(name = "project_rooms")
public class ProjectRoom {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String roomName; // 팀플 방 이름 (예: 자료구조 A팀 프로젝트)

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "team_post_id")
    private TeamPost teamPost; // 어떤 모집글에서 파생된 방인지



}
