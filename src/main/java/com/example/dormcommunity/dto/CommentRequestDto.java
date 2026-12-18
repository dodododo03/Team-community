package com.example.dormcommunity.dto;

import lombok.Getter;
import lombok.NoArgsConstructor;

// 댓글 작성 요청 (작성자는 로그인 정보에서 가져옴)
@Getter
@NoArgsConstructor
public class CommentRequestDto {
    private String content;
}
