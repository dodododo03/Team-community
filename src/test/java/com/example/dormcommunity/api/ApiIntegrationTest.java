package com.example.dormcommunity.api;

import com.example.dormcommunity.repository.CommentRepository;
import com.example.dormcommunity.repository.TeamApplicationRepository;
import com.example.dormcommunity.repository.TeamPostRepository;
import com.example.dormcommunity.repository.UserRepository;
import com.example.dormcommunity.entity.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * 실제 HTTP 요청 흐름(Controller → Service → Repository → DB)으로 API를 검증하는 통합 테스트.
 * 트랜잭션 롤백 없이 실제로 DB에 반영되는지 확인하기 위해 @Transactional 을 붙이지 않는다.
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

    private Long createPost(String title, String author) throws Exception {
        String body = """
                {"title":"%s","content":"같이 프로젝트 하실 분","author":"%s","maxMembers":4,"lectureName":"자료구조"}
                """.formatted(title, author);
        String id = mockMvc.perform(post("/api/posts").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return Long.valueOf(id);
    }

    private Long joinUser(String studentId) throws Exception {
        String body = """
                {"studentId":"%s","password":"pw1234","username":"홍길동","major":"컴퓨터공학"}
                """.formatted(studentId);
        String id = mockMvc.perform(post("/api/users/join").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return Long.valueOf(id);
    }

    @Test
    @DisplayName("게시글 작성 시 작성자가 저장되고 응답의 author 필드에 담긴다")
    void createPost_savesAuthor() throws Exception {
        Long postId = createPost("자료구조 팀원 모집", "김철수");

        mockMvc.perform(get("/api/posts/{id}", postId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("자료구조 팀원 모집"))
                .andExpect(jsonPath("$.author").value("김철수"))
                .andExpect(jsonPath("$.authorName").value("김철수"));
    }

    @Test
    @DisplayName("전체 조회, 강의명 검색, 수정이 동작한다")
    void readSearchUpdate() throws Exception {
        Long postId = createPost("자료구조 팀원 모집", "김철수");

        mockMvc.perform(get("/api/posts"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)));

        mockMvc.perform(get("/api/posts/search").param("lectureName", "자료"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)));

        mockMvc.perform(get("/api/posts/search").param("lectureName", "운영체제"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));

        String update = """
                {"title":"수정된 제목","content":"수정된 내용","maxMembers":5,"lectureName":"알고리즘"}
                """;
        mockMvc.perform(put("/api/posts/{id}", postId).contentType(MediaType.APPLICATION_JSON).content(update))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/posts/{id}", postId))
                .andExpect(jsonPath("$.title").value("수정된 제목"))
                .andExpect(jsonPath("$.lectureName").value("알고리즘"))
                .andExpect(jsonPath("$.maxMembers").value(5));
    }

    @Test
    @DisplayName("댓글을 작성하면 내용, 작성자, 게시글 연결이 저장되고 조회된다")
    void createAndReadComment() throws Exception {
        Long postId = createPost("자료구조 팀원 모집", "김철수");

        String body = """
                {"content":"저 참여하고 싶어요!","author":"이영희"}
                """;
        mockMvc.perform(post("/api/posts/{postId}/comments", postId).contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/posts/{postId}/comments", postId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].content").value("저 참여하고 싶어요!"))
                .andExpect(jsonPath("$[0].author").value("이영희"));
    }

    @Test
    @DisplayName("팀 지원 → 지원자 목록 조회 → 승인 처리가 동작한다")
    void applyListAndAccept() throws Exception {
        Long postId = createPost("자료구조 팀원 모집", "김철수");
        Long userId = joinUser("20260001");

        String body = """
                {"userId":%d,"message":"열심히 하겠습니다"}
                """.formatted(userId);
        String appId = mockMvc.perform(post("/api/posts/{postId}/applications", postId)
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        mockMvc.perform(get("/api/posts/{postId}/applications", postId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].applicantUsername").value("홍길동"))
                .andExpect(jsonPath("$[0].status").value("PENDING"));

        mockMvc.perform(put("/api/applications/{id}/status", appId).param("status", "accepted"))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/posts/{postId}/applications", postId))
                .andExpect(jsonPath("$[0].status").value("ACCEPTED"));
    }

    @Test
    @DisplayName("댓글과 지원서가 달린 게시글도 삭제되고, 연관 데이터도 함께 지워진다")
    void deletePostWithCommentsAndApplications() throws Exception {
        Long postId = createPost("자료구조 팀원 모집", "김철수");
        Long userId = joinUser("20260002");

        mockMvc.perform(post("/api/posts/{postId}/comments", postId).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"content\":\"댓글\",\"author\":\"이영희\"}"))
                .andExpect(status().isOk());
        mockMvc.perform(post("/api/posts/{postId}/applications", postId).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"userId\":" + userId + ",\"message\":\"지원합니다\"}"))
                .andExpect(status().isOk());

        mockMvc.perform(delete("/api/posts/{id}", postId))
                .andExpect(status().isOk());

        assertThat(teamPostRepository.findById(postId)).isEmpty();
        assertThat(commentRepository.findByTeamPostId(postId)).isEmpty();
        assertThat(teamApplicationRepository.findByTeamPostId(postId)).isEmpty();
    }

    @Test
    @DisplayName("회원가입 후 로그인하면 유저 ID가 반환된다")
    void joinAndLogin() throws Exception {
        Long userId = joinUser("20260003");

        mockMvc.perform(post("/api/users/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"studentId\":\"20260003\",\"password\":\"pw1234\"}"))
                .andExpect(status().isOk())
                .andExpect(content().string(String.valueOf(userId)));
    }

    @Test
    @DisplayName("비밀번호는 평문이 아닌 BCrypt 해시로 저장된다")
    void passwordIsStoredHashed() throws Exception {
        Long userId = joinUser("20260004");

        User saved = userRepository.findById(userId).orElseThrow();
        assertThat(saved.getPassword()).isNotEqualTo("pw1234");
        assertThat(saved.getPassword()).startsWith("$2"); // BCrypt 해시 형식
    }

    @Test
    @DisplayName("틀린 비밀번호로 로그인하면 401과 에러 메시지가 반환된다")
    void loginWithWrongPasswordFails() throws Exception {
        joinUser("20260005");

        mockMvc.perform(post("/api/users/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"studentId\":\"20260005\",\"password\":\"wrong-pw\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.message").value("학번 또는 비밀번호가 일치하지 않습니다."));
    }

    @Test
    @DisplayName("없는 학번으로 로그인해도 같은 401 메시지가 반환된다")
    void loginWithUnknownStudentIdFails() throws Exception {
        mockMvc.perform(post("/api/users/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"studentId\":\"99999999\",\"password\":\"pw1234\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("학번 또는 비밀번호가 일치하지 않습니다."));
    }

    @Test
    @DisplayName("이미 가입된 학번으로 가입하면 409가 반환된다")
    void duplicateJoinReturnsConflict() throws Exception {
        joinUser("20260006");

        mockMvc.perform(post("/api/users/join").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"studentId\":\"20260006\",\"password\":\"pw\",\"username\":\"김철수\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("이미 존재하는 학번입니다."));
    }

    @Test
    @DisplayName("없는 게시글을 조회/수정/삭제하거나 댓글·지원하면 404가 반환된다")
    void missingPostReturnsNotFound() throws Exception {
        mockMvc.perform(get("/api/posts/9999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("해당 게시글이 존재하지 않습니다. id=9999"));
        mockMvc.perform(delete("/api/posts/9999"))
                .andExpect(status().isNotFound());
        mockMvc.perform(post("/api/posts/9999/comments").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"content\":\"댓글\",\"author\":\"홍길동\"}"))
                .andExpect(status().isNotFound());
        mockMvc.perform(put("/api/applications/9999/status").param("status", "ACCEPTED"))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("잘못된 요청 값은 400이 반환된다")
    void badRequestsReturn400() throws Exception {
        Long postId = createPost("팀원 구해요", "홍길동");
        Long userId = joinUser("20260007");
        String appId = mockMvc.perform(post("/api/posts/" + postId + "/applications").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"userId\":" + userId + ",\"message\":\"열심히 할게요\"}"))
                .andReturn().getResponse().getContentAsString();

        // 존재하지 않는 지원 상태
        mockMvc.perform(put("/api/applications/" + appId + "/status").param("status", "MAYBE"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("잘못된 상태 값입니다: MAYBE (PENDING, ACCEPTED, REJECTED 중 하나)"));
        // 깨진 JSON
        mockMvc.perform(post("/api/posts").contentType(MediaType.APPLICATION_JSON).content("{broken"))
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
