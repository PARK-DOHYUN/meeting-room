package io.github.pdh.meeting_room.reservation;

import io.github.pdh.meeting_room.global.dto.PageResponse;
import io.github.pdh.meeting_room.reservation.dto.ReservationDetailResponse;
import io.github.pdh.meeting_room.reservation.dto.ReservationRequest;
import io.github.pdh.meeting_room.reservation.dto.ReservationResponse;
import io.github.pdh.meeting_room.reservation.dto.ReservationTimeRequest;
import io.github.pdh.meeting_room.reservationParticipant.dto.ParticipantRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;

@RestController
@RequestMapping("/api/reservations")
@RequiredArgsConstructor
public class ReservationController {

    private final ReservationService service;

    @PostMapping
    public ResponseEntity<ReservationDetailResponse> create(
            @RequestBody @Valid ReservationRequest request) {
        ReservationDetailResponse response = service.create(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping("/{reservationId}")
    public ReservationDetailResponse findById(
            @PathVariable Long reservationId){
        return service.findById(reservationId);
    }


    // V3: 예약 목록 + 검색
    @GetMapping
    public PageResponse<ReservationResponse> findAll(
            // 4개 모두 선택 → required = false (안 보내면 null)
            @RequestParam(required = false) Long roomId,
            @RequestParam(required = false) Long organizerId,
            @RequestParam(required = false) ReservationStatus status,
            // "2026-12-21" 형식의 문자열을 LocalDate로 바꿔 줌
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            // 기본: 10개씩, 시작 시각 빠른 순 (요구사항 5장)
            @ParameterObject @PageableDefault(size = 10, sort = "startAt", direction = Sort.Direction.ASC) Pageable pageable) {
        return PageResponse.from(service.findAll(roomId, organizerId, status, date, pageable));
    }
    // V4: 예약 시간 변경
    @PatchMapping("/{reservationId}/time")
    public ReservationDetailResponse changeTime(
            @PathVariable Long reservationId,
            @RequestBody @Valid ReservationTimeRequest request) {
        return service.changeTime(reservationId, request);
    }

    // V5: 체크인
    @PatchMapping("/{reservationId}/check-in")
    public ReservationDetailResponse checkIn(@PathVariable Long reservationId) {
        return service.checkIn(reservationId);
    }

    // V6: 예약 취소
    @PatchMapping("/{reservationId}/cancel")
    public ReservationDetailResponse cancel(@PathVariable Long reservationId) {
        return service.cancel(reservationId);
    }

    // V7: 참석자 추가 → 201
    @PostMapping("/{reservationId}/participants")
    public ResponseEntity<ReservationDetailResponse> addParticipant(
            @PathVariable Long reservationId,
            @RequestBody @Valid ParticipantRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(service.addParticipant(reservationId, request));
    }

    // V8: 참석자 제외 → 204
    @DeleteMapping("/{reservationId}/participants/{memberId}")
    public ResponseEntity<Void> removeParticipant(
            @PathVariable Long reservationId,
            @PathVariable Long memberId) {
        service.removeParticipant(reservationId, memberId);
        return ResponseEntity.noContent().build();
    }
}
