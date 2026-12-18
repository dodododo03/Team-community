package com.example.dormcommunity.repository;

import com.example.dormcommunity.entity.TeamPost;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.List;

// 목록 조회 메서드는 작성자(writer)를 한 번의 쿼리로 같이 가져옴 (글마다 유저 조회 쿼리가 나가는 N+1 문제 방지)
public interface TeamPostRepository extends JpaRepository<TeamPost, Long> {

    // 전체 목록 (최신 글 먼저)
    @EntityGraph(attributePaths = "writer")
    List<TeamPost> findAllByOrderByIdDesc();

    // 수업 이름으로 모집글 목록 검색
    @EntityGraph(attributePaths = "writer")
    List<TeamPost> findByLectureNameContaining(String lectureName);

    // 내가 쓴 글
    @EntityGraph(attributePaths = "writer")
    List<TeamPost> findByWriterIdOrderByIdDesc(Long writerId);

    // 최근 글 5개 (최근 활동 표시용)
    @EntityGraph(attributePaths = "writer")
    List<TeamPost> findTop5ByOrderByCreatedAtDesc();

    long countByCreatedAtAfter(LocalDateTime since);
}
