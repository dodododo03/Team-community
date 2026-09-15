package com.example.dormcommunity.controller;


import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class ViewVontroller {
    //로그인 페이지 렌더링

    //로그인 페이지
    @GetMapping("/loing")
    public String loginPase(){
        return "login"; //templates/login.html을 바라봄.
    }

    // 팀 모집 게시판 목록 페이지
    @GetMapping("/posts")
    public String postsPage() {
        return "posts"; // templates/posts.html을 바라봄
    }
}
