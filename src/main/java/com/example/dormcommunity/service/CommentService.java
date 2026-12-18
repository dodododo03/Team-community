package com.example.dormcommunity.service;

import com.example.dormcommunity.dto.CommentRequestDto;
import com.example.dormcommunity.dto.CommentResponseDto;
import com.example.dormcommunity.entity.Comment;
import com.example.dormcommunity.entity.TeamPost;
import com.example.dormcommunity.entity.User;
import com.example.dormcommunity.exception.NotFoundException;
import com.example.dormcommunity.repository.CommentRepository;
import com.example.dormcommunity.repository.TeamPostRepository;
import com.example.dormcommunity.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class CommentService {
    private final CommentRepository commentRepository;
    private final TeamPostRepository teamPostRepository;
    private final UserRepository userRepository;

    //댓글 작성 (작성자 = 로그인한 유저)
    @Transactional
    public Long createComment(Long postId, CommentRequestDto requestDto, Long loginUserId) {
        TeamPost post = teamPostRepository.findById(postId)
                .orElseThrow(() -> new NotFoundException("해당 게시글이 존재하지 않습니다. id=" + postId));
        User writer = userRepository.findById(loginUserId)
                .orElseThrow(() -> new NotFoundException("해당 유저가 존재하지 않습니다. id=" + loginUserId));

        Comment comment = new Comment(requestDto.getContent(), writer, post);
        return commentRepository.save(comment).getId();
    }

    //특정 게시글의 댓글 목록 조회
    @Transactional(readOnly = true)
    public List<CommentResponseDto> getCommentsByPostId(Long postId) {
        if (!teamPostRepository.existsById(postId)) {
            throw new NotFoundException("해당 게시글이 존재하지 않습니다. id=" + postId);
        }
        return commentRepository.findByTeamPostId(postId).stream()
                .map(CommentResponseDto::new)
                .toList();
    }
}
