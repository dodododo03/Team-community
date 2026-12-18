package com.example.dormcommunity.repository;

import com.example.dormcommunity.entity.Bookmark;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;

public interface BookmarkRepository extends JpaRepository<Bookmark, Long> {
    boolean existsByUserIdAndTeamPostId(Long userId, Long teamPostId);

    void deleteByUserIdAndTeamPostId(Long userId, Long teamPostId);

    // 게시글 삭제 시 그 글의 북마크도 함께 삭제
    void deleteByTeamPostId(Long teamPostId);

    // 목록에 보이는 글들 중 내가 저장한 글의 id 만 한 번에 조회
    @Query("select b.teamPost.id from Bookmark b where b.user.id = :userId and b.teamPost.id in :postIds")
    List<Long> findBookmarkedPostIds(@Param("userId") Long userId, @Param("postIds") Collection<Long> postIds);

    // 내가 저장한 모임 (최근 저장 순, 글과 작성자를 함께 조회)
    @EntityGraph(attributePaths = {"teamPost", "teamPost.writer"})
    List<Bookmark> findByUserIdOrderByIdDesc(Long userId);
}
