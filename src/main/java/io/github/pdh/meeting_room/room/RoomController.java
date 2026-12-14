package io.github.pdh.meeting_room.room;

import io.github.pdh.meeting_room.room.dto.RoomRequest;
import io.github.pdh.meeting_room.room.dto.RoomResponse;
import io.github.pdh.meeting_room.room.dto.RoomUpdateRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.boot.context.properties.bind.DefaultValue;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/rooms")
@RequiredArgsConstructor
public class RoomController {

    private final RoomService service;

    @PostMapping
    public ResponseEntity<RoomResponse> create(
            @RequestBody @Valid RoomRequest request){
        RoomResponse response = service.create(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping("/{roomId}")
    public RoomResponse findById(
            @PathVariable Long roomId){
        return service.findById(roomId);
    }

    @GetMapping
    public Page<RoomResponse> findAll(
            @RequestParam(defaultValue = "2") int capacity,
            @RequestParam(required = false) Boolean active,
            @ParameterObject @PageableDefault(size = 10,sort = "id",direction = Sort.Direction.DESC) Pageable pageable){
        return service.findAll(capacity,active,pageable);

    }

    @PatchMapping("/{roomId}")
    public RoomResponse update(
            @PathVariable Long roomId,
            @RequestBody @Valid RoomUpdateRequest request){
        return service.update(roomId,request);
    }

    @PatchMapping("/{roomId}/deactivate")
    public RoomResponse deactivate(
            @PathVariable Long roomId){
       return service.deactivate(roomId);
    }

    @PatchMapping("/{roomId}/activate")
    public RoomResponse activate(
            @PathVariable Long roomId){
        return service.activate(roomId);
    }
}

