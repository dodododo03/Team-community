package com.example.dormcommunity.exception;

// 로그인 실패 (학번이 없거나 비밀번호가 틀림) → 401 Unauthorized
public class LoginFailedException extends RuntimeException {
    public LoginFailedException(String message) {
        super(message);
    }
}
