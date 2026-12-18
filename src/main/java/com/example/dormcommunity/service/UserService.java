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

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    @Transactional
    public Long join(UserJoinRequestDto requestDto) {
        if (isBlank(requestDto.getStudentId()) || isBlank(requestDto.getUsername()) || isBlank(requestDto.getPassword())) {
            throw new IllegalArgumentException("학번, 이름, 비밀번호를 모두 입력해주세요.");
        }
        if (requestDto.getPassword().length() < 4) {
            throw new IllegalArgumentException("비밀번호는 4자 이상으로 입력해주세요.");
        }
        // 중복 학번 체크
        userRepository.findByStudentId(requestDto.getStudentId())
                .ifPresent(m -> {
                    throw new DuplicateException("이미 존재하는 학번입니다.");
                });

        User user = new User();
        user.setStudentId(requestDto.getStudentId());
        user.setPassword(passwordEncoder.encode(requestDto.getPassword())); // 평문 대신 BCrypt 해시 저장
        user.setUsername(requestDto.getUsername());
        user.setMajor(requestDto.getMajor());

        userRepository.save(user);
        return user.getId();

    }
    public Long login(UserLoginRequestDto requestDto) {
        User user = userRepository.findByStudentId(requestDto.getStudentId())
                // 학번이 없는지 비밀번호가 틀렸는지 구분해서 알려주면 가입된 학번을 알아낼 수 있으므로 같은 메시지 사용
                .orElseThrow(() -> new LoginFailedException("학번 또는 비밀번호가 일치하지 않습니다."));

        // 입력한 비밀번호와 저장된 해시를 비교
        if (!passwordEncoder.matches(requestDto.getPassword(), user.getPassword())) {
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
}
