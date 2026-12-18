package io.github.pdh.meeting_room.global.exception;

import lombok.extern.slf4j.Slf4j;
import org.springframework.data.core.PropertyReferenceException;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import java.util.List;

/*
    모든 Controller에서 터진 예외를 한 곳에서 받아 ErrorResponse로 응답

    @ExceptionHandler(X.class): X 예외가 나면 이 메서드 실행
    여러 핸들러에 해당되면 스프링이 "가장 구체적인 타입"을 고름
    → Exception.class는 나머지 전부를 받는 안전망
*/
@Slf4j                    // log 변수 자동 생성 (log.error(...) 사용)
@RestControllerAdvice     // 모든 Controller의 예외를 여기서 처리, 반환값은 JSON
public class GlobalExceptionHandler {

    // 우리가 던진 예외 → ErrorCode에 적힌 상태 코드와 메시지로
    @ExceptionHandler(BusinessException.class)
    public ResponseEntity<ErrorResponse> handleBusiness(BusinessException e) {
        ErrorCode code = e.getErrorCode();
        return ResponseEntity.status(code.getStatus()).body(ErrorResponse.of(code));   // 일반용 of
    }

    // @Valid 검증 실패 → 400 + 틀린 칸 목록
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorResponse> handleValidation(MethodArgumentNotValidException e) {
        // 스프링의 FieldError 목록 → 우리의 ErrorResponse.FieldError 목록으로 옮겨 담기
        List<ErrorResponse.FieldError> errors = e.getBindingResult().getFieldErrors().stream()
                .map(fe -> new ErrorResponse.FieldError(fe.getField(), fe.getDefaultMessage()))
                .toList();
        return ResponseEntity.badRequest().body(ErrorResponse.of(ErrorCode.INVALID_INPUT, errors));   // 검증용 of
    }

    // JSON 형식 오류 → 400 (예: {title:  처럼 깨진 JSON)
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ErrorResponse> handleBadJson(HttpMessageNotReadableException e) {
        return ResponseEntity.badRequest().body(ErrorResponse.of(ErrorCode.INVALID_REQUEST_BODY));
    }

    // 타입 불일치 → 400 (예: /api/memos/abc, Long 자리에 글자)
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ErrorResponse> handleTypeMismatch(MethodArgumentTypeMismatchException e) {
        return ResponseEntity.badRequest().body(ErrorResponse.of(ErrorCode.INVALID_PARAMETER));
    }

    // 없는 필드로 정렬 -> 400
    @ExceptionHandler(PropertyReferenceException.class)
    public ResponseEntity<ErrorResponse> handlePropertyReference(PropertyReferenceException e) {
        return ResponseEntity.badRequest().body(ErrorResponse.of(ErrorCode.INVALID_PARAMETER));
    }

    @ExceptionHandler(HandlerMethodValidationException.class)
    public ResponseEntity<ErrorResponse> handleValidation(HandlerMethodValidationException e){
        return ResponseEntity.badRequest().body(ErrorResponse.of(ErrorCode.INVALID_PARAMETER));
    }

    // 없는 URL → 404 (이게 없으면 맨 아래 안전망이 잡아서 500이 됨)
    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<ErrorResponse> handleNoResource(NoResourceFoundException e) {
        return ResponseEntity.status(ErrorCode.RESOURCE_NOT_FOUND.getStatus())
                .body(ErrorResponse.of(ErrorCode.RESOURCE_NOT_FOUND));
    }

    // URL은 있는데 메서드가 없음 → 405
    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public ResponseEntity<ErrorResponse> handleMethodNotAllowed(HttpRequestMethodNotSupportedException e) {
        return ResponseEntity.status(ErrorCode.METHOD_NOT_ALLOWED.getStatus())
                .body(ErrorResponse.of(ErrorCode.METHOD_NOT_ALLOWED));
    }

    // 필수 쿼리 파라미터가 빠졌을 때 (예: /api/stats/rooms?from=2026-12-01)
    @ExceptionHandler(MissingServletRequestParameterException.class)
    public ResponseEntity<ErrorResponse> handleMissingParam(MissingServletRequestParameterException e) {
        return ResponseEntity.badRequest().body(ErrorResponse.of(ErrorCode.INVALID_PARAMETER));   // 400 C004
    }

    // 나머지 전부 → 500. 원인은 로그에만 자세히, 응답은 고정 메시지
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> handleUnknown(Exception e) {
        log.error("처리하지 못한 예외", e);
        return ResponseEntity.internalServerError().body(ErrorResponse.of(ErrorCode.INTERNAL_ERROR));
    }
}