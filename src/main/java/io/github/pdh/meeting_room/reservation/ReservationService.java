package io.github.pdh.meeting_room.reservation;

import io.github.pdh.meeting_room.global.exception.BusinessException;
import io.github.pdh.meeting_room.global.exception.ErrorCode;
import io.github.pdh.meeting_room.member.Member;
import io.github.pdh.meeting_room.member.MemberRepository;
import io.github.pdh.meeting_room.reservation.dto.ReservationDetailResponse;
import io.github.pdh.meeting_room.reservation.dto.ReservationRequest;
import io.github.pdh.meeting_room.reservation.dto.ReservationResponse;
import io.github.pdh.meeting_room.reservation.dto.ReservationTimeRequest;
import io.github.pdh.meeting_room.reservationParticipant.ReservationParticipant;
import io.github.pdh.meeting_room.reservationParticipant.ReservationParticipantRepository;
import io.github.pdh.meeting_room.reservationParticipant.dto.ParticipantRequest;
import io.github.pdh.meeting_room.reservationParticipant.dto.ParticipantResponse;
import io.github.pdh.meeting_room.room.Room;
import io.github.pdh.meeting_room.room.RoomRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.*;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;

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
        // 4-3: 겹침 검사
        if (repository.existsByRoomIdAndStatusNotAndEndAtAfterAndStartAtBefore(room.getId(), ReservationStatus.CANCELLED, request.startAt(), request.endAt())) {
            throw new BusinessException(ErrorCode.TIME_CONFLICT);
        }

        // ===== 4. 저장 (모든 검사를 통과한 뒤에만) =====
        Reservation reservation = repository.save(request.toEntity(room, organizer));

        // 주최자도 참석자로 저장 (P1) → 참석 인원 = 참석자 행 수
        List<ReservationParticipant> participants = new ArrayList<>();
        participants.add(new ReservationParticipant(reservation, organizer));
        for (Member member : members) {
            participants.add(new ReservationParticipant(reservation, member));
        }
        participantRepository.saveAll(participants);

        return toDetailResponse(reservation, now);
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
    private void validateTime(
            LocalDateTime startAt,
            LocalDateTime endAt,
            LocalDateTime now) {

        // 길이는 분 단위로 한 번만 계산
        // 왜 분인가: toHours()는 버림이라 4시간 30분도 4가 돼서 통과해 버림
        long minutes = Duration.between(startAt, endAt).toMinutes();

        // T1 (V002): 같은 날, 30분 이상 4시간(240분) 이하
        // 시작 >= 끝인 경우는 길이가 0이나 음수라서 "< 30"에 함께 걸림
        if (!startAt.toLocalDate().equals(endAt.toLocalDate())
                || minutes < 30
                || minutes > 240) {
            throw new BusinessException(ErrorCode.INVALID_TIME_RANGE);
        }

        // T2 (V003): 30분 단위 (분은 00 또는 30, 초와 나노초는 0)
        if (startAt.getMinute() % 30 != 0
                || endAt.getMinute() % 30 != 0
                || startAt.getSecond() != 0
                || endAt.getSecond() != 0
                || startAt.getNano() != 0
                || endAt.getNano() != 0) {
            throw new BusinessException(ErrorCode.INVALID_TIME_UNIT);
        }

        // T3 (V004): 업무 시간 09:00 ~ 21:00 (경계 포함)
        LocalTime openingTime = LocalTime.of(9, 0);
        LocalTime closingTime = LocalTime.of(21, 0);

        if (startAt.toLocalTime().isBefore(openingTime)
                || endAt.toLocalTime().isAfter(closingTime)) {
            throw new BusinessException(ErrorCode.OUT_OF_BUSINESS_HOURS);
        }

        // T4 (V005): 시작은 현재보다 "미래", 그리고 오늘부터 14일 뒤 "날짜"까지
        // !isAfter: 시작 == 지금(정각)도 막음 (미래가 아니니까)
        // toLocalDate: 14일은 시각이 아니라 날짜 기준 → 14일 뒤 날짜면 몇 시든 가능
        if (!startAt.isAfter(now)
                || startAt.toLocalDate().isAfter(now.toLocalDate().plusDays(14))) {
            throw new BusinessException(ErrorCode.INVALID_RESERVATION_DATE);
        }
    }

    private Reservation getReservation(Long id) {
        Reservation reservation = repository.findById(id).orElseThrow(() -> new BusinessException(ErrorCode.RESERVATION_NOT_FOUND));
        return reservation;
    }

    // V2: 예약 상세 조회
    public ReservationDetailResponse findById(Long id) {
        Reservation reservation = getReservation(id);
        LocalDateTime now = LocalDateTime.now(clock);
        return toDetailResponse(reservation, now);
    }

    // V3: 예약 목록 + 회의실, 주최자, 상태, 날짜 검색 + 페이징
    public Page<ReservationResponse> findAll(Long roomId, Long organizerId, ReservationStatus status,
                                             LocalDate date, Pageable pageable) {
        Page<Reservation> reservations;

        LocalDateTime now = LocalDateTime.now(clock);
        LocalDateTime from = (date == null) ? null : date.atStartOfDay();
        LocalDateTime to = (date == null) ? null : date.plusDays(1).atStartOfDay();

        reservations = repository.search(roomId, organizerId, status, from, to, pageable);

        return reservations.map(r -> ReservationResponse.from(r, r.isNoShow(now)));
    }

    // V4: 예약 시간 변경
    @Transactional
    public ReservationDetailResponse changeTime(Long id, ReservationTimeRequest request) {
        LocalDateTime now = LocalDateTime.now(clock);

        Reservation reservation = getReservation(id);

        validateTime(request.startAt(),request.endAt(),now);

        if(!reservation.getRoom().isActive()){
            throw new BusinessException(ErrorCode.ROOM_INACTIVE);
        }

        reservation.changeTime(now,request.startAt(),request.endAt());

        if(repository.existsByRoomIdAndIdNotAndStatusNotAndEndAtAfterAndStartAtBefore(reservation.getRoom().getId(),
                reservation.getId() , ReservationStatus.CANCELLED,reservation.getStartAt(),reservation.getEndAt())){
            throw new BusinessException(ErrorCode.TIME_CONFLICT);
        }

        return toDetailResponse(reservation, now);
    }

    // V5: 체크인
    @Transactional
    public ReservationDetailResponse checkIn(Long id) {
        LocalDateTime now = LocalDateTime.now(clock);
        Reservation reservation = getReservation(id);   // 404 먼저
        reservation.checked_in(now);                    // 상태(409 V007) → 시간(409 V008) 검사는 엔티티가
        return toDetailResponse(reservation, now);
    }

    // V6: 예약 취소
    @Transactional
    public ReservationDetailResponse cancel(Long id) {
        LocalDateTime now = LocalDateTime.now(clock);
        Reservation reservation = getReservation(id);
        reservation.cencelled(now);                     // 상태(409 V007) → 시작 전인지(409 V009)
        return toDetailResponse(reservation, now);
    }


    // V7: 참석자 추가
    @Transactional
    public ReservationDetailResponse addParticipant(Long id, ParticipantRequest request) {
        LocalDateTime now = LocalDateTime.now(clock);

        // ===== 404 =====
        Reservation reservation = getReservation(id);
        Member member = memberRepository.findById(request.memberId())
                .orElseThrow(() -> new BusinessException(ErrorCode.MEMBER_NOT_FOUND));

        // ===== 409: 상태 → 시작 전인지 → P3 중복 → P4 인원 =====
        if (reservation.getStatus() != ReservationStatus.RESERVED) {
            throw new BusinessException(ErrorCode.INVALID_STATUS_TRANSITION);     // V007
        }
        if (!now.isBefore(reservation.getStartAt())) {                            // now < 시작이 아니면
            throw new BusinessException(ErrorCode.RESERVATION_ALREADY_STARTED);   // V009
        }
        if (participantRepository.existsByReservationIdAndMemberId(id, member.getId())) {
            throw new BusinessException(ErrorCode.DUPLICATE_PARTICIPANT);         // V011
        }
        // 참석자 행 수 = 지금 인원 (주최자 포함). 한 명 더 들어갈 자리가 있는지
        long count = participantRepository.countByReservationId(id);
        if (count + 1 > reservation.getRoom().getCapacity()) {
            throw new BusinessException(ErrorCode.CAPACITY_EXCEEDED);             // V010
        }

        // ===== 저장 =====
        participantRepository.save(new ReservationParticipant(reservation, member));

        return toDetailResponse(reservation, now);
    }

    // V8: 참석자 제외 (응답 204 → 돌려줄 값 없음)
    @Transactional
    public void removeParticipant(Long id, Long memberId) {
        LocalDateTime now = LocalDateTime.now(clock);

        // ===== 404: 예약 → 회원 → 참석자인지(P5) =====
        Reservation reservation = getReservation(id);
        memberRepository.findById(memberId)
                .orElseThrow(() -> new BusinessException(ErrorCode.MEMBER_NOT_FOUND));
        // DB에 있는 "그 행"을 찾아 둠 → 없으면 P5, 있으면 아래에서 이 행을 지움
        ReservationParticipant participant = participantRepository.findByReservationIdAndMemberId(id, memberId)
                .orElseThrow(() -> new BusinessException(ErrorCode.PARTICIPANT_NOT_FOUND));

        // ===== 409: 상태 → 시작 전인지 → 주최자 아닌지(P6) =====
        if (reservation.getStatus() != ReservationStatus.RESERVED) {
            throw new BusinessException(ErrorCode.INVALID_STATUS_TRANSITION);     // V007
        }
        if (!now.isBefore(reservation.getStartAt())) {
            throw new BusinessException(ErrorCode.RESERVATION_ALREADY_STARTED);   // V009
        }
        // Long은 객체 → == 말고 equals (128 이상에서 == 는 틀림)
        if (reservation.getOrganizer().getId().equals(memberId)) {
            throw new BusinessException(ErrorCode.CANNOT_REMOVE_ORGANIZER);       // V013
        }

        // ===== 삭제: 찾아 둔 행을 지움 (new로 만든 객체를 넘기면 아무것도 안 지워짐) =====
        participantRepository.delete(participant);
    }

    // 상세 응답 만들기 (V1, V2, V4~V7에서 같이 씀)
    // 왜: "참석자 조회 → 응답 변환 → 상세 DTO"가 매번 똑같아서 한 곳에 모음
    private ReservationDetailResponse toDetailResponse(Reservation reservation, LocalDateTime now) {
        List<ParticipantResponse> participants = participantRepository.findAllByReservationId(reservation.getId())
                .stream()
                .map(ParticipantResponse::from)
                .toList();
        return ReservationDetailResponse.from(reservation, reservation.isNoShow(now), participants);
    }

}
