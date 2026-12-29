package com.example.dormcommunity.repository;

import com.example.dormcommunity.entity.TeamApplication;
import com.example.dormcommunity.entity.TeamApplication.ApplicationStatus;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface TeamApplicationRepository extends JpaRepository<TeamApplication, Long> {
    // 특정 모집글에 들어온 지원서 목록 조회 (지원자를 함께 가져옴)
    @EntityGraph(attributePaths = "applicant")
    List<TeamApplication> findByTeamPostId(Long teamPostId);

    // 지원서가 달린 글의 id 만 조회 (지원서를 읽기 전에 글부터 잠그기 위해 사용)
    @Query("select a.teamPost.id from TeamApplication a where a.id = :id")
    Optional<Long> findTeamPostIdById(@Param("id") Long id);

    // 같은 글에 이미 지원했는지 확인
    boolean existsByTeamPostIdAndApplicantId(Long teamPostId, Long applicantId);

    // 게시글 삭제 시 해당 게시글의 지원서를 함께 삭제
    void deleteByTeamPostId(Long teamPostId);

    // 글의 승인된 인원 수
    long countByTeamPostIdAndStatus(Long teamPostId, ApplicationStatus status);

    // 여러 글의 승인된 지원서를 한 번에 조회 (참여 인원/멤버 이름 표시용)
    @EntityGraph(attributePaths = "applicant")
    List<TeamApplication> findByTeamPostIdInAndStatus(Collection<Long> teamPostIds, ApplicationStatus status);

    // 여러 글에 대한 내 지원 내역 (내 지원 상태 표시용)
    List<TeamApplication> findByApplicantIdAndTeamPostIdIn(Long applicantId, Collection<Long> teamPostIds);

    // 내가 지원한 모임 (최근 지원 순)
    @EntityGraph(attributePaths = {"teamPost"})
    List<TeamApplication> findByApplicantIdOrderByIdDesc(Long applicantId);

    // 최근 지원 5개 (최근 활동 표시용)
    @EntityGraph(attributePaths = {"applicant", "teamPost"})
    List<TeamApplication> findTop5ByOrderByCreatedAtDesc();

    long countByCreatedAtAfter(LocalDateTime since);

    // 최근 올라온 글 중 지원이 가장 많은 글 id (이번 주 인기 모임)
    @Query("select a.teamPost.id from TeamApplication a where a.teamPost.createdAt >= :since " +
            "group by a.teamPost.id order by count(a) desc, a.teamPost.id desc")
    List<Long> findPopularPostIdsSince(@Param("since") LocalDateTime since);
}
