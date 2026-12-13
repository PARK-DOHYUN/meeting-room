package io.github.pdh.meeting_room.global.exception;

import io.github.pdh.meeting_room.global.exception.ErrorCode;

import java.util.List;

/*
    에러 응답 JSON 모양, 모든 에러가 이 형식으로 나감
    {"code": "C001", "message": "입력값이 올바르지 않습니다.", "errors": []}

     errors
    - 검증 실패: 틀린 칸 목록 (원인이 여러 개일 수 있어서)
    - 그 외 에러: 빈 목록 [] (null이나 생략 대신, 항상 배열이라는 약속을 지키려고)
*/
public record ErrorResponse(String code, String message, List<FieldError> errors) {

    // 검증 실패한 칸 하나의 정보. ErrorResponse 사용
    // errors 목록을 채우는 용도로만 사용
    public record FieldError(String field, String reason){
    }

    // 일반 에러용: 원인이 하나라 ErrorCode만 있으면 됨. errors는 빈 목록
    // 모든 에러 응답의 모양을 똑같이 맞추기 위해 빈 목록을 사용
    public static ErrorResponse of(ErrorCode errorCode){
        return new ErrorResponse(errorCode.getCode(), errorCode.getMessage(), List.of());
    }

    // 검증 실패용: errors에 틀린 칸 목록을 담음
    public static ErrorResponse of(ErrorCode errorCode,List<FieldError> errors){
        return new ErrorResponse(errorCode.getCode(), errorCode.getMessage(), errors);
    }
}
