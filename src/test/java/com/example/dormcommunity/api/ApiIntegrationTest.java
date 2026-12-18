package com.example.dormcommunity.api;

import com.example.dormcommunity.entity.User;
import com.example.dormcommunity.repository.CommentRepository;
import com.example.dormcommunity.repository.TeamApplicationRepository;
import com.example.dormcommunity.repository.TeamPostRepository;
import com.example.dormcommunity.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * 실제 HTTP 요청 흐름(Controller → Service → Repository → DB)으로 API를 검증하는 통합 테스트.
 * 트랜잭션 롤백 없이 실제로 DB에 반영되는지 확인하기 위해 @Transactional 을 붙이지 않는다.
 * 로그인이 필요한 API는 로그인 후 받은 세션(MockHttpSession)을 요청에 실어 보낸다.
 */
@SpringBootTest
@AutoConfigureMockMvc
class ApiIntegrationTest {

    @Autowired MockMvc mockMvc;
    @Autowired TeamPostRepository teamPostRepository;
    @Autowired CommentRepository commentRepository;
    @Autowired TeamApplicationRepository teamApplicationRepository;
    @Autowired UserRepository userRepository;

    @BeforeEach
    void cleanUp() {
        commentRepository.deleteAll();
        teamApplicationRepository.deleteAll();
        teamPostRepository.deleteAll();
        userRepository.deleteAll();
    }

    // ===== 도우미 메서드 =====

