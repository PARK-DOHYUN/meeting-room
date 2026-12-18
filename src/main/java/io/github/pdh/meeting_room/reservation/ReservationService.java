package io.github.pdh.meeting_room.reservation;

import io.github.pdh.meeting_room.global.exception.BusinessException;
import io.github.pdh.meeting_room.global.exception.ErrorCode;
import io.github.pdh.meeting_room.member.Member;
import io.github.pdh.meeting_room.member.MemberRepository;
import io.github.pdh.meeting_room.reservation.dto.ReservationDetailResponse;
import io.github.pdh.meeting_room.reservation.dto.ReservationRequest;
import io.github.pdh.meeting_room.reservation.dto.ReservationResponse;
import io.github.pdh.meeting_room.reservationParticipant.ReservationParticipant;
import io.github.pdh.meeting_room.reservationParticipant.ReservationParticipantRepository;
import io.github.pdh.meeting_room.reservationParticipant.dto.ParticipantResponse;
import io.github.pdh.meeting_room.room.Room;
import io.github.pdh.meeting_room.room.RoomRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.*;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ReservationService {
    private final ReservationRepository repository;
    private final ReservationParticipantRepository participantRepository;
    private final RoomRepository roomRepository;
    private final MemberRepository memberRepository;
    private final Clock clock;

    // V1: 예약 만들기
    @Transactional
    public ReservationDetailResponse create(ReservationRequest request) {
        // 지금 시각은 메서드 시작에서 한 번만 구함
        LocalDateTime now = LocalDateTime.now(clock);

        // participantIds를 안 보내면 null → 빈 리스트로 바꿔서 아래에서 null 검사를 안 하게
        List<Long> participantIds = request.participantIds() == null
                ? List.of()
                : request.participantIds();

        // ===== 1. 존재 (404) =====
        Room room = roomRepository.findById(request.roomId())
                .orElseThrow(() -> new BusinessException(ErrorCode.ROOM_NOT_FOUND));
        Member organizer = memberRepository.findById(request.organizerId())
                .orElseThrow(() -> new BusinessException(ErrorCode.MEMBER_NOT_FOUND));
        List<Member> members = findMembers(participantIds);                       // P2

        // ===== 2. 입력·시간 (400) =====
        validateTime(request.startAt(), request.endAt(), now);                    // T1~T4

        // ===== 3. 상태·충돌 (409) — 6-7의 순서 그대로 =====
        if (!room.isActive()) {                                                   // RM2
            throw new BusinessException(ErrorCode.ROOM_INACTIVE);
        }
        validateNoDuplicate(participantIds, organizer.getId());                   // P3
        if (1 + participantIds.size() > room.getCapacity()) {                     // P4 (1 = 주최자)
            throw new BusinessException(ErrorCode.CAPACITY_EXCEEDED);
        }
        // TODO 4-3: 겹침 검사 — 레포지토리 existsBy... 메서드로
        // if (repository.existsBy...(room.getId(), CANCELLED, request.endAt(), request.startAt())) {
        //     throw new BusinessException(ErrorCode.TIME_CONFLICT);
        // }

        // ===== 4. 저장 (모든 검사를 통과한 뒤에만) =====
        Reservation reservation = repository.save(request.toEntity(room, organizer));

        // 주최자도 참석자로 저장 (P1) → 참석 인원 = 참석자 행 수
        List<ReservationParticipant> participants = new ArrayList<>();
        participants.add(new ReservationParticipant(reservation, organizer));
        for (Member member : members) {
            participants.add(new ReservationParticipant(reservation, member));
        }
        participantRepository.saveAll(participants);

        // ===== 5. 응답 =====
        List<ParticipantResponse> participantResponses = participants.stream()
                .map(ParticipantResponse::from)
                .toList();

        return ReservationDetailResponse.from(reservation, reservation.isNoShow(now), participantResponses);
    }

    // P2: 참석자 회원이 하나라도 없으면 404
    private List<Member> findMembers(List<Long> participantIds) {
        // findAllById는 없는 id를 에러 없이 빼고 돌려줌 → 개수로 확인
        List<Member> members = memberRepository.findAllById(participantIds);

        // 왜 HashSet으로 중복을 빼고 세나:
        // [2, 2]를 보내면 findAllById는 회원 1명만 돌려줌. 그대로 2와 비교하면
        // "중복"(409 P3)인데 "없는 회원"(404)으로 잘못 나가니까
        long distinctCount = new HashSet<>(participantIds).size();
        if (members.size() != distinctCount) {
            throw new BusinessException(ErrorCode.MEMBER_NOT_FOUND);
        }
        return members;
    }

    // P3: 같은 사람이 두 번 있거나, 주최자가 들어 있으면 409
    private void validateNoDuplicate(List<Long> participantIds, Long organizerId) {
        // Set은 중복을 허용 안 함 → 크기가 줄었으면 중복이 있었던 것
        boolean hasDuplicate = new HashSet<>(participantIds).size() != participantIds.size();
        if (hasDuplicate || participantIds.contains(organizerId)) {
            throw new BusinessException(ErrorCode.DUPLICATE_PARTICIPANT);
        }
    }

    // T1~T4 (4-2) — 만들기(V1)와 시간 변경(V4)에서 같이 씀
    private void validateTime(LocalDateTime startAt, LocalDateTime endAt, LocalDateTime now) {
        // TODO 4-2: T1 → T2 → T3 → T4 순서로 검사, 각각 V002~V005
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
