package io.github.pdh.meeting_room.member;

import io.github.pdh.meeting_room.global.exception.BusinessException;
import io.github.pdh.meeting_room.global.exception.ErrorCode;
import io.github.pdh.meeting_room.member.dto.MemberRequest;
import io.github.pdh.meeting_room.member.dto.MemberResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class MemberService {

    private final MemberRepository repository;

    // M1 : 회원 등록(이메일 중복 불가)
    @Transactional
    public MemberResponse create(MemberRequest request){

        // 이미 존재하는 이메일이면 예외
        if(repository.existsByEmail(request.email())){
            throw new BusinessException(ErrorCode.DUPLICATE_EMAIL);
        }

        Member member = repository.save(request.toEntity());

        return MemberResponse.from(member);
    }

    // M2 : 회원 단건 조회
    public MemberResponse findById(Long id){
        Member member = getMember(id);
        return MemberResponse.from(member);
    }

    // M3 : 회원 목록 조회
    public Page<MemberResponse> findByAll(Pageable pageable){
        Page<Member> members = repository.findAll(pageable);
        return members.map(MemberResponse::from);
    }


    // 회원 찾기
    private Member getMember(Long id){
        // 회원을 찾을 수 없으면 예외
        return repository.findById(id).orElseThrow(() -> new BusinessException(ErrorCode.MEMBER_NOT_FOUND));
    }
}