    private Long joinUser(String studentId, String username) throws Exception {
        String body = """
                {"studentId":"%s","password":"pw1234","username":"%s","major":"컴퓨터공학"}
                """.formatted(studentId, username);
        String id = mockMvc.perform(post("/api/users/join").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return Long.valueOf(id);
    }

    private MockHttpSession login(String studentId) throws Exception {
        return (MockHttpSession) mockMvc.perform(post("/api/users/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"studentId\":\"%s\",\"password\":\"pw1234\"}".formatted(studentId)))
                .andExpect(status().isOk())
                .andReturn().getRequest().getSession(false);
    }

    // 가입 + 로그인을 한 번에
    private MockHttpSession joinAndLogin(String studentId, String username) throws Exception {
        joinUser(studentId, username);
        return login(studentId);
    }

    private Long createPost(MockHttpSession session, String title) throws Exception {
        String body = """
                {"title":"%s","content":"같이 프로젝트 하실 분","maxMembers":4,"lectureName":"자료구조"}
                """.formatted(title);
        String id = mockMvc.perform(post("/api/posts").session(session)
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return Long.valueOf(id);
    }

    private Long apply(MockHttpSession session, Long postId) throws Exception {
        String id = mockMvc.perform(post("/api/posts/{postId}/applications", postId).session(session)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"message\":\"열심히 하겠습니다\"}"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return Long.valueOf(id);
    }

    // ===== 회원 / 로그인 =====

    @Test
    @DisplayName("로그인하면 세션이 생기고 /me 로 내 정보를 볼 수 있으며, 로그아웃하면 다시 401")
    void loginSessionAndLogout() throws Exception {
        Long userId = joinUser("20260001", "홍길동");
        MockHttpSession session = login("20260001");

        mockMvc.perform(get("/api/users/me").session(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(userId))
                .andExpect(jsonPath("$.username").value("홍길동"))
                .andExpect(jsonPath("$.password").doesNotExist()); // 비밀번호는 응답에 절대 포함되지 않음

        mockMvc.perform(post("/api/users/logout").session(session))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/users/me"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("로그인이 필요합니다."));
    }

    @Test
    @DisplayName("비밀번호는 평문이 아닌 BCrypt 해시로 저장된다")
    void passwordIsStoredHashed() throws Exception {
        Long userId = joinUser("20260002", "홍길동");

        User saved = userRepository.findById(userId).orElseThrow();
        assertThat(saved.getPassword()).isNotEqualTo("pw1234");
        assertThat(saved.getPassword()).startsWith("$2"); // BCrypt 해시 형식
    }

    @Test
    @DisplayName("틀린 비밀번호든 없는 학번이든 같은 401 메시지가 반환된다")
    void loginFailures() throws Exception {
        joinUser("20260003", "홍길동");

        mockMvc.perform(post("/api/users/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"studentId\":\"20260003\",\"password\":\"wrong-pw\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.message").value("학번 또는 비밀번호가 일치하지 않습니다."));

        mockMvc.perform(post("/api/users/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"studentId\":\"99999999\",\"password\":\"pw1234\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("학번 또는 비밀번호가 일치하지 않습니다."));
    }

    @Test
    @DisplayName("이미 가입된 학번으로 가입하면 409가 반환된다")
    void duplicateJoinReturnsConflict() throws Exception {
        joinUser("20260004", "홍길동");

        mockMvc.perform(post("/api/users/join").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"studentId\":\"20260004\",\"password\":\"pw\",\"username\":\"김철수\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("이미 존재하는 학번입니다."));
    }

    // ===== 게시글 =====

    @Test
    @DisplayName("로그인하지 않으면 글/댓글/지원 작성이 401로 막힌다")
    void writeRequiresLogin() throws Exception {
        MockHttpSession writer = joinAndLogin("20260010", "김철수");
        Long postId = createPost(writer, "자료구조 팀원 모집");

        mockMvc.perform(post("/api/posts").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"t\",\"content\":\"c\",\"maxMembers\":4,\"lectureName\":\"l\"}"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(post("/api/posts/{postId}/comments", postId).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"content\":\"댓글\"}"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(post("/api/posts/{postId}/applications", postId).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"message\":\"지원\"}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("게시글 작성자는 요청 값이 아니라 로그인한 유저로 저장된다")
    void createPost_writerIsLoginUser() throws Exception {
        Long userId = joinUser("20260011", "김철수");
        MockHttpSession session = login("20260011");

        // 요청에 author 를 넣어도 무시되고 로그인한 유저가 작성자가 됨
        String id = mockMvc.perform(post("/api/posts").session(session).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"제목\",\"content\":\"내용\",\"maxMembers\":4,\"lectureName\":\"자료구조\",\"author\":\"사칭\"}"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        mockMvc.perform(get("/api/posts/{id}", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("제목"))
                .andExpect(jsonPath("$.author").value("김철수"))
                .andExpect(jsonPath("$.authorId").value(userId));
    }

    @Test
    @DisplayName("전체 조회, 강의명 검색, 작성자의 수정이 동작한다")
    void readSearchUpdate() throws Exception {
        MockHttpSession writer = joinAndLogin("20260012", "김철수");
        Long postId = createPost(writer, "자료구조 팀원 모집");

        mockMvc.perform(get("/api/posts"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].author").value("김철수"));

        mockMvc.perform(get("/api/posts/search").param("lectureName", "자료"))
                .andExpect(jsonPath("$", hasSize(1)));
        mockMvc.perform(get("/api/posts/search").param("lectureName", "운영체제"))
                .andExpect(jsonPath("$", hasSize(0)));

        String update = """
                {"title":"수정된 제목","content":"수정된 내용","maxMembers":5,"lectureName":"알고리즘"}
                """;
        mockMvc.perform(put("/api/posts/{id}", postId).session(writer)
                        .contentType(MediaType.APPLICATION_JSON).content(update))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/posts/{id}", postId))
                .andExpect(jsonPath("$.title").value("수정된 제목"))
                .andExpect(jsonPath("$.lectureName").value("알고리즘"))
                .andExpect(jsonPath("$.maxMembers").value(5));
    }

    @Test
    @DisplayName("다른 사람의 글은 수정/삭제할 수 없다 (403)")
    void onlyWriterCanUpdateOrDelete() throws Exception {
        MockHttpSession writer = joinAndLogin("20260013", "김철수");
        MockHttpSession other = joinAndLogin("20260014", "이영희");
        Long postId = createPost(writer, "자료구조 팀원 모집");

        mockMvc.perform(put("/api/posts/{id}", postId).session(other).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"해킹\",\"content\":\"c\",\"maxMembers\":4,\"lectureName\":\"l\"}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message").value("본인이 작성한 글만 수정할 수 있습니다."));
        mockMvc.perform(delete("/api/posts/{id}", postId).session(other))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/posts/{id}", postId))
                .andExpect(jsonPath("$.title").value("자료구조 팀원 모집")); // 그대로 남아 있음
    }

    // ===== 댓글 =====

    @Test
    @DisplayName("댓글 작성자는 로그인한 유저로 저장되고 조회된다")
    void createAndReadComment() throws Exception {
        MockHttpSession writer = joinAndLogin("20260020", "김철수");
        Long commenterId = joinUser("20260021", "이영희");
        MockHttpSession commenter = login("20260021");
        Long postId = createPost(writer, "자료구조 팀원 모집");

        mockMvc.perform(post("/api/posts/{postId}/comments", postId).session(commenter)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"content\":\"저 참여하고 싶어요!\"}"))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/posts/{postId}/comments", postId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].content").value("저 참여하고 싶어요!"))
                .andExpect(jsonPath("$[0].author").value("이영희"))
                .andExpect(jsonPath("$[0].authorId").value(commenterId));
    }

    // ===== 팀 지원 =====

    @Test
    @DisplayName("지원 → 작성자가 지원자 목록 조회 → 작성자가 승인")
    void applyListAndAccept() throws Exception {
        MockHttpSession writer = joinAndLogin("20260030", "김철수");
        MockHttpSession applicant = joinAndLogin("20260031", "홍길동");
        Long postId = createPost(writer, "자료구조 팀원 모집");

        Long appId = apply(applicant, postId);

        mockMvc.perform(get("/api/posts/{postId}/applications", postId).session(writer))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].applicantUsername").value("홍길동"))
                .andExpect(jsonPath("$[0].status").value("PENDING"));

        mockMvc.perform(put("/api/applications/{id}/status", appId).session(writer).param("status", "accepted"))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/posts/{postId}/applications", postId).session(writer))
                .andExpect(jsonPath("$[0].status").value("ACCEPTED"));
    }

    @Test
    @DisplayName("지원자는 지원자 목록을 보거나 스스로 승인할 수 없다 (403)")
    void onlyWriterCanManageApplications() throws Exception {
        MockHttpSession writer = joinAndLogin("20260032", "김철수");
        MockHttpSession applicant = joinAndLogin("20260033", "홍길동");
        Long postId = createPost(writer, "자료구조 팀원 모집");
        Long appId = apply(applicant, postId);

        mockMvc.perform(get("/api/posts/{postId}/applications", postId).session(applicant))
                .andExpect(status().isForbidden());
        mockMvc.perform(put("/api/applications/{id}/status", appId).session(applicant).param("status", "ACCEPTED"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message").value("모집글 작성자만 지원을 승인하거나 거절할 수 있습니다."));
    }

    @Test
    @DisplayName("본인 글 지원은 400, 같은 글 중복 지원은 409")
    void invalidApplications() throws Exception {
        MockHttpSession writer = joinAndLogin("20260034", "김철수");
        MockHttpSession applicant = joinAndLogin("20260035", "홍길동");
        Long postId = createPost(writer, "자료구조 팀원 모집");

        mockMvc.perform(post("/api/posts/{postId}/applications", postId).session(writer)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"message\":\"내 글\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("본인이 작성한 모집글에는 지원할 수 없습니다."));

        apply(applicant, postId);
        mockMvc.perform(post("/api/posts/{postId}/applications", postId).session(applicant)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"message\":\"또 지원\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("이미 지원한 모집글입니다."));
    }

    @Test
    @DisplayName("댓글과 지원서가 달린 게시글도 삭제되고, 연관 데이터도 함께 지워진다")
    void deletePostWithCommentsAndApplications() throws Exception {
        MockHttpSession writer = joinAndLogin("20260040", "김철수");
        MockHttpSession other = joinAndLogin("20260041", "이영희");
        Long postId = createPost(writer, "자료구조 팀원 모집");

        mockMvc.perform(post("/api/posts/{postId}/comments", postId).session(other)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"content\":\"댓글\"}"))
                .andExpect(status().isOk());
        apply(other, postId);

        mockMvc.perform(delete("/api/posts/{id}", postId).session(writer))
                .andExpect(status().isOk());

        assertThat(teamPostRepository.findById(postId)).isEmpty();
        assertThat(commentRepository.findByTeamPostId(postId)).isEmpty();
        assertThat(teamApplicationRepository.findByTeamPostId(postId)).isEmpty();
    }

    // ===== 에러 응답 =====

    @Test
    @DisplayName("없는 게시글/지원서에 접근하면 404가 반환된다")
    void missingResourcesReturnNotFound() throws Exception {
        MockHttpSession session = joinAndLogin("20260050", "홍길동");

        mockMvc.perform(get("/api/posts/9999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("해당 게시글이 존재하지 않습니다. id=9999"));
        mockMvc.perform(get("/api/posts/9999/comments"))
                .andExpect(status().isNotFound());
        mockMvc.perform(delete("/api/posts/9999").session(session))
                .andExpect(status().isNotFound());
        mockMvc.perform(post("/api/posts/9999/comments").session(session)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"content\":\"댓글\"}"))
                .andExpect(status().isNotFound());
        mockMvc.perform(put("/api/applications/9999/status").session(session).param("status", "ACCEPTED"))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("잘못된 요청 값은 400이 반환된다")
    void badRequestsReturn400() throws Exception {
        MockHttpSession writer = joinAndLogin("20260051", "김철수");
        MockHttpSession applicant = joinAndLogin("20260052", "홍길동");
        Long postId = createPost(writer, "팀원 구해요");
        Long appId = apply(applicant, postId);

        // 존재하지 않는 지원 상태
        mockMvc.perform(put("/api/applications/{id}/status", appId).session(writer).param("status", "MAYBE"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("잘못된 상태 값입니다: MAYBE (PENDING, ACCEPTED, REJECTED 중 하나)"));
        // 깨진 JSON
        mockMvc.perform(post("/api/posts").session(writer).contentType(MediaType.APPLICATION_JSON).content("{broken"))
                .andExpect(status().isBadRequest());
        // 필수 파라미터 누락
        mockMvc.perform(get("/api/posts/search"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("필수 파라미터가 없습니다: lectureName"));
        // 경로 변수 타입 불일치
        mockMvc.perform(get("/api/posts/abc"))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("없는 URL은 500이 아니라 404가 반환된다")
    void unknownUrlReturnsNotFound() throws Exception {
        mockMvc.perform(get("/api/does-not-exist"))
                .andExpect(status().isNotFound());
    }

    // ===== 화면 =====

    @Test
    @DisplayName("/login, /posts 화면이 정상적으로 열린다")
    void viewPages() throws Exception {
        mockMvc.perform(get("/login"))
                .andExpect(status().isOk())
                .andExpect(view().name("login"));

        mockMvc.perform(get("/posts"))
                .andExpect(status().isOk())
                .andExpect(view().name("posts"));
    }
}
