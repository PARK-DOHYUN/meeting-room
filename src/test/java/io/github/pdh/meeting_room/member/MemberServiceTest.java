package io.github.pdh.meeting_room.member;

import io.github.pdh.meeting_room.global.exception.BusinessException;
import io.github.pdh.meeting_room.global.exception.ErrorCode;
import io.github.pdh.meeting_room.member.dto.MemberRequest;
import io.github.pdh.meeting_room.member.dto.MemberResponse;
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

@SpringBootTest
@Transactional
public class MemberServiceTest {
    @Autowired
    MemberService service;

    @Autowired
    MemberRepository repository;

    @Test
    @DisplayName("회원 등록")
    void create_success(){
        // 회원 5명 등록
        for (int i = 1; i <= 5; i++){
            // given: 준비
            MemberRequest request = new MemberRequest("Test"+ i,"Test"+ i + "@example.com");
            // when: 실행
            MemberResponse response = service.create(request);
            // then: 확인
            assertThat(response.id()).isNotNull();
            assertThat(response.email()).isEqualTo("Test"+ i + "@example.com");
            assertThat(repository.existsByEmail("Test"+ i + "@example.com")).isTrue();
        }
    }

    @Test
    @DisplayName("회원 이메일 중복 등록")
    void create_duplication_email(){
        // given: 준비
        service.create(new MemberRequest("Test1", "Test1@example.com"));
        MemberRequest request = new MemberRequest("Test6", "Test1@example.com");

        // when & then: 실행 및 예외 확인
        assertThatThrownBy(() -> service.create(request))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.DUPLICATE_EMAIL);
    }

    @Test
    @DisplayName("없는 회원 조회")
    void findById_NotFound(){
            // given: 준비
            Long memberId = 10L;

            // when & then
            assertThatThrownBy(() -> service.findById(memberId))
                    .isInstanceOf(BusinessException.class)
                    .extracting("errorCode")
                    .isEqualTo(ErrorCode.MEMBER_NOT_FOUND);
    }

    @Test
    @DisplayName("회원 목록 페이징 조회")
    void findAll_Paging() {

        // given: 회원 5명 저장
        for (int i = 1; i <= 5; i++) {
            MemberRequest request = new MemberRequest(
                    "Test" + i,
                    "Test" + i + "@example.com"
            );
            service.create(request);
        }

        // when: 첫 페이지, 2개씩, ID 내림차순
        Pageable pageable = PageRequest.of(
                0,
                2,
                Sort.by(Sort.Direction.DESC, "id")
        );

        Page<MemberResponse> result = service.findAll(pageable);

        // then: 페이징 검증
        assertThat(result.getContent()).hasSize(2);
        assertThat(result.getTotalElements()).isEqualTo(5);
        assertThat(result.getTotalPages()).isEqualTo(3);
        assertThat(result.hasNext()).isTrue();

        // 가장 마지막에 저장한 회원이 첫 번째
        assertThat(result.getContent().get(0).email())
                .isEqualTo("Test5@example.com");
    }
}
