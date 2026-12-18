package com.example.dormcommunity.dto;

import com.example.dormcommunity.entity.Comment;
import com.example.dormcommunity.entity.User;
import lombok.Getter;

import java.time.LocalDateTime;

@Getter
public class CommentResponseDto {
    private final Long id;
    private final String content;
    private final String author;  //작성자 이름
    private final Long authorId;  //작성자 회원 id
    private final LocalDateTime createdAt;

    public CommentResponseDto(Comment comment) {
        this.id = comment.getId();
        this.content = comment.getContent();
        User writer = comment.getWriter();
        this.author = writer != null ? writer.getUsername() : "알 수 없음";
        this.authorId = writer != null ? writer.getId() : null;
        this.createdAt = comment.getCreatedAt();
    }
}
