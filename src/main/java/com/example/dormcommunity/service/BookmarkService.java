package com.example.dormcommunity.service;

import com.example.dormcommunity.entity.Bookmark;
import com.example.dormcommunity.entity.TeamPost;
import com.example.dormcommunity.entity.User;
import com.example.dormcommunity.exception.NotFoundException;
import com.example.dormcommunity.repository.BookmarkRepository;
import com.example.dormcommunity.repository.TeamPostRepository;
import com.example.dormcommunity.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional
public class BookmarkService {
    private final BookmarkRepository bookmarkRepository;
    private final TeamPostRepository teamPostRepository;
    private final UserRepository userRepository;

    // 관심 모임 저장 (이미 저장했으면 아무 일도 하지 않음)
    public void save(Long postId, Long loginUserId) {
        TeamPost post = teamPostRepository.findById(postId)
                .orElseThrow(() -> new NotFoundException("해당 게시글이 존재하지 않습니다. id=" + postId));
        if (bookmarkRepository.existsByUserIdAndTeamPostId(loginUserId, postId)) {
            return;
        }
        User user = userRepository.findById(loginUserId)
                .orElseThrow(() -> new NotFoundException("해당 유저가 존재하지 않습니다. id=" + loginUserId));
        bookmarkRepository.save(new Bookmark(user, post));
    }

    // 저장 취소 (저장하지 않은 글이어도 오류 없이 끝남)
    public void remove(Long postId, Long loginUserId) {
        bookmarkRepository.deleteByUserIdAndTeamPostId(loginUserId, postId);
    }
}
