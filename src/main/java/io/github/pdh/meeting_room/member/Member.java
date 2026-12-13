package io.github.pdh.meeting_room.member;

import io.github.pdh.meeting_room.global.common.BaseTimeEntity;
import jakarta.persistence.*;
import jakarta.validation.constraints.Email;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@Entity
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Member extends BaseTimeEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false,length = 20)
    private String name;

    @Email
    @Column(nullable = false,length = 100,unique = true)
    private String email;

    @Builder
    public Member(String name, String email){
        this.name = name;
        this.email = email;
    }

}
