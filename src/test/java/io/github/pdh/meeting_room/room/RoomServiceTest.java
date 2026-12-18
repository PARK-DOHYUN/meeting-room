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
import static org.assertj.core.api.Assertions.assertThatCode;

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
    @DisplayName("자기 이름 그대로 수정하면 성공하고 인원이 바뀐다")
    void update_same_roomName() {
        // given: 원래 인원은 20
        RoomResponse room = service.create(new RoomRequest("Test1", 20, 1));
        // 이름은 그대로, 인원은 다른 값(10)으로 보낸다
        // 왜: 원래 값과 같은 값을 보내면 update가 아무 일도 안 해도 통과해 버리니까
        RoomUpdateRequest request = new RoomUpdateRequest("Test1", 10);

        // when
        RoomResponse response = service.update(room.id(), request);

        // then: 예외 없이 이름은 유지, 인원은 10으로 바뀌었는지
        assertThat(response.name()).isEqualTo("Test1");
        assertThat(response.capacity()).isEqualTo(10);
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
    @DisplayName("인원만 수정하면 이름은 그대로 남고 인원만 바뀐다")
    void update_capacity() {
        // given
        RoomResponse room = service.create(new RoomRequest("Test1", 20, 1));
        // 이름은 null: "이름은 안 바꾼다"는 뜻
        RoomUpdateRequest request = new RoomUpdateRequest(null, 10);

        // when
        RoomResponse response = service.update(room.id(), request);

        // then: 이름이 null로 덮어써지지 않았는지 + 인원은 실제로 바뀌었는지
        assertThat(response.name()).isEqualTo("Test1");
        assertThat(response.capacity()).isEqualTo(10);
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

        // 가장 마지막에 저장한 회의실이 첫 번째
        assertThat(result.getContent().get(0).name())
                .isEqualTo("Test5");
    }

    @Test
    @DisplayName("비활성화를 두 번 해도 예외가 없고 비활성 상태가 유지된다")
    void deactivate_twice() {
        // given
        RoomResponse room = service.create(new RoomRequest("Test1", 20, 1));

        // when & then: 두 번 호출해도 예외가 없는지
        assertThatCode(() -> {
            service.deactivate(room.id());
            service.deactivate(room.id());
        }).doesNotThrowAnyException();

        // then: 두 번째 호출이 다시 활성화로 뒤집지 않았는지
        assertThat(service.findById(room.id()).active()).isFalse();
    }

    // ===== 목록 필터 =====

    // 필터 테스트 3개가 같은 데이터를 쓰니까 준비 과정을 메서드로 묶음
    // 왜: 테스트끼리는 데이터를 공유하면 안 되지만(롤백됨), "만드는 코드"는 공유해도 된다
    //     → 각 테스트가 이 메서드를 직접 불러서 자기 데이터를 새로 만든다
    private void createRoomsForFilter() {
        service.create(new RoomRequest("Small", 4, 1));                       // 4인, 활성
        RoomResponse mid = service.create(new RoomRequest("Mid", 10, 2));     // 10인
        service.create(new RoomRequest("Large", 20, 3));                      // 20인, 활성
        service.deactivate(mid.id());                                         // Mid만 비활성
    }

    @Test
    @DisplayName("minCapacity만 주면 활성 여부와 상관없이 인원으로만 거른다")
    void findAll_minCapacity() {
        // given
        createRoomsForFilter();

        // when: 10인 이상
        Page<RoomResponse> result = service.findAll(10, null, PageRequest.of(0, 10));

        // then: 4인실(Small)만 빠지고, 비활성인 Mid는 포함
        // extracting: 목록에서 name만 뽑아서 비교 / containsExactlyInAnyOrder: 순서 상관없이 정확히 이것들만
        assertThat(result.getContent())
                .extracting(RoomResponse::name)
                .containsExactlyInAnyOrder("Mid", "Large");
    }

    @Test
    @DisplayName("minCapacity와 active=true를 같이 주면 두 조건을 모두 만족하는 것만")
    void findAll_minCapacity_and_active() {
        // given
        createRoomsForFilter();

        // when: 10인 이상 + 활성
        Page<RoomResponse> result = service.findAll(10, true, PageRequest.of(0, 10));

        // then: Mid는 비활성이라 빠지고 Large만
        assertThat(result.getContent())
                .extracting(RoomResponse::name)
                .containsExactly("Large");
    }

    @Test
    @DisplayName("active=false로 주면 비활성 회의실만")
    void findAll_inactive() {
        // given
        createRoomsForFilter();

        // when: 인원 조건은 가장 넓게(1) + 비활성
        Page<RoomResponse> result = service.findAll(1, false, PageRequest.of(0, 10));

        // then
        assertThat(result.getContent())
                .extracting(RoomResponse::name)
                .containsExactly("Mid");
    }
}