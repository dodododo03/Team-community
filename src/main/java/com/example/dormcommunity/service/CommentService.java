package com.example.dormcommunity.service;


import com.example.dormcommunity.dto.CommentRequestDto;
import com.example.dormcommunity.dto.CommentResponseDto;
import com.example.dormcommunity.entity.Comment;
import com.example.dormcommunity.entity.TeamPost;
import com.example.dormcommunity.repository.CommentRepository;
import com.example.dormcommunity.repository.TeamPostRepository;
import com.example.dormcommunity.exception.NotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class CommentService {
    private final CommentRepository commentRepository;
    private final TeamPostRepository teamPostRepository;

    //댓글 작성
    @Transactional
    public Long createComment(Long postId, CommentRequestDto requestDto) {
        TeamPost post = teamPostRepository.findById(postId)
                .orElseThrow(() -> new NotFoundException("해당 게시글이 존재하지 않습니다. id=" + postId));
        Comment comment = new Comment(requestDto.getContent(), requestDto.getAuthor(), post);
        Comment saveComment = commentRepository.save(comment);
        return saveComment.getId();
    }

    //특정 게실글의 댓글 목록 조회
    @Transactional(readOnly = true)
    public List<CommentResponseDto> getCommentsByPostId(Long postId) {
        List<Comment> comments = commentRepository.findByTeamPostId(postId);
        return comments.stream()
                .map(CommentResponseDto::new)
                .collect(Collectors.toList());
    }
}



