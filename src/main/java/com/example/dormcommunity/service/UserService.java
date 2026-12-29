package com.example.dormcommunity.service;

import com.example.dormcommunity.dto.UserJoinRequestDto;
import com.example.dormcommunity.dto.UserLoginRequestDto;
import com.example.dormcommunity.dto.UserResponseDto;
import com.example.dormcommunity.entity.User;
import com.example.dormcommunity.repository.UserRepository;
import com.example.dormcommunity.exception.DuplicateException;
import com.example.dormcommunity.exception.LoginFailedException;
import com.example.dormcommunity.exception.NotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    // 입력 길이 제한 (DB 컬럼 크기 초과로 인한 500 방지. BCrypt 는 72바이트까지만 처리 가능)
    private static final int STUDENT_ID_MAX = 20;
    private static final int USERNAME_MAX = 30;
    private static final int MAJOR_MAX = 50;
    private static final int PASSWORD_MIN = 4;
    private static final int PASSWORD_MAX_BYTES = 72;

    @Transactional
    public Long join(UserJoinRequestDto requestDto) {
        // 앞뒤 공백 제거 (" 20260001 " 과 "20260001" 이 다른 계정이 되는 것 방지)
        String studentId = trim(requestDto.getStudentId());
        String username = trim(requestDto.getUsername());
        String major = trim(requestDto.getMajor());
        String password = requestDto.getPassword();

        if (isBlank(studentId) || isBlank(username) || isBlank(password)) {
            throw new IllegalArgumentException("학번, 이름, 비밀번호를 모두 입력해주세요.");
        }
        if (studentId.length() > STUDENT_ID_MAX || studentId.chars().anyMatch(Character::isWhitespace)) {
            throw new IllegalArgumentException("학번은 공백 없이 " + STUDENT_ID_MAX + "자 이하로 입력해주세요.");
        }
        if (username.length() > USERNAME_MAX) {
            throw new IllegalArgumentException("이름은 " + USERNAME_MAX + "자 이하로 입력해주세요.");
        }
        if (major != null && major.length() > MAJOR_MAX) {
            throw new IllegalArgumentException("전공은 " + MAJOR_MAX + "자 이하로 입력해주세요.");
        }
        if (password.length() < PASSWORD_MIN) {
            throw new IllegalArgumentException("비밀번호는 " + PASSWORD_MIN + "자 이상으로 입력해주세요.");
        }
        if (password.getBytes(StandardCharsets.UTF_8).length > PASSWORD_MAX_BYTES) {
            throw new IllegalArgumentException("비밀번호가 너무 깁니다. (영문 기준 " + PASSWORD_MAX_BYTES + "자 이하)");
        }
        // 중복 학번 체크
        userRepository.findByStudentId(studentId)
                .ifPresent(m -> {
                    throw new DuplicateException("이미 존재하는 학번입니다.");
                });

        User user = new User();
        user.setStudentId(studentId);
        user.setPassword(passwordEncoder.encode(password)); // 평문 대신 BCrypt 해시 저장
        user.setUsername(username);
        user.setMajor(isBlank(major) ? null : major);

        userRepository.save(user);
        return user.getId();

    }
    public Long login(UserLoginRequestDto requestDto) {
        String studentId = trim(requestDto.getStudentId());
        String password = requestDto.getPassword();
        if (isBlank(studentId) || isBlank(password)) {
            throw new IllegalArgumentException("학번과 비밀번호를 입력해주세요.");
        }
        // 72바이트를 넘는 비밀번호는 가입될 수 없으므로 BCrypt 에 넘기지 않고 바로 실패 처리
        if (password.getBytes(StandardCharsets.UTF_8).length > PASSWORD_MAX_BYTES) {
            throw new LoginFailedException("학번 또는 비밀번호가 일치하지 않습니다.");
        }
        User user = userRepository.findByStudentId(studentId)
                // 학번이 없는지 비밀번호가 틀렸는지 구분해서 알려주면 가입된 학번을 알아낼 수 있으므로 같은 메시지 사용
                .orElseThrow(() -> new LoginFailedException("학번 또는 비밀번호가 일치하지 않습니다."));

        // 입력한 비밀번호와 저장된 해시를 비교
        if (!passwordEncoder.matches(password, user.getPassword())) {
            throw new LoginFailedException("학번 또는 비밀번호가 일치하지 않습니다.");
        }

        return user.getId();

    }

    // 내 정보 조회
    public UserResponseDto getUser(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new NotFoundException("해당 유저가 존재하지 않습니다. id=" + userId));
        return new UserResponseDto(user);
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    private String trim(String value) {
        return value == null ? null : value.strip();
    }
}
