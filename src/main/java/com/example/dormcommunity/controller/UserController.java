package com.example.dormcommunity.controller;

import com.example.dormcommunity.auth.LoginUser;
import com.example.dormcommunity.auth.SessionConst;
import com.example.dormcommunity.dto.UserJoinRequestDto;
import com.example.dormcommunity.dto.UserLoginRequestDto;
import com.example.dormcommunity.dto.UserResponseDto;
import com.example.dormcommunity.service.UserService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/users")
public class UserController {
    private final UserService userService;

    //1. 회원가입: 가입에 성공하면 바로 로그인 상태가 된다
    // (가입 후 로그인을 따로 요청하면, 두 번째 요청만 실패했을 때 계정은 생겼는데 로그인이 안 된 상태가 됨)
    @PostMapping("/join")
    public ResponseEntity<Long> join(@RequestBody UserJoinRequestDto requestDto, HttpServletRequest request) {
        Long savedId = userService.join(requestDto);
        startLoginSession(request, savedId);
        return ResponseEntity.ok(savedId);
    }

    //2. 로그인: 성공하면 세션에 유저 id 를 저장 (브라우저에는 JSESSIONID 쿠키가 발급됨)
    @PostMapping("/login")
    public ResponseEntity<Long> login(@RequestBody UserLoginRequestDto requestDto, HttpServletRequest request) {
        Long userId = userService.login(requestDto);
        startLoginSession(request, userId);
        return ResponseEntity.ok(userId);
    }

    // 로그인 전 세션을 버리고 새 세션 발급 (세션 고정 공격 방지)
    private void startLoginSession(HttpServletRequest request, Long userId) {
        HttpSession oldSession = request.getSession(false);
        if (oldSession != null) {
            oldSession.invalidate();
        }
        HttpSession session = request.getSession(true);
        session.setAttribute(SessionConst.LOGIN_USER_ID, userId);
    }

    //3. 로그아웃: 세션 삭제
    @PostMapping("/logout")
    public ResponseEntity<Void> logout(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        if (session != null) {
            session.invalidate();
        }
        return ResponseEntity.ok().build();
    }

    //4. 내 정보 조회 (로그인 필요)
    @GetMapping("/me")
    public ResponseEntity<UserResponseDto> me(@LoginUser Long userId) {
        return ResponseEntity.ok(userService.getUser(userId));
    }
}
