package io.github.pdh.meeting_room.member;

import io.github.pdh.meeting_room.global.dto.PageResponse;
import io.github.pdh.meeting_room.member.dto.MemberRequest;
import io.github.pdh.meeting_room.member.dto.MemberResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;


@RestController
@RequestMapping("/api/members")
@RequiredArgsConstructor
public class MemberController {

    private final MemberService service;

    // 회원 등록
    @PostMapping
    public ResponseEntity<MemberResponse> create(
            @RequestBody @Valid MemberRequest request){
        MemberResponse response = service.create(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    // 회원 단건 조회
    @GetMapping("/{memberId}")
    public MemberResponse findById(
            @PathVariable Long memberId){
        return service.findById(memberId);
    }

    // 회원 목록 조회
    @GetMapping
    public PageResponse<MemberResponse> findAll(
            @ParameterObject @PageableDefault(size = 10,sort = "id",direction = Sort.Direction.DESC) Pageable pageable){
        return PageResponse.from(service.findAll(pageable));
    }
}
