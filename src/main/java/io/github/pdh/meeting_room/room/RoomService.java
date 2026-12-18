package io.github.pdh.meeting_room.room;

import io.github.pdh.meeting_room.global.exception.BusinessException;
import io.github.pdh.meeting_room.global.exception.ErrorCode;
import io.github.pdh.meeting_room.reservation.ReservationRepository;
import io.github.pdh.meeting_room.reservation.ReservationStatus;
import io.github.pdh.meeting_room.room.dto.RoomRequest;
import io.github.pdh.meeting_room.room.dto.RoomResponse;
import io.github.pdh.meeting_room.room.dto.RoomUpdateRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.*;

@Service
@Transactional(readOnly = true)
@RequiredArgsConstructor
public class RoomService {

    private final RoomRepository repository;
    private final ReservationRepository reservationRepository;
    private final Clock clock;
    //  R1: 회의실 등록
    @Transactional
    public RoomResponse create(RoomRequest request){
        // 회의실 이름이 중복이면 예외
        if(repository.existsByName(request.name())){
           throw new BusinessException(ErrorCode.DUPLICATE_ROOM_NAME);
        }

        Room room = repository.save(request.toEntity());
        return RoomResponse.from(room);
    }

    //  R2: 회의실 단건 조회
    public RoomResponse findById(Long id){
        Room room = getRoom(id);
        return RoomResponse.from(room);
    }
    //  R3: 회의실 목록 + 최소 수용 인원, 활성 여부 검색 + 페이징
    public Page<RoomResponse> findAll(int capacity, Boolean active, Pageable pageable){

        Page<Room> rooms;

        // 최소 수용 인원 또는 활성 여부에 따라 분기
        if(active == null){
            rooms = repository.findAllByCapacityGreaterThanEqual(capacity, pageable);
        }else {
           rooms = repository.findAllByCapacityGreaterThanEqualAndActive(capacity,active,pageable);
        }

        return rooms.map(RoomResponse::from);
    }
    //  R4: 회의실 정보 부분 수정 (이름, 수용 인원)
    @Transactional
    public RoomResponse update(Long id,RoomUpdateRequest request){
        // 없는 회의실이면 예외
        Room room = getRoom(id);

        if(request.name() != null) {
            // 회의실 이름이 중복이면 예외
            if (repository.existsByNameAndIdNot(request.name(),id)) {
                throw new BusinessException(ErrorCode.DUPLICATE_ROOM_NAME);
            }
        }

        room.update(request.name(),request.capacity());
        repository.flush();
        return RoomResponse.from(room);
    }
    //  R5: 회의실 비활성화
    @Transactional
    public RoomResponse deactivate(Long id){
        Room room  = getRoom(id);

        if(room.isActive()){
            validateNoUpcomingReservations(id);
            room.toggleActive();
        }

        repository.flush();

        return RoomResponse.from(room);
    }

    //  R6: 회의실 다시 활성화
    @Transactional
    public RoomResponse activate(Long id){
        Room room  = getRoom(id);

        if(!room.isActive()){
            room.toggleActive();
        }

        repository.flush();

        return RoomResponse.from(room);
    }

    // TODO RM3:
    private void validateNoUpcomingReservations(Long id){
        LocalDateTime now = LocalDateTime.now(clock);

        if(reservationRepository.existsByRoomIdAndStatusAndStartAtAfter(id, ReservationStatus.RESERVED,now)){
            throw new BusinessException(ErrorCode.ROOM_HAS_UPCOMING_RESERVATIONS);
        }
    }


    // 회의실 찾기
    private Room getRoom(Long id){
        // 회의실을 찾을 수 없으면 예외
        return repository.findById(id).orElseThrow(() -> new BusinessException(ErrorCode.ROOM_NOT_FOUND));
    }
}
