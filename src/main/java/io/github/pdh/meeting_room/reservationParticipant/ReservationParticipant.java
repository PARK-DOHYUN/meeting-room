package io.github.pdh.meeting_room.reservationParticipant;

import io.github.pdh.meeting_room.member.Member;
import io.github.pdh.meeting_room.reservation.Reservation;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@Entity
// JPA가 DB에서 꺼낼 때 쓰는 빈 생성자. 밖에서 new로 빈 객체를 못 만들게 protected
@NoArgsConstructor(access = AccessLevel.PROTECTED)
// 두 컬럼을 "묶어서" 유일하게: 같은 예약에 같은 회원은 한 번만
// 왜: @Column(unique = true)는 컬럼 하나짜리라서, member_id에 걸면
//     "한 회원은 평생 예약 하나만 참석"이 돼 버림
@Table(
        uniqueConstraints = @UniqueConstraint(
                name = "uk_participant_reservation_member",   // 제약 이름 (에러 로그에서 알아보기 쉽게)
                columnNames = {"reservation_id", "member_id"} // DB 컬럼 이름 (= @JoinColumn의 name)
        )
)
public class ReservationParticipant {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // 참석자 여러 명 → 예약 하나 (N:1)
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "reservation_id", nullable = false)
    private Reservation reservation;

    // 참석 기록 여러 개 → 회원 하나 (N:1)
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "member_id", nullable = false)
    private Member member;

    // 참석자 행은 "어느 예약에, 누가"가 있어야 의미가 있으니 둘 다 받음
    // 왜: 파라미터가 있어서 위의 빈 생성자와 충돌하지 않고, 값 없는 객체도 못 만듦
    @Builder
    public ReservationParticipant(Reservation reservation, Member member) {
        this.reservation = reservation;
        this.member = member;
    }
}