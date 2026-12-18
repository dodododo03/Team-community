package com.example.dormcommunity.dto;

import java.time.LocalDateTime;

// 모든 에러 응답에 공통으로 쓰는 형식
// 예: {"status":404,"error":"Not Found","message":"해당 게시글이 존재하지 않습니다. id=1","timestamp":"..."}
public record ErrorResponseDto(int status, String error, String message, LocalDateTime timestamp) {

    public ErrorResponseDto(int status, String error, String message) {
        this(status, error, message, LocalDateTime.now());
    }
}
