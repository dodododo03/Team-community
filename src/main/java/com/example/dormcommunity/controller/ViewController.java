package com.example.dormcommunity.controller;

import com.example.dormcommunity.auth.SessionConst;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

// 화면(HTML) 페이지 연결. 데이터는 각 화면의 자바스크립트가 /api/... 를 호출해서 채운다.
@Controller
public class ViewController {

    // 홈: 모임 둘러보기 (gatherly 메인 화면)
    @GetMapping("/")
    public String home() {
        return "home";
    }

    // 로그인 (이미 로그인했으면 홈으로)
    @GetMapping("/login")
    public String loginPage(HttpServletRequest request) {
        return isLoggedIn(request) ? "redirect:/" : "login";
    }

    // 회원가입 (이미 로그인했으면 홈으로)
    @GetMapping("/signup")
    public String signupPage(HttpServletRequest request) {
        return isLoggedIn(request) ? "redirect:/" : "signup";
    }

    // 예전 게시판 주소는 홈으로 연결
    @GetMapping("/posts")
    public String postsPage() {
        return "redirect:/";
    }

    // getSession(false): 세션이 없으면 새로 만들지 않음 (비로그인 방문자마다 빈 세션이 생기는 것 방지)
    private boolean isLoggedIn(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        return session != null && session.getAttribute(SessionConst.LOGIN_USER_ID) != null;
    }
}
