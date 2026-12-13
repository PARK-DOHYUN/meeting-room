package io.github.pdh.meeting_room.global.dto;

import org.springframework.data.domain.Page;

import java.util.List;

public record PageResponse<T>(
        List<T> content,          // 이번 페이지의 데이터
        int page,                 // 현재 페이지 번호 (0부터)
        int size,                 // 한 페이지 크기
        long totalElements,       // 전체 개수
        int totalPages,           // 전체 페이지 수
        boolean hasNext
) {
    public static <T> PageResponse<T> from(Page<T> page) {
        return new PageResponse<>(
                page.getContent(),
                page.getNumber(),
                page.getSize(),
                page.getTotalElements(),
                page.getTotalPages(),
                page.hasNext()
        );
    }
}
