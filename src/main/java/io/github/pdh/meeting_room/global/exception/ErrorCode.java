package io.github.pdh.meeting_room.global.exception;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;

/*
    프로젝트에서 사용하는 모든 에러 목록
    에러이름(내가 정의)(응답 상태 코드, 고유 코드(내가 정의), 메세지(설명))

    400: BAD_REQUEST            요청값이나 형식이 잘못됨
    401: UNAUTHORIZED           로그인 안 함, 누군지 모름
    403: FORBIDDEN              권한 없음
    404: NOT_FOUND              찾는 것이 없음
    405: METHOD_NOT_ALLOWED     URL은 있는데 그 메서드는 안됨 ex) api 주소가 존재하나 메서드가 다름
    409: CONFLICT               지금 상태와 충돌해서 못 함 ex) 이미 가입된 이메일
    500: INTERNAL_SERVER_ERROR  요청은 정상이나 서버가 처리를 못 함
*/

@Getter
@RequiredArgsConstructor
public enum ErrorCode {

    // 공통 에러 코드
    INVALID_INPUT(HttpStatus.BAD_REQUEST,"C001","입력값이 올바르지 않습니다."),
    RESOURCE_NOT_FOUND(HttpStatus.NOT_FOUND, "C002", "요청한 주소를 찾을 수 없습니다."),
    METHOD_NOT_ALLOWED(HttpStatus.METHOD_NOT_ALLOWED, "C003", "지원하지 않는 HTTP 메서드입니다."),
    INVALID_PARAMETER(HttpStatus.BAD_REQUEST,"C004", "파라미터의 형식이 올바르지 않습니다."),
    INVALID_REQUEST_BODY(HttpStatus.BAD_REQUEST,"C005", "본문의 형식이 올바르지 않습니다."),
    INTERNAL_ERROR(HttpStatus.INTERNAL_SERVER_ERROR, "C999", "서버 오류가 발생했습니다."),

    // 회원
    MEMBER_NOT_FOUND(HttpStatus.NOT_FOUND,"M001", "존재하지 않는 회원입니다."),
    DUPLICATE_EMAIL(HttpStatus.CONFLICT,"M002", "이미 존재하는 이메일입니다."),

    // 회의실
    ROOM_NOT_FOUND(HttpStatus.NOT_FOUND,"R001", "존재하지 않는 회의실입니다."),
    DUPLICATE_ROOM_NAME(HttpStatus.CONFLICT,"R002", "이미 사용 중인 회의실 이름입니다."),
    ROOM_INACTIVE(HttpStatus.CONFLICT,"R003", "사용이 중지된 회의실은 예약할 수 없습니다."),
    ROOM_HAS_UPCOMING_RESERVATIONS(HttpStatus.CONFLICT,"R004", "예정된 예약이 있는 회의실은 비활성화할 수 없습니다."),

    // 예약
    RESERVATION_NOT_FOUND(HttpStatus.NOT_FOUND,"V001", "존재하지 않는 예약입니다."),
    INVALID_TIME_RANGE(HttpStatus.BAD_REQUEST,"V002", "예약은 같은 날, 30분 이상 4시간 이하여야 합니다."),
    INVALID_TIME_UNIT(HttpStatus.BAD_REQUEST,"V003", "예약 시각은 30분 단위(정각 또는 30분)여야 합니다."),
    OUT_OF_BUSINESS_HOURS(HttpStatus.BAD_REQUEST,"V004", "예약은 09:00부터 21:00 사이에만 가능합니다."),
    INVALID_RESERVATION_DATE(HttpStatus.BAD_REQUEST,"V005", "예약은 지금 이후부터 14일 이내 날짜에만 가능합니다."),
    TIME_CONFLICT(HttpStatus.CONFLICT,"V006", "해당 시간에 이미 예약이 있습니다."),
    INVALID_STATUS_TRANSITION(HttpStatus.CONFLICT,"V007", "현재 예약 상태에서는 할 수 없는 요청입니다."),
    CHECK_IN_NOT_ALLOWED(HttpStatus.CONFLICT,"V008", "체크인은 시작 10분 전부터 10분 후까지만 가능합니다."),
    RESERVATION_ALREADY_STARTED(HttpStatus.CONFLICT,"V009", "이미 시작된 예약은 취소하거나 변경할 수 없습니다."),
    CAPACITY_EXCEEDED(HttpStatus.CONFLICT,"V010", "참석 가능한 인원을 초과하였습니다."),
    DUPLICATE_PARTICIPANT(HttpStatus.CONFLICT,"V011", "이미 참석자로 등록된 회원입니다."),
    PARTICIPANT_NOT_FOUND(HttpStatus.NOT_FOUND,"V012", "이 예약의 참석자가 아닙니다."),
    CANNOT_REMOVE_ORGANIZER(HttpStatus.CONFLICT,"V013", "주최자는 제외할 수 없습니다."),

    // 통계
    INVALID_PERIOD(HttpStatus.BAD_REQUEST,"S001", "조회 시작일은 종료일보다 늦을 수 없습니다.");


    // 필드
    private final HttpStatus status;        // HTTP 상태 코드
    private final String code;              // 고유 코드, 프론트가 이걸로 분기
    private final String message;           // 사용자에게 보여줄 메세지
}
