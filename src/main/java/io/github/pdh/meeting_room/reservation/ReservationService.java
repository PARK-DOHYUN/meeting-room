package io.github.pdh.meeting_room.reservation;

import io.github.pdh.meeting_room.global.exception.BusinessException;
import io.github.pdh.meeting_room.global.exception.ErrorCode;
import io.github.pdh.meeting_room.member.Member;
import io.github.pdh.meeting_room.member.MemberRepository;
import io.github.pdh.meeting_room.reservation.dto.ReservationDetailResponse;
import io.github.pdh.meeting_room.reservation.dto.ReservationRequest;
import io.github.pdh.meeting_room.reservation.dto.ReservationResponse;
import io.github.pdh.meeting_room.room.Room;
import io.github.pdh.meeting_room.room.RoomRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ReservationService {
    private final ReservationRepository repository;
    private final RoomRepository roomRepository;
    private final MemberRepository memberRepository;
    private final Clock clock;

    // V1: 예약 만들기
    @Transactional
    public ReservationDetailResponse create(ReservationRequest request){
        LocalDateTime now = LocalDateTime.now(clock);
        // 회의실, 주최자 검사
        Room room = roomRepository.findById(request.roomId()).orElseThrow(() -> new BusinessException(ErrorCode.ROOM_NOT_FOUND));
        Member organizer = memberRepository.findById(request.organizerId()).orElseThrow(() -> new BusinessException(ErrorCode.MEMBER_NOT_FOUND));

        Reservation reservation;
        // 겹침 검사
        if(isOverlapping()) {
            throw  new BusinessException(ErrorCode.TIME_CONFLICT);
        }


        reservation = repository.save(request.toEntity(room,organizer));

        return ReservationDetailResponse.from(reservation,reservation.isNoShow(now),/*TODO: list*/);
    }

    // V2: 예약 상세 조회
    // V3: 예약 목록 + 회의실, 주최자, 상태, 날짜 검색 + 페이징
    // V4: 예약 시간 변경
    // V5: 체크인
    // V6: 예약 취소
    // V7: 참석자 추가
    // V8: 참석자 제외

    // TODO: 시간 겹침
    public boolean isOverlapping(){
        return true;
    }
}
