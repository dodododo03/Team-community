package com.example.dormcommunity.service;

import com.example.dormcommunity.dto.UserJoinRequestDto;
import com.example.dormcommunity.dto.UserLoginRequestDto;
import com.example.dormcommunity.entity.User;
import com.example.dormcommunity.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class UserService {

    private final UserRepository userRepository;

    @Transactional
    public Long join(UserJoinRequestDto requestDto) {
        // 중복 학번 체크
        userRepository.findByStudentId(requestDto.getStudentId())
                .ifPresent(m -> {
                    throw new IllegalStateException("이미 존재하는 학번입니다.");
                });

        User user = new User();
        user.setStudentId(requestDto.getStudentId());
        user.setPassword(requestDto.getPassword());
        user.setUsername(requestDto.getUsername());
        user.setMajor(requestDto.getMajor());

        userRepository.save(user);
        return user.getId();

    }
    public Long login(UserLoginRequestDto requestDto) {
        User user = userRepository.findByStudentId(requestDto.getStudentId())
                .orElseThrow(() -> new IllegalArgumentException("존재하지 않는 학번입니다."));

        if (!user.getPassword().equals(requestDto.getPassword())) {
            throw new IllegalArgumentException("비밀번호가 일치하지 않습니다.");
        }

        return user.getId();

    }
}