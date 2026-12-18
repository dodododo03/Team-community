package com.example.dormcommunity.entity;

// 모임 카테고리 (화면에 보여줄 한글 이름을 함께 가짐)
public enum Category {
    TEAM_PROJECT("팀플·조별과제"),
    STUDY("스터디"),
    HOBBY("취미·친목"),
    PROJECT("프로젝트");

    private final String label;

    Category(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
