package com.example.dormcommunity.api;

import com.example.dormcommunity.dto.TeamApplicationRequestDto;
import com.example.dormcommunity.entity.Category;
import com.example.dormcommunity.entity.TeamApplication;
import com.example.dormcommunity.entity.TeamApplication.ApplicationStatus;
import com.example.dormcommunity.entity.TeamPost;
import com.example.dormcommunity.entity.User;
import com.example.dormcommunity.repository.BookmarkRepository;
import com.example.dormcommunity.repository.CommentRepository;
import com.example.dormcommunity.repository.TeamApplicationRepository;
import com.example.dormcommunity.repository.TeamPostRepository;
import com.example.dormcommunity.repository.UserRepository;
import com.example.dormcommunity.service.TeamApplicationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.RepeatedTest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.dao.DataIntegrityViolationException;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * 여러 요청이 동시에 들어와도 정원 초과 승인과 중복 지원이 생기지 않는지 검증한다.
 * (스레드마다 별도 트랜잭션이어야 하므로 @Transactional 을 붙이지 않는다)
 */
@SpringBootTest
@AutoConfigureMockMvc
class ConcurrencyTest {
    private static final int THREADS = 8;

    @Autowired TeamApplicationService applicationService;
    @Autowired TeamApplicationRepository applicationRepository;
    @Autowired TeamPostRepository teamPostRepository;
    @Autowired UserRepository userRepository;
    @Autowired BookmarkRepository bookmarkRepository;
    @Autowired CommentRepository commentRepository;

    @BeforeEach
    void cleanUp() {
        bookmarkRepository.deleteAll();
        commentRepository.deleteAll();
        applicationRepository.deleteAll();
        teamPostRepository.deleteAll();
        userRepository.deleteAll();
    }

    @RepeatedTest(5)
    @DisplayName("한 자리 남은 모임에서 여러 지원을 동시에 승인해도 한 명만 승인된다")
    void acceptDoesNotExceedMaxMembers() throws Exception {
        User writer = saveUser("writer");
        TeamPost post = savePost(writer, 2); // 작성자 포함 2명 = 남은 자리 1
        List<Callable<Object>> tasks = new ArrayList<>();
        for (int i = 0; i < THREADS; i++) {
            Long id = applicationRepository
                    .save(new TeamApplication(post, saveUser("user" + i), "지원합니다")).getId();
            tasks.add(() -> {
                applicationService.updateApplicationStatus(id, "ACCEPTED", writer.getId());
                return null;
            });
        }

        List<Throwable> failures = runAtOnce(tasks);

        assertThat(applicationRepository.countByTeamPostIdAndStatus(post.getId(), ApplicationStatus.ACCEPTED))
                .isEqualTo(1);
        assertThat(failures).hasSize(THREADS - 1)
                .allSatisfy(e -> assertThat(e).isInstanceOf(IllegalArgumentException.class));
    }

    @RepeatedTest(5)
    @DisplayName("같은 사람이 동시에 여러 번 지원해도 지원서는 하나만 저장된다")
    void applyIsSavedOnce() throws Exception {
        TeamPost post = savePost(saveUser("writer"), 4);
        User applicant = saveUser("applicant");
        List<Callable<Object>> tasks = new ArrayList<>();
        for (int i = 0; i < THREADS; i++) {
            tasks.add(() -> applicationService.applyTeam(
                    post.getId(), new TeamApplicationRequestDto(), applicant.getId()));
        }

        List<Throwable> failures = runAtOnce(tasks);

        assertThat(applicationRepository.findByTeamPostId(post.getId())).hasSize(1);
        assertThat(failures).hasSize(THREADS - 1);
    }

    @Test
    @DisplayName("서비스 검사를 거치지 않아도 DB 유니크 제약이 중복 지원을 막는다")
    void uniqueConstraintBlocksDuplicate() {
        TeamPost post = savePost(saveUser("writer"), 4);
        User applicant = saveUser("applicant");
        applicationRepository.saveAndFlush(new TeamApplication(post, applicant, "첫 번째"));

        assertThatThrownBy(() -> applicationRepository.saveAndFlush(new TeamApplication(post, applicant, "두 번째")))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    // 모든 작업을 같은 순간에 시작시키고, 실패한 작업의 예외를 모아 돌려준다
    private List<Throwable> runAtOnce(List<Callable<Object>> tasks) throws Exception {
        ExecutorService pool = Executors.newFixedThreadPool(tasks.size());
        try {
            CountDownLatch ready = new CountDownLatch(tasks.size());
            CountDownLatch start = new CountDownLatch(1);
            List<Future<Object>> futures = new ArrayList<>();
            for (Callable<Object> task : tasks) {
                futures.add(pool.submit(() -> {
                    ready.countDown();
                    start.await();
                    return task.call();
                }));
            }
            ready.await();
            start.countDown();

            List<Throwable> failures = new ArrayList<>();
            for (Future<Object> future : futures) {
                try {
                    future.get(20, TimeUnit.SECONDS);
                } catch (ExecutionException e) {
                    failures.add(e.getCause());
                }
            }
            return failures;
        } finally {
            pool.shutdownNow();
        }
    }

    private User saveUser(String studentId) {
        User user = new User();
        user.setStudentId(studentId);
        user.setPassword("unused");
        user.setUsername(studentId);
        return userRepository.save(user);
    }

    private TeamPost savePost(User writer, int maxMembers) {
        return teamPostRepository.save(TeamPost.builder()
                .category(Category.STUDY).title("스터디").content("내용")
                .maxMembers(maxMembers).writer(writer).build());
    }
}
