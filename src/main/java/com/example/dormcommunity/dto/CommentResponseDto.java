package com.example.dormcommunity.dto;


import com.example.dormcommunity.entity.Comment;
import lombok.Getter;
@Getter
public class CommentResponseDto {
    private Long id;
    private String content;
    private String author; //작성자

    public CommentResponseDto(Comment comment){
        this.id = comment.getId();
        this.content = comment.getContent();
        this.author = comment.getAuthor();
    }

}
