package com.example.dormcommunity.dto;


import lombok.Getter;
import lombok.NoArgsConstructor;
public class CommentRequestDto {
    private  String content;
    private  String author;

    public Object getAuthor() {
        return author;
    }

    public Object getContent() {
        return content;
    }


}
