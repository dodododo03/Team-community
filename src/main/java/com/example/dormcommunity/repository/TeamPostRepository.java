package com.example.dormcommunity.repository;

import com.example.dormcommunity.entity.TeamPost;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface TeamPostRepository extends JpaRepository<TeamPost, Long> {

    // 목록 조회 시 작성자(writer)를 한 번의 쿼리로 같이 가져옴 (글마다 유저 조회 쿼리가 나가는 N+1 문제 방지)
    @Override
    @EntityGraph(attributePaths = "writer")
    List<TeamPost> findAll();

    // 수업 이름으로 모집글 목록 검색
    @EntityGraph(attributePaths = "writer")
    List<TeamPost> findByLectureNameContaining(String lectureName);
}
