package io.github.pdh.meeting_room.room;

import io.github.pdh.meeting_room.global.exception.BusinessException;
import io.github.pdh.meeting_room.global.exception.ErrorCode;
import io.github.pdh.meeting_room.room.dto.RoomRequest;
import io.github.pdh.meeting_room.room.dto.RoomResponse;
import io.github.pdh.meeting_room.room.dto.RoomUpdateRequest;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.AssertionsForClassTypes.assertThatCode;

@SpringBootTest
@Transactional
public class RoomServiceTest {

    @Autowired
    RoomService service;

    @Autowired
    RoomRepository repository;

    @Test
    @DisplayName("회의실 등록")
    void create_success() {
        // 회의실 5개 등록
        for (int i = 1; i <= 5; i++) {
            // given: 준비
            RoomRequest request = new RoomRequest("Test" + i, 20, i);
            // when: 실행
            RoomResponse response = service.create(request);
            // then: 확인
            assertThat(response.id()).isNotNull();
            assertThat(response.name()).isEqualTo("Test" + i);
            assertThat(repository.existsByName("Test" + i)).isTrue();
        }
    }

    @Test
    @DisplayName("회의실 중복 등록")
    void create_duplicate_roomName() {
        // given: 준비
        service.create(new RoomRequest("Test1", 20, 1));
        RoomRequest request = new RoomRequest("Test1", 20, 1);

        // when & then: 실행 및 예외 확인
        assertThatThrownBy(() -> service.create(request))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.DUPLICATE_ROOM_NAME);
    }

    @Test
    @DisplayName("자기 이름 그대로 수정 시")
    void update_same_roomName() {
        // given: 준비
        RoomResponse room1 = service.create(new RoomRequest("Test1", 20, 1));
        RoomUpdateRequest request = new RoomUpdateRequest("Test1", 20);

        // when
        RoomResponse response = service.update(room1.id(), request);

        // then
        assertThat(response.name()).isEqualTo("Test1");

    }

    @Test
    @DisplayName("다른 회의실 이름으로 수정 시")
    void update_duplicate_roomName() {
        // given: 준비
        RoomResponse room1 = service.create(new RoomRequest("Test1", 20, 1));
        RoomResponse room2 = service.create(new RoomRequest("Test2", 20, 1));

        RoomUpdateRequest request = new RoomUpdateRequest("Test1", 20);

        // when & then:
        // 다른 회의실에 중복의 이름으로 수정할 때
        assertThatThrownBy(() -> service.update(room2.id(), request))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.DUPLICATE_ROOM_NAME);
    }

    @Test
    @DisplayName("인원만 수정 시 원본의 이름이 남는지")
    void update_capacity() {
        // given: 준비
        RoomResponse room = service.create(new RoomRequest("Test1", 20, 1));

        RoomUpdateRequest request = new RoomUpdateRequest(null, 10);

        // when
        RoomResponse response = service.update(room.id(), request);

        // then
        assertThat(response.name()).isEqualTo("Test1");

    }

    @Test
    @DisplayName("없는 회의실 조회")
    void findById_NotFound() {
        // given: 준비
        Long roomId = 1L;

        // when & then
        assertThatThrownBy(() -> service.findById(roomId))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.ROOM_NOT_FOUND);
    }


    @Test
    @DisplayName("회의실 목록 페이징 조회")
    void findAll_Paging() {

        // given: 회의실 5개 저장
        for (int i = 1; i <= 5; i++) {
            RoomRequest request = new RoomRequest(
                    "Test" + i,
                    20,
                    i
            );
            service.create(request);
        }

        // when: 첫 페이지, 2개씩, ID 내림차순
        Pageable pageable = PageRequest.of(
                0,
                2,
                Sort.by(Sort.Direction.DESC, "id")
        );

        Page<RoomResponse> result = service.findAll(5, null, pageable);

        // then: 페이징 검증
        assertThat(result.getContent()).hasSize(2);
        assertThat(result.getTotalElements()).isEqualTo(5);
        assertThat(result.getTotalPages()).isEqualTo(3);
        assertThat(result.hasNext()).isTrue();

        // 가장 마지막에 저장한 회원이 첫 번째
        assertThat(result.getContent().get(0).name())
                .isEqualTo("Test5");
    }

    @Test
    @DisplayName("비활성화를 두 번해도 예외가 안 나는지")
    void deactivateRoom() {
        // given
        RoomResponse room = service.create(new RoomRequest("Test1", 20, 1));

        // when & then
        assertThatCode(() -> {
            service.deactivate(room.id());
            service.deactivate(room.id());
        }).doesNotThrowAnyException();
    }

}
