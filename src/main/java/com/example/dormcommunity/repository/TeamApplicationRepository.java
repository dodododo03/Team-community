package com.example.dormcommunity.repository;

import com.example.dormcommunity.entity.TeamApplication;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface TeamApplicationRepository extends JpaRepository<TeamApplication, Long> {
    // 특정 모집글에 들어온 지원서 목록 조회
    List<TeamApplication> findByTeamPostId(Long teamPostId);

    // 게시글 삭제 시 해당 게시글의 지원서를 함께 삭제
    void deleteByTeamPostId(Long teamPostId);
}