package com.example.dormcommunity.dto;

import com.example.dormcommunity.entity.TeamPost;
import com.example.dormcommunity.entity.User;
import lombok.Getter;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Getter
public class TeamPostResponseDto {
    private final Long id;
    private final String category;        // TEAM_PROJECT 등 (코드값)
    private final String categoryLabel;   // 팀플·조별과제 등 (화면 표시용)
    private final String title;
    private final String lectureName;
    private final String content;
    private final String schedule;
    private final String place;
    private final LocalDate deadline;
    private final boolean closed;         // 모집 마감 여부 (인원이 찼거나 마감일이 지남)
    private final int maxMembers;         // 최대 인원 (작성자 포함)
    private final int joinedCount;        // 현재 인원 = 작성자 1 + 승인된 지원자
    private final List<String> memberNames; // 작성자 + 승인된 지원자 이름
    private final String author;          // 작성자 이름
    private final Long authorId;          // 작성자 회원 id
    private final LocalDateTime createdAt;
    private final boolean bookmarked;     // 로그인한 내가 저장했는지
    private final String myApplicationStatus; // 내 지원 상태 (PENDING/ACCEPTED/REJECTED, 지원 안 했으면 null)

    public TeamPostResponseDto(TeamPost teamPost, List<String> acceptedNames, boolean bookmarked, String myApplicationStatus) {
        this.id = teamPost.getId();
        this.category = teamPost.getCategory().name();
        this.categoryLabel = teamPost.getCategory().getLabel();
        this.title = teamPost.getTitle();
        this.lectureName = teamPost.getLectureName();
        this.content = teamPost.getContent();
        this.schedule = teamPost.getSchedule();
        this.place = teamPost.getPlace();
        this.deadline = teamPost.getDeadline();
        this.maxMembers = teamPost.getMaxMembers();
        this.createdAt = teamPost.getCreatedAt();

        User writer = teamPost.getWriter();
        this.author = writer != null ? writer.getUsername() : "알 수 없음";
        this.authorId = writer != null ? writer.getId() : null;

        List<String> members = new java.util.ArrayList<>();
        members.add(this.author);
        members.addAll(acceptedNames);
        this.memberNames = List.copyOf(members);
        this.joinedCount = members.size();
        this.closed = joinedCount >= maxMembers || teamPost.isDeadlinePassed();

        this.bookmarked = bookmarked;
        this.myApplicationStatus = myApplicationStatus;
    }
}
