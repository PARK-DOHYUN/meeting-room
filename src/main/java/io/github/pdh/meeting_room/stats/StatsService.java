package io.github.pdh.meeting_room.stats;

import io.github.pdh.meeting_room.global.exception.BusinessException;
import io.github.pdh.meeting_room.global.exception.ErrorCode;
import io.github.pdh.meeting_room.reservation.ReservationStatus;
import io.github.pdh.meeting_room.room.RoomRepository;
import io.github.pdh.meeting_room.stats.dto.RoomStatResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class StatsService {
    private final RoomRepository repository;

    public List<RoomStatResponse> roomStats(LocalDate from, LocalDate to) {
        if (from.isAfter(to)) {
            throw new BusinessException(ErrorCode.INVALID_PERIOD);
        }

        return repository.findRoomStats(ReservationStatus.CANCELLED, from.atStartOfDay(), to.plusDays(1).atStartOfDay());

    }
}
