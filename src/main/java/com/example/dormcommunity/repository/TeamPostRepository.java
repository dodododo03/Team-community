package com.example.dormcommunity.repository;

import com.example.dormcommunity.entity.TeamPost;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface TeamPostRepository extends JpaRepository<TeamPost, Long> {
    // 수업 이름으로 모집글 목록 검색

    List<TeamPost> findByLectureNameContaining(String lectureName);

    //기본적인 CRUD (저장, 조회, 삭제 등) 기능이 JpaRepositoty에 내장됨.
}