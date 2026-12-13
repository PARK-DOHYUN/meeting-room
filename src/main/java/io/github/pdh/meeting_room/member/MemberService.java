package io.github.pdh.meeting_room.member;

import io.github.pdh.meeting_room.member.dto.MemberRequest;
import io.github.pdh.meeting_room.member.dto.MemberResponse;
import io.github.pdh.meeting_room.member.MemberRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class MemberService {

    private static MemberRepository repository;

    @Transactional
    public MemberResponse create(MemberRequest request){

        // 이미 존재하는 이메일
        if(repository.existsByEmail(request.email())){

        }

        Member member = repository.save(request.toEntity());

        return MemberResponse.from(member);
    }

}
