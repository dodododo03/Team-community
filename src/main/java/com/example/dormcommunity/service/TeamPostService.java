package com.example.dormcommunity.service;

import com.example.dormcommunity.dto.TeamPostCreateRequestDto;
import com.example.dormcommunity.dto.TeamPostResponseDto;
import com.example.dormcommunity.entity.TeamPost;
import com.example.dormcommunity.repository.TeamPostRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)

public class TeamPostService {
    private final TeamPostRepository teamPostRepository;

    //1. 게시글 작성
    @Transactional
    public Long createPost(TeamPostCreateRequestDto requestDto){
        TeamPost teamPost = TeamPost.builder()
                .title(requestDto.getTitle()) // 글 제목
                .lectureName(requestDto.getLectureName()) //전공 강의명
                .content(requestDto.getContent()) // 글 내용 작성
                .maxMembers(requestDto.getMaxMembers()) //최대 인원
                .build();

        TeamPost savedPost = teamPostRepository.save(teamPost);
        return savedPost.getId();


    }
    //2. 전체 게시글 조회
    public  List<TeamPostResponseDto> getAllPosts(){

        return teamPostRepository.findAll().stream()
                .map(TeamPostResponseDto::new)
                .collect(Collectors.toList());
    }
    //3. 특정 수업 이름으로 게시글 검색
    public List<TeamPostResponseDto> searchByLentureName(String lectureName){

        return teamPostRepository.findByLectureNameContaining(lectureName).stream()
                .map(TeamPostResponseDto::new)
                .collect(Collectors.toList());
    }



    }



