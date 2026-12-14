package io.github.pdh.meeting_room.member.dto;

import io.github.pdh.meeting_room.member.Member;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record MemberRequest(
        @NotBlank(message =  "이름은 필수입니다.")
        @Size(max = 20,message = "이름은 20자 이하입니다.")
        String name,

        @NotBlank(message = "이메일은 필수입니다.")
        @Email(message = "이메일 형식이어야 합니다.")
        @Size(max = 100,message = "이메일은 100자 이하여야 합니다.")
        String email
) {
    public Member toEntity(){
        return Member.builder()
                .name(name)
                .email(email)
                .build();
    }
}
