package io.github.pdh.meeting_room.state.dto;

public record RoomStateResponse(
        Long roomId,
        String roomName,
        int reservationCount
) {
}
