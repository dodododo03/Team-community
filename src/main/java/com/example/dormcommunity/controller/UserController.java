package com.example.dormcommunity.controller;
import com.example.dormcommunity.dto.UserJoinRequestDto;
import com.example.dormcommunity.dto.UserLoginRequestDto;
import com.example.dormcommunity.entity.User;
import com.example.dormcommunity.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Optional;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/users")
public class UserController {
    private  final UserService userService;

    //1. 회원가입
    @PostMapping("/join")
    public ResponseEntity<Long> join(@RequestBody UserJoinRequestDto requestDto){
        Long savedId = userService.join(requestDto);
                return ResponseEntity.ok(savedId);

    }
    //2. 로그인
    @PostMapping("/login")
    public ResponseEntity<Long> login(@RequestBody UserLoginRequestDto requestDto) {
        Long userId = userService.login(requestDto);
        return ResponseEntity.ok(userId);
    }
}
