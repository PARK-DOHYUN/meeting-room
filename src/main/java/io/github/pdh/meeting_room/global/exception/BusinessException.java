package io.github.pdh.meeting_room.global.exception;

import lombok.Getter;
/*
    직접 던지는 예외 (비즈니스 규칙 위반)
    예외 클래스를 에러마다 만들지 않고, 이 클래스에서 ErrorCode만 바꿔서 사용
*/
@Getter
public class BusinessException extends RuntimeException{

    private final ErrorCode errorCode;

    public BusinessException(ErrorCode errorCode){
        super(errorCode.getMessage());
        this.errorCode = errorCode;
    }

}
