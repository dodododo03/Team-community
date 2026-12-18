package com.example.dormcommunity.auth;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 컨트롤러 파라미터에 붙이면 현재 로그인한 유저의 id(Long)가 들어온다.
 * 예: public ResponseEntity<Long> createPost(@LoginUser Long userId, ...)
 * 로그인하지 않은 상태로 호출하면 401 Unauthorized 응답.
 * required = false 로 두면 로그인하지 않았을 때 401 대신 null 이 들어온다 (누구나 볼 수 있지만 로그인하면 내 정보가 더해지는 API).
 */
@Target(ElementType.PARAMETER)
@Retention(RetentionPolicy.RUNTIME)
public @interface LoginUser {
    boolean required() default true;
}
