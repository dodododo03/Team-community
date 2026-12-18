package com.example.dormcommunity.exception;

// 로그인이 필요한 기능을 로그인 없이 호출했을 때 → 401 Unauthorized
public class UnauthorizedException extends RuntimeException {
    public UnauthorizedException(String message) {
        super(message);
    }
}
