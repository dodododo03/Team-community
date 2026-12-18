package com.example.dormcommunity.repository;

import com.example.dormcommunity.entity.Comment;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface CommentRepository extends JpaRepository<Comment, Long> {
    //특정 게시글에 달린 댓글 목록 조회 (작성자를 함께 가져옴)
    @EntityGraph(attributePaths = "writer")
    List<Comment> findByTeamPostId(Long teamPostId);

    //게시글 삭제 시 해당 게시글의 댓글을 함께 삭제
    void deleteByTeamPostId(Long teamPostId);
}
