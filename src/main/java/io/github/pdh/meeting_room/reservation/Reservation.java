package io.github.pdh.meeting_room.reservation;

import io.github.pdh.meeting_room.global.common.BaseTimeEntity;
import io.github.pdh.meeting_room.global.exception.BusinessException;
import io.github.pdh.meeting_room.global.exception.ErrorCode;
import io.github.pdh.meeting_room.member.Member;
import io.github.pdh.meeting_room.room.Room;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Getter
@Entity
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Reservation extends BaseTimeEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(nullable = false, name = "room_id")
    private Room room;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(nullable = false, name = "organizer_id")
    private Member organizer;

    @Column(nullable = false, length = 50)
    private String title;

    @Column(nullable = false)
    private LocalDateTime startAt;

    @Column(nullable = false)
    private LocalDateTime endAt;

    @Column(nullable = false)
    @Enumerated(EnumType.STRING)
    private ReservationStatus status;

    private LocalDateTime checkedInAt;

    @Builder
    public Reservation(
            Room room, Member organizer, String title,
            LocalDateTime startAt, LocalDateTime endAt
    ) {
        this.room = room;
        this.organizer = organizer;
        this.title = title;
        this.startAt = startAt;
        this.endAt = endAt;
        this.status = ReservationStatus.RESERVED;
        this.checkedInAt = null;
    }

    // 체크 인
    public void checked_in(LocalDateTime now) {
        // 예약된 상태에서만 체크인이 가능함
        if (this.status == ReservationStatus.RESERVED) {

            // 시작 시간 10분 내외로 체크인이 가능하다
            if (!now.isBefore(this.startAt.minusMinutes(10))
                    && !now.isAfter(this.startAt.plusMinutes(10))) {
                this.status = ReservationStatus.CHECKED_IN;
                checkedInAt = now;
            } else {
                throw new BusinessException(ErrorCode.CHECK_IN_NOT_ALLOWED);
            }

        } else {
            throw new BusinessException(ErrorCode.INVALID_STATUS_TRANSITION);
        }
    }

    // 취소
    public void cencelled(LocalDateTime now) {
        // 예약된 상태에서만 취소 가능
        if (this.status == ReservationStatus.RESERVED) {
            if (now.isBefore(this.startAt)) {
                this.status = ReservationStatus.CANCELLED;
            } else {
                throw new BusinessException(ErrorCode.RESERVATION_ALREADY_STARTED);
            }
        } else {
            throw new BusinessException(ErrorCode.INVALID_STATUS_TRANSITION);
        }
    }

    // 시간 변경
    public void changeTime(LocalDateTime now, LocalDateTime startAt, LocalDateTime endAt) {
        // 겹침 시간 검사는 서비스에서
        // 예약된 상태에서만 시간 변경이 가능
        if (this.status == ReservationStatus.RESERVED) {
            if (now.isBefore(this.startAt)) {
                this.startAt = startAt;
                this.endAt = endAt;
            }else{
                throw new BusinessException(ErrorCode.RESERVATION_ALREADY_STARTED);
            }
        } else {
            throw new BusinessException(ErrorCode.INVALID_STATUS_TRANSITION);
        }
    }

    public boolean isNoShow(LocalDateTime now){
        if(!now.isAfter(startAt.plusMinutes(10)) || status != ReservationStatus.RESERVED){
            return false;
        }
            return true;
    }
}
