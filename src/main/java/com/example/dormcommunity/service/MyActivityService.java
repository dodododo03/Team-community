package com.example.dormcommunity.service;

import com.example.dormcommunity.dto.MyApplicationResponseDto;
import com.example.dormcommunity.dto.TeamPostResponseDto;
import com.example.dormcommunity.entity.Bookmark;
import com.example.dormcommunity.repository.BookmarkRepository;
import com.example.dormcommunity.repository.TeamApplicationRepository;
import com.example.dormcommunity.repository.TeamPostRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

// 내 활동: 내가 만든 모임, 지원한 모임, 저장한 모임
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class MyActivityService {
    private final TeamPostRepository teamPostRepository;
    private final TeamApplicationRepository applicationRepository;
    private final BookmarkRepository bookmarkRepository;
    private final TeamPostResponseAssembler assembler;

    public List<TeamPostResponseDto> myPosts(Long loginUserId) {
        return assembler.toResponses(teamPostRepository.findByWriterIdOrderByIdDesc(loginUserId), loginUserId);
    }

    public List<MyApplicationResponseDto> myApplications(Long loginUserId) {
        return applicationRepository.findByApplicantIdOrderByIdDesc(loginUserId).stream()
                .map(MyApplicationResponseDto::new)
                .toList();
    }

    public List<TeamPostResponseDto> myBookmarks(Long loginUserId) {
        List<com.example.dormcommunity.entity.TeamPost> posts = bookmarkRepository.findByUserIdOrderByIdDesc(loginUserId)
                .stream().map(Bookmark::getTeamPost).toList();
        return assembler.toResponses(posts, loginUserId);
    }
}
