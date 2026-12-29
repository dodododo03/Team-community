package com.example.dormcommunity.api;

import com.example.dormcommunity.entity.User;
import com.example.dormcommunity.repository.BookmarkRepository;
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
    @Autowired BookmarkRepository bookmarkRepository;

    @BeforeEach
    void cleanUp() {
        bookmarkRepository.deleteAll();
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
                {"category":"TEAM_PROJECT","title":"%s","content":"같이 프로젝트 하실 분","maxMembers":4,"lectureName":"자료구조"}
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
                        .content("{\"studentId\":\"20260004\",\"password\":\"pw5678\",\"username\":\"김철수\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("이미 존재하는 학번입니다."));
    }

    @Test
    @DisplayName("회원가입하면 바로 로그인 세션이 생긴다")
    void joinStartsLoginSession() throws Exception {
        MockHttpSession session = (MockHttpSession) mockMvc.perform(post("/api/users/join")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"studentId\":\"20260005\",\"password\":\"pw1234\",\"username\":\"홍길동\"}"))
                .andExpect(status().isOk())
                .andReturn().getRequest().getSession(false);

        mockMvc.perform(get("/api/users/me").session(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.studentId").value("20260005"))
                .andExpect(jsonPath("$.major").doesNotExist());
    }

    @Test
    @DisplayName("학번 앞뒤 공백은 제거되어, 공백만 다른 학번으로 중복 가입할 수 없고 공백 섞인 학번으로도 로그인된다")
    void studentIdIsTrimmed() throws Exception {
        joinUser("20260006", "홍길동");

        mockMvc.perform(post("/api/users/join").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"studentId\":\" 20260006 \",\"password\":\"pw1234\",\"username\":\"김철수\"}"))
                .andExpect(status().isConflict());

        mockMvc.perform(post("/api/users/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"studentId\":\" 20260006 \",\"password\":\"pw1234\"}"))
                .andExpect(status().isOk());
    }

    @Test
    @DisplayName("잘못된 가입/로그인 입력은 400 과 알기 쉬운 메시지를 반환한다")
    void invalidJoinAndLoginInput() throws Exception {
        mockMvc.perform(post("/api/users/join").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"studentId\":\"2026 0007\",\"password\":\"pw1234\",\"username\":\"홍길동\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("학번은 공백 없이 20자 이하로 입력해주세요."));

        mockMvc.perform(post("/api/users/join").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"studentId\":\"20260007\",\"password\":\"%s\",\"username\":\"홍길동\"}".formatted("a".repeat(73))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("비밀번호가 너무 깁니다. (영문 기준 72자 이하)"));

        mockMvc.perform(post("/api/users/join").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"studentId\":\"20260007\",\"password\":\"pw\",\"username\":\"홍길동\"}"))
                .andExpect(status().isBadRequest());

        mockMvc.perform(post("/api/users/login").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("학번과 비밀번호를 입력해주세요."));

        joinUser("20260007", "홍길동");
        mockMvc.perform(post("/api/users/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"studentId\":\"20260007\",\"password\":\"%s\"}".formatted("a".repeat(80))))
                .andExpect(status().isUnauthorized());
    }

    // ===== 게시글 =====

    @Test
    @DisplayName("로그인하지 않으면 글/댓글/지원 작성이 401로 막힌다")
    void writeRequiresLogin() throws Exception {
        MockHttpSession writer = joinAndLogin("20260010", "김철수");
        Long postId = createPost(writer, "자료구조 팀원 모집");

        mockMvc.perform(post("/api/posts").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"category\":\"STUDY\",\"title\":\"t\",\"content\":\"c\",\"maxMembers\":4,\"lectureName\":\"l\"}"))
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
                        .content("{\"category\":\"STUDY\",\"title\":\"제목\",\"content\":\"내용\",\"maxMembers\":4,\"lectureName\":\"자료구조\",\"author\":\"사칭\"}"))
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
                {"category":"STUDY","title":"수정된 제목","content":"수정된 내용","maxMembers":5,"lectureName":"알고리즘"}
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
                        .content("{\"category\":\"STUDY\",\"title\":\"해킹\",\"content\":\"c\",\"maxMembers\":4,\"lectureName\":\"l\"}"))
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

    // ===== gatherly 화면 연동으로 추가된 기능 =====

    @Test
    @DisplayName("카테고리·일정·장소·마감일이 저장되고, 수업명은 비워둘 수 있다")
    void createPostWithGatherlyFields() throws Exception {
        MockHttpSession writer = joinAndLogin("20260060", "김철수");
        String id = mockMvc.perform(post("/api/posts").session(writer).contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"category":"HOBBY","title":"한강 러닝","content":"","schedule":"토 10:00",
                                 "place":"망원 한강공원","deadline":"2099-12-31","maxMembers":10}
                                """))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        mockMvc.perform(get("/api/posts/{id}", id))
                .andExpect(jsonPath("$.category").value("HOBBY"))
                .andExpect(jsonPath("$.categoryLabel").value("취미·친목"))
                .andExpect(jsonPath("$.schedule").value("토 10:00"))
                .andExpect(jsonPath("$.place").value("망원 한강공원"))
                .andExpect(jsonPath("$.deadline").value("2099-12-31"))
                .andExpect(jsonPath("$.lectureName").doesNotExist())
                .andExpect(jsonPath("$.content").value("아직 소개를 작성하지 않았어요. 함께 채워가요."))
                .andExpect(jsonPath("$.joinedCount").value(1))
                .andExpect(jsonPath("$.memberNames[0]").value("김철수"))
                .andExpect(jsonPath("$.closed").value(false));
    }

    @Test
    @DisplayName("제목·카테고리가 없거나 인원이 범위를 벗어나면 400")
    void invalidPostReturns400() throws Exception {
        MockHttpSession writer = joinAndLogin("20260061", "김철수");
        mockMvc.perform(post("/api/posts").session(writer).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"category\":\"STUDY\",\"title\":\" \",\"maxMembers\":4}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("모임 제목을 입력해주세요."));
        mockMvc.perform(post("/api/posts").session(writer).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"제목\",\"maxMembers\":4}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("카테고리를 선택해주세요."));
        mockMvc.perform(post("/api/posts").session(writer).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"category\":\"STUDY\",\"title\":\"제목\",\"maxMembers\":1}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("승인하면 참여 인원과 멤버가 늘고, 인원이 차면 마감되어 더 지원·승인할 수 없다")
    void capacityIsEnforced() throws Exception {
        MockHttpSession writer = joinAndLogin("20260062", "김철수");
        MockHttpSession a = joinAndLogin("20260063", "이영희");
        MockHttpSession b = joinAndLogin("20260064", "박민수");
        MockHttpSession c = joinAndLogin("20260065", "최지우");
        String id = mockMvc.perform(post("/api/posts").session(writer).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"category\":\"STUDY\",\"title\":\"2인 스터디\",\"maxMembers\":2}"))
                .andReturn().getResponse().getContentAsString();
        Long postId = Long.valueOf(id);

        Long appA = apply(a, postId);
        Long appB = apply(b, postId);

        mockMvc.perform(put("/api/applications/{id}/status", appA).session(writer).param("status", "ACCEPTED"))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/posts/{id}", postId).session(a))
                .andExpect(jsonPath("$.joinedCount").value(2))
                .andExpect(jsonPath("$.memberNames[1]").value("이영희"))
                .andExpect(jsonPath("$.closed").value(true))
                .andExpect(jsonPath("$.myApplicationStatus").value("ACCEPTED"));

        // 가득 찬 뒤: 추가 승인 불가, 새 지원 불가
        mockMvc.perform(put("/api/applications/{id}/status", appB).session(writer).param("status", "ACCEPTED"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("모집 인원이 가득 차서 더 승인할 수 없습니다."));
        mockMvc.perform(post("/api/posts/{postId}/applications", postId).session(c)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"message\":\"저도요\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("모집 인원이 가득 찬 모임입니다."));

        // 참여 중인 인원보다 모집 인원을 줄일 수 없음 (2명 참여 중 → 1명 불가는 범위 검사에 먼저 걸림, 여기선 그대로 2 유지 가능)
        mockMvc.perform(put("/api/posts/{id}", postId).session(writer).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"category\":\"STUDY\",\"title\":\"2인 스터디\",\"maxMembers\":2}"))
                .andExpect(status().isOk());
    }

    @Test
    @DisplayName("마감일이 지난 모임에는 지원할 수 없다")
    void cannotApplyAfterDeadline() throws Exception {
        MockHttpSession writer = joinAndLogin("20260066", "김철수");
        MockHttpSession applicant = joinAndLogin("20260067", "이영희");
        String id = mockMvc.perform(post("/api/posts").session(writer).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"category\":\"STUDY\",\"title\":\"지난 모임\",\"maxMembers\":4,\"deadline\":\"2000-01-01\"}"))
                .andReturn().getResponse().getContentAsString();

        mockMvc.perform(get("/api/posts/{id}", id)).andExpect(jsonPath("$.closed").value(true));
        mockMvc.perform(post("/api/posts/{postId}/applications", id).session(applicant)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"message\":\"늦었나요\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("모집 기간이 끝난 모임입니다."));
    }

    @Test
    @DisplayName("북마크: 저장/취소, 목록의 bookmarked 표시, 비로그인 401, 글 삭제 시 함께 삭제")
    void bookmarkFlow() throws Exception {
        MockHttpSession writer = joinAndLogin("20260070", "김철수");
        MockHttpSession user = joinAndLogin("20260071", "이영희");
        Long postId = createPost(writer, "자료구조 팀원 모집");

        mockMvc.perform(put("/api/posts/{id}/bookmark", postId)).andExpect(status().isUnauthorized());

        mockMvc.perform(put("/api/posts/{id}/bookmark", postId).session(user)).andExpect(status().isOk());
        mockMvc.perform(put("/api/posts/{id}/bookmark", postId).session(user)).andExpect(status().isOk()); // 두 번 눌러도 OK

        mockMvc.perform(get("/api/posts").session(user)).andExpect(jsonPath("$[0].bookmarked").value(true));
        mockMvc.perform(get("/api/posts").session(writer)).andExpect(jsonPath("$[0].bookmarked").value(false));
        mockMvc.perform(get("/api/posts")).andExpect(jsonPath("$[0].bookmarked").value(false)); // 비로그인
        mockMvc.perform(get("/api/users/me/bookmarks").session(user)).andExpect(jsonPath("$", hasSize(1)));

        mockMvc.perform(delete("/api/posts/{id}/bookmark", postId).session(user)).andExpect(status().isOk());
        mockMvc.perform(get("/api/users/me/bookmarks").session(user)).andExpect(jsonPath("$", hasSize(0)));

        // 북마크된 글도 삭제 가능 (외래키 오류 없이)
        mockMvc.perform(put("/api/posts/{id}/bookmark", postId).session(user)).andExpect(status().isOk());
        mockMvc.perform(delete("/api/posts/{id}", postId).session(writer)).andExpect(status().isOk());
        mockMvc.perform(get("/api/users/me/bookmarks").session(user)).andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    @DisplayName("내 활동: 내가 만든 모임, 지원한 모임과 상태")
    void myActivity() throws Exception {
        MockHttpSession writer = joinAndLogin("20260080", "김철수");
        MockHttpSession applicant = joinAndLogin("20260081", "이영희");
        Long postId = createPost(writer, "자료구조 팀원 모집");
        apply(applicant, postId);

        mockMvc.perform(get("/api/users/me/posts").session(writer))
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].title").value("자료구조 팀원 모집"));
        mockMvc.perform(get("/api/users/me/applications").session(applicant))
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].postId").value(postId))
                .andExpect(jsonPath("$[0].postTitle").value("자료구조 팀원 모집"))
                .andExpect(jsonPath("$[0].status").value("PENDING"));
        mockMvc.perform(get("/api/users/me/posts")).andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("커뮤니티 현황: 회원 수, 오늘/이번 주 통계, 최근 활동, 이번 주 인기 모임")
    void communitySummary() throws Exception {
        mockMvc.perform(get("/api/community/summary"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.memberCount").value(0))
                .andExpect(jsonPath("$.weeklyPick").doesNotExist());

        MockHttpSession writer = joinAndLogin("20260090", "김철수");
        MockHttpSession applicant = joinAndLogin("20260091", "이영희");
        createPost(writer, "조용한 모임");
        Long popular = createPost(writer, "인기 모임");
        apply(applicant, popular);

        mockMvc.perform(get("/api/community/summary"))
                .andExpect(jsonPath("$.memberCount").value(2))
                .andExpect(jsonPath("$.postsToday").value(2))
                .andExpect(jsonPath("$.postsThisWeek").value(2))
                .andExpect(jsonPath("$.applicationsThisWeek").value(1))
                .andExpect(jsonPath("$.recentActivities", hasSize(3)))
                .andExpect(jsonPath("$.recentActivities[0].type").value("APPLY"))
                .andExpect(jsonPath("$.recentActivities[0].userName").value("이영희"))
                .andExpect(jsonPath("$.weeklyPick.title").value("인기 모임"));
    }

    @Test
    @DisplayName("회원가입 시 필수값이 없거나 비밀번호가 짧으면 400")
    void invalidJoinReturns400() throws Exception {
        mockMvc.perform(post("/api/users/join").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"studentId\":\"20260099\",\"password\":\"pw1234\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("학번, 이름, 비밀번호를 모두 입력해주세요."));
        mockMvc.perform(post("/api/users/join").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"studentId\":\"20260099\",\"password\":\"12\",\"username\":\"홍길동\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("비밀번호는 4자 이상으로 입력해주세요."));
    }

    // ===== 화면 =====

    @Test
    @DisplayName("홈/로그인/회원가입 화면과 정적 파일이 열리고, 예전 /posts 는 홈으로 이동한다")
    void viewPages() throws Exception {
        mockMvc.perform(get("/")).andExpect(status().isOk()).andExpect(view().name("home"));
        mockMvc.perform(get("/login")).andExpect(status().isOk()).andExpect(view().name("login"));
        mockMvc.perform(get("/signup")).andExpect(status().isOk()).andExpect(view().name("signup"));
        mockMvc.perform(get("/posts")).andExpect(redirectedUrl("/"));

        mockMvc.perform(get("/css/gatherly.css")).andExpect(status().isOk());
        for (String js : new String[]{"icons", "common", "home-cards", "home-modals", "home"}) {
            mockMvc.perform(get("/js/" + js + ".js")).andExpect(status().isOk());
        }
    }

    @Test
    @DisplayName("이미 로그인했으면 로그인/회원가입 화면 대신 홈으로 이동한다")
    void loggedInUserSkipsAuthPages() throws Exception {
        MockHttpSession session = joinAndLogin("20260100", "홍길동");
        mockMvc.perform(get("/login").session(session)).andExpect(redirectedUrl("/"));
        mockMvc.perform(get("/signup").session(session)).andExpect(redirectedUrl("/"));
    }
}
