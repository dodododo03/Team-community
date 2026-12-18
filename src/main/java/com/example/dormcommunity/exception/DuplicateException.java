package com.example.dormcommunity.exception;

// 이미 존재하는 데이터를 또 만들려고 할 때 (예: 학번 중복) → 409 Conflict
public class DuplicateException extends RuntimeException {
    public DuplicateException(String message) {
        super(message);
    }
}
