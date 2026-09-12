package com.example.dormcommunity.repository;

import com.example.dormcommunity.entity.Comment;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
public interface CommentRepository extends  JpaRepository<Comment, Long>{

    //특정 게시글에 달린 댓글 목록을 조회하기 위한 메서드
    List<Comment> findByTeamPostId(Long teamPostId);

}
