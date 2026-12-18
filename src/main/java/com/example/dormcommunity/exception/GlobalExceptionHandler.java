package com.example.dormcommunity.exception;

import com.example.dormcommunity.dto.ErrorResponseDto;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.ErrorResponse;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

/**
 * 컨트롤러에서 던져진 예외를 한곳에서 잡아 알맞은 HTTP 상태코드와 JSON 메시지로 바꿔준다.
 * (이게 없으면 모든 예외가 500 Internal Server Error 로 응답됨)
 */
@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    // 404: 데이터 없음
    @ExceptionHandler(NotFoundException.class)
    public ResponseEntity<ErrorResponseDto> handleNotFound(NotFoundException e) {
        return build(HttpStatus.NOT_FOUND, e.getMessage());
    }

    // 409: 중복
    @ExceptionHandler(DuplicateException.class)
    public ResponseEntity<ErrorResponseDto> handleDuplicate(DuplicateException e) {
        return build(HttpStatus.CONFLICT, e.getMessage());
    }

    // 401: 로그인 실패
    @ExceptionHandler(LoginFailedException.class)
    public ResponseEntity<ErrorResponseDto> handleLoginFailed(LoginFailedException e) {
        return build(HttpStatus.UNAUTHORIZED, e.getMessage());
    }

    // 401: 로그인 필요
    @ExceptionHandler(UnauthorizedException.class)
    public ResponseEntity<ErrorResponseDto> handleUnauthorized(UnauthorizedException e) {
        return build(HttpStatus.UNAUTHORIZED, e.getMessage());
    }

    // 403: 권한 없음
    @ExceptionHandler(ForbiddenException.class)
    public ResponseEntity<ErrorResponseDto> handleForbidden(ForbiddenException e) {
        return build(HttpStatus.FORBIDDEN, e.getMessage());
    }

    // 400: 잘못된 요청 값 (예: 존재하지 않는 지원 상태)
    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<ErrorResponseDto> handleIllegalArgument(IllegalArgumentException e) {
        return build(HttpStatus.BAD_REQUEST, e.getMessage());
    }

    // 400: JSON 형식이 깨졌거나 타입이 안 맞음 (예: maxMembers 에 "abc")
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ErrorResponseDto> handleNotReadable(HttpMessageNotReadableException e) {
        return build(HttpStatus.BAD_REQUEST, "요청 본문(JSON) 형식이 올바르지 않습니다.");
    }

    // 400: 필수 쿼리 파라미터 누락 (예: /api/posts/search 에 lectureName 없음)
    @ExceptionHandler(MissingServletRequestParameterException.class)
    public ResponseEntity<ErrorResponseDto> handleMissingParam(MissingServletRequestParameterException e) {
        return build(HttpStatus.BAD_REQUEST, "필수 파라미터가 없습니다: " + e.getParameterName());
    }

    // 400: 경로 변수 타입 불일치 (예: /api/posts/abc)
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ErrorResponseDto> handleTypeMismatch(MethodArgumentTypeMismatchException e) {
        return build(HttpStatus.BAD_REQUEST, "잘못된 값입니다: " + e.getName() + "=" + e.getValue());
    }

    // 409: DB 제약조건 충돌 (예: 같은 요청이 동시에 두 번 들어와 중복 저장이 시도됨)
    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ErrorResponseDto> handleDataIntegrity(DataIntegrityViolationException e) {
        log.warn("DB 제약조건 위반: {}", e.getMostSpecificCause().getMessage());
        return build(HttpStatus.CONFLICT, "이미 처리된 요청이거나 다른 데이터와 충돌합니다.");
    }

    // 그 밖의 모든 예외
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponseDto> handleException(Exception e) {
        // 스프링이 이미 상태코드를 정해둔 예외(없는 URL 404, 허용 안 된 메서드 405 등)는 그 코드를 그대로 사용
        if (e instanceof ErrorResponse springError) {
            HttpStatusCode status = springError.getStatusCode();
            return build(HttpStatus.valueOf(status.value()), e.getMessage());
        }
        // 진짜 서버 버그: 내부 정보는 로그에만 남기고 클라이언트에는 일반 메시지만 보냄
        log.error("처리되지 않은 예외 발생", e);
        return build(HttpStatus.INTERNAL_SERVER_ERROR, "서버 내부 오류가 발생했습니다.");
    }

    private ResponseEntity<ErrorResponseDto> build(HttpStatus status, String message) {
        return ResponseEntity.status(status)
                .body(new ErrorResponseDto(status.value(), status.getReasonPhrase(), message));
    }
}
