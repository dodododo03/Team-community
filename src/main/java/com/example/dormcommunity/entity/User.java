package com.example.dormcommunity.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Getter
@Setter
@NoArgsConstructor
@Table(name = "users")

public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String studentId; // 학번 (예: 20260000)

    @Column(nullable = false)
    private String password; // 이름 (예: 홍길동)

    @Column(nullable = false)
    private String username;

    private String major; // 전공 (예: 컴퓨터공학부)
}