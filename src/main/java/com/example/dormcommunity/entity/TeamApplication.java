package com.example.dormcommunity.entity;
import jakarta.persistence.*;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Getter @Setter
@NoArgsConstructor
// 한 유저가 같은 글에 두 번 지원할 수 없도록 (team_post, user) 유니크
@Table(name = "team_applications",
        uniqueConstraints = @UniqueConstraint(name = "uk_team_applications_post_user",
                columnNames = {"team_post_id", "user_id"}))
public class TeamApplication {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "team_post_id")
    private TeamPost teamPost; //지원한 모집글


    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id")
    private User applicant; //지원자

    // 잘못된 예
    // @ManyToOne
    // @JoinColumn(name = "user_id")
    // private String message;

    // 올바른 예 (어노테이션 없이 타입만 선언)
    private String message; //지원 한마디 각오

    private LocalDateTime createdAt = LocalDateTime.now(); // 작성 시각

    @Enumerated(EnumType.STRING)
    private ApplicationStatus status = ApplicationStatus.PENDING;
    // PENDING(대기중), ACCEPTED(수락됨), REJECTED(거절됨)

    // 편의상 추가해두면 좋은 생성자
    public TeamApplication(TeamPost teamPost, User applicant, String message) {
        this.teamPost = teamPost;
        this.applicant = applicant;
        this.message = message;
        this.status = ApplicationStatus.PENDING;
    }

    public enum ApplicationStatus{
        PENDING, ACCEPTED, REJECTED
    }
}
