package com.example.dormcommunity.exception;

// 요청한 데이터(게시글, 유저, 지원서 등)가 없을 때 → 404 Not Found
public class NotFoundException extends RuntimeException {
    public NotFoundException(String message) {
        super(message);
    }
}
