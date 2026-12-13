# A구간 미니 프로젝트 2 — 회의실 예약 시스템 요구사항

2026-12-13 · 박도현

## 0. 시작 전에

이 프로젝트를 힌트 없이 끝내면 A구간(로그인 없는 CRUD·JPA) 범위에서 신입 지원자 수준으로 본다. 아래 체크리스트는 첫 프로젝트(도서 대출) 회고에서 나온 것이라, 작업하는 동안 옆에 두고 지킨다.

### 회고 체크리스트

- [ ] 요청 DTO는 id만 받는다. 엔티티 조회는 서비스에서 `findById` + `orElseThrow`
- [ ] 값을 바꾸는 서비스 메서드에는 `@Transactional`
- [ ] 연관관계는 `@ManyToOne(fetch = LAZY)` + `@JoinColumn`
- [ ] enum은 `@Enumerated(EnumType.STRING)`
- [ ] 계산할 수 있는 값은 저장하지 않는다
- [ ] 서비스 검사 순서: 존재(404) → 입력(400) → 상태(409)
- [ ] 날짜, 숫자 비교는 평범한 값 / 경계값 / 경계 + 1로 확인
- [ ] 서버가 정할 값은 파라미터로 받지 않는다
- [ ] 선택 파라미터는 `required = false` 또는 `defaultValue`
- [ ] 서비스 예외는 `BusinessException(ErrorCode)`만
- [ ] 새 API 주소가 기존 주소와 겹치지 않는지 확인
- [ ] 블록을 복사하면 조건, 에러 코드, 주석 세 곳 확인
- [ ] 새 쿼리는 H2에서 SQL로 먼저
- [ ] 작성 → 실행 → Swagger 확인(본문의 code까지) → 커밋 → 질문
- [ ] 기능 하나씩 끝내고 다음으로
- [ ] 커밋 메시지는 "종류: 무엇을"

### 진행 방식

| 항목 | 이번 규칙 |
| --- | --- |
| 어노테이션 | 처음 쓰거나 헷갈린 어노테이션은 `docs/annotations.md`에 기록 (출처 import / 붙이는 곳 / 하는 일 / 빼먹으면 / 헷갈리는 것) |
| 질문 | 개념 질문 위주. "코드 보여 줘"는 0~1번이 목표 |
| 질문할 때 같이 보낼 것 | 몇 단계 / 무엇을 하려는지 / 실행 결과나 `Caused by:` 줄 |
| 진행 기록 | `docs/progress.md`에 단계 체크와 "다음에 할 일 3줄" |
| 테스트 | 이번에는 필수 (9장) |

## 1. 목표

로그인 없는 회의실 예약 API를 혼자 만들어, 도서 대출에서 익힌 것을 힌트 없이 다시 쓰고 실무형 규칙(시간 겹침, 상태 전환, 시간 의존 테스트)을 처음으로 다룬다.

| 구분 | 내용 |
| --- | --- |
| 프로젝트 이름(예) | meeting-room, 패키지 io.github.park_dohyun.meetingroom |
| 복습할 것 | CRUD, DTO(record), 전역 예외, 검증, 페이징, 메서드 이름 쿼리, @ManyToOne, enum, 엔티티 메서드로 상태 변경, @Query |
| 새로 해 볼 것 | N:M을 중간 엔티티로 풀기, 시간 범위 겹침 검사, 상태 전환 규칙, 여러 필드를 함께 보는 검증, 선택 조건 4개 검색, LEFT JOIN 통계, Clock 주입, BaseTimeEntity, 테스트 코드 |
| 하지 않는 것 | 로그인/권한(주최자 확인 없음), 반복 예약, 알림, 동시성 제어(선택 도전), 프론트 화면 |
| 사용 기술 | Spring Boot 4, Java 21, Spring Data JPA, H2, Lombok, Validation, SpringDoc, JUnit 5 |

**도서 대출과 비교**

| 요소 | 도서 대출 | 회의실 예약 |
| --- | --- | --- |
| 엔티티 | 2개 | 4개 (회원, 회의실, 예약, 예약 참석자) |
| 연관관계 | 1:N 하나 | 1:N 여러 개 + N:M(중간 엔티티) |
| 핵심 충돌 규칙 | 같은 책 동시 대출 불가 | 같은 회의실 시간 겹침 불가 (끝 = 시작은 허용) |
| 상태 | 대출 중 / 반납 | 예약됨 / 체크인 / 취소, 허용되지 않는 전환은 409 |
| 현재 시각 | `LocalDate.now()` 직접 호출 | `Clock` 주입 (테스트에서 시각 고정) |
| 테스트 | 선택 | 필수 |

문서에 정하지 않은 부분(길이 제한, 메시지 문구, 정렬 등)은 스스로 정하고, 정한 이유를 리뷰 때 말할 수 있으면 된다.

## 2. 기능 목록

기능은 회원 3개, 회의실 6개, 예약 8개, 통계 1개로 총 18개다. "새 개념" 열이 이번 프로젝트의 핵심 연습 포인트다.

| 번호 | 영역 | 기능 | 새 개념 |
| --- | --- | --- | --- |
| M1 | 회원 | 회원 등록 (이메일 중복 불가) | |
| M2 | 회원 | 회원 단건 조회 | |
| M3 | 회원 | 회원 목록 조회 + 페이징 | |
| R1 | 회의실 | 회의실 등록 (이름 중복 불가) | BaseTimeEntity |
| R2 | 회의실 | 회의실 단건 조회 | |
| R3 | 회의실 | 회의실 목록 + 최소 수용 인원, 활성 여부 검색 + 페이징 | |
| R4 | 회의실 | 회의실 정보 부분 수정 (이름, 수용 인원) | |
| R5 | 회의실 | 회의실 비활성화 (앞으로의 예약이 있으면 불가) | 상태 규칙 + 현재 시각 |
| R6 | 회의실 | 회의실 다시 활성화 | |
| V1 | 예약 | 예약 만들기 (회의실, 주최자, 제목, 시작·끝 시각, 참석자 목록) | N:M, 시간 규칙, 겹침 검사, Clock |
| V2 | 예약 | 예약 상세 조회 (참석자 목록, 노쇼 여부 포함) | 계산 필드 + Clock |
| V3 | 예약 | 예약 목록 + 회의실·주최자·상태·날짜 검색 + 페이징 | 선택 조건 4개 |
| V4 | 예약 | 예약 시간 변경 | 자기 자신을 뺀 겹침 검사 |
| V5 | 예약 | 체크인 | 시간 창 안에서만 가능한 상태 전환 |
| V6 | 예약 | 예약 취소 | 상태 전환 |
| V7 | 예약 | 참석자 추가 | 수용 인원, 중복 검사 |
| V8 | 예약 | 참석자 제외 | 중간 엔티티 삭제 |
| S1 | 통계 | 기간별 회의실 예약 수 (0건 회의실 포함) | LEFT JOIN, 기간 조건 |

**선택 도전** (안 해도 A구간 완료로 인정)
- 주최자 시간 겹침: 같은 사람이 같은 시간대에 두 예약을 주최할 수 없음 (409)
- 회의실의 하루 예약 현황: `GET /api/rooms/{roomId}/schedule?date=` 로 그날 예약된 시간대 목록
- 동시에 같은 시간대 예약 요청 2개가 들어오면? 해결 방법을 하나 골라 적용하고 README에 이유 적기

## 3. 데이터 (엔티티, 관계)

엔티티는 4개다. 예약과 회원의 N:M(한 예약에 여러 참석자, 한 회원은 여러 예약에 참석)은 `@ManyToMany`를 쓰지 않고 중간 엔티티 ReservationParticipant로 푼다.

### BaseTimeEntity (공통 부모)

테이블이 아니라, 상속받은 엔티티에 컬럼을 넣어 주는 부모 클래스다. Member, Room, Reservation이 상속받는다.

| 필드 | 타입 | 설명 |
| --- | --- | --- |
| createdAt | LocalDateTime | 생성 시각, 자동 기록 |
| updatedAt | LocalDateTime | 수정 시각, 자동 기록 |

### Member (회원)

| 필드 | 타입 | 제약 | 설명 |
| --- | --- | --- | --- |
| id | Long | PK | |
| name | String | 필수, 1~20자 | 이름 |
| email | String | 필수, 이메일 형식, 최대 100자, 유일 | 등록 후 수정 불가 |

### Room (회의실)

| 필드 | 타입 | 제약 | 설명 |
| --- | --- | --- | --- |
| id | Long | PK | |
| name | String | 필수, 1~30자, 유일 | 예: "본관 3층 A" |
| capacity | int | 필수, 2~30 | 최대 수용 인원 (주최자 포함) |
| floor | int | 필수, 1~20 | 층 |
| active | boolean | 기본 true | false면 새 예약 불가 |

### Reservation (예약)

| 필드 | 타입 | 제약 | 설명 |
| --- | --- | --- | --- |
| id | Long | PK | |
| room | Room | 필수, @ManyToOne(LAZY), FK room_id | 어느 회의실 |
| organizer | Member | 필수, @ManyToOne(LAZY), FK organizer_id | 주최자 |
| title | String | 필수, 1~50자 | 회의 제목 |
| startAt | LocalDateTime | 필수 | 시작 시각 |
| endAt | LocalDateTime | 필수 | 끝 시각 |
| status | ReservationStatus | 필수, 문자열 저장 | 상태 |
| checkedInAt | LocalDateTime | 체크인 전에는 null | 실제 체크인 시각 |

### ReservationParticipant (예약 참석자, 중간 엔티티)

| 필드 | 타입 | 제약 | 설명 |
| --- | --- | --- | --- |
| id | Long | PK | |
| reservation | Reservation | 필수, @ManyToOne(LAZY), FK reservation_id | |
| member | Member | 필수, @ManyToOne(LAZY), FK member_id | |
| (reservation_id, member_id) | | **두 컬럼 묶음으로 유일** | 같은 사람이 같은 예약에 두 번 들어가지 않게 |

- **주최자도 참석자다.** 예약을 만들 때 주최자를 ReservationParticipant에도 저장한다. 그러면 "참석 인원 = 참석자 행 수"로 단순해진다.

### ReservationStatus (enum)

| 값 | 뜻 |
| --- | --- |
| RESERVED | 예약됨 (처음 상태) |
| CHECKED_IN | 체크인 완료 (실제 사용) |
| CANCELLED | 취소됨 |

- **노쇼(noShow)는 저장하지 않는다.** "RESERVED이고, 현재 시각이 시작 + 10분을 지났다"면 노쇼로 계산한다. 도서 대출의 연체(`isOverdue()`)와 같은 원리다. 다만 이번에는 현재 시각을 메서드 밖에서 받아야 테스트할 수 있다(6장 시간 규칙 참고).
- 기본은 단방향(@ManyToOne만)이다. 예약 상세에서 참석자 목록이 필요하면 ReservationParticipant를 예약 id로 조회해도 되고, Reservation에 @OneToMany를 두는 양방향을 선택해도 된다. 어느 쪽을 고른 이유를 리뷰 때 말한다.

## 4. ERD

```mermaid
erDiagram
    MEMBER ||--o{ RESERVATION : "주최 (organizer_id)"
    ROOM ||--o{ RESERVATION : "room_id"
    RESERVATION ||--o{ RESERVATION_PARTICIPANT : "reservation_id"
    MEMBER ||--o{ RESERVATION_PARTICIPANT : "참석 (member_id)"

    MEMBER {
        Long id PK
        String name
        String email UK
    }
    ROOM {
        Long id PK
        String name UK
        int capacity
        int floor
        boolean active
    }
    RESERVATION {
        Long id PK
        Long room_id FK
        Long organizer_id FK
        String title
        LocalDateTime start_at
        LocalDateTime end_at
        String status
        LocalDateTime checked_in_at
    }
    RESERVATION_PARTICIPANT {
        Long id PK
        Long reservation_id FK
        Long member_id FK
    }
```

회원은 예약을 주최(organizer_id)하고, 참석은 reservation_participant 한 줄로 기록된다. 같은 회원이 한 예약에 두 번 들어가지 않도록 두 FK를 묶어 UNIQUE(reservation_id, member_id)로 둔다. FK를 가진 쪽(N 쪽 테이블)이 연관관계의 주인이다.

## 5. API 표

API는 18개다. 목록은 모두 page/size/sort와 PageResponse를 쓴다. 기본 size는 10, 기본 정렬은 회원·회의실은 id 내림차순, 예약은 startAt 오름차순(빠른 시간부터)이다. 시각 형식은 `2026-12-21T10:00:00`이다.

| 번호 | 메서드 | URL | 요청 | 성공 응답 |
| --- | --- | --- | --- | --- |
| M1 | POST | /api/members | body: name, email | 201 + MemberResponse |
| M2 | GET | /api/members/{memberId} | | 200 + MemberResponse |
| M3 | GET | /api/members | query: page, size | 200 + PageResponse\<MemberResponse\> |
| R1 | POST | /api/rooms | body: name, capacity, floor | 201 + RoomResponse |
| R2 | GET | /api/rooms/{roomId} | | 200 + RoomResponse |
| R3 | GET | /api/rooms | query: minCapacity?, active?, page, size | 200 + PageResponse\<RoomResponse\> |
| R4 | PATCH | /api/rooms/{roomId} | body: name?, capacity? | 200 + RoomResponse |
| R5 | PATCH | /api/rooms/{roomId}/deactivate | 없음 | 200 + RoomResponse |
| R6 | PATCH | /api/rooms/{roomId}/activate | 없음 | 200 + RoomResponse |
| V1 | POST | /api/reservations | body: roomId, organizerId, title, startAt, endAt, participantIds | 201 + ReservationDetailResponse |
| V2 | GET | /api/reservations/{reservationId} | | 200 + ReservationDetailResponse |
| V3 | GET | /api/reservations | query: roomId?, organizerId?, status?, date?, page, size | 200 + PageResponse\<ReservationResponse\> |
| V4 | PATCH | /api/reservations/{reservationId}/time | body: startAt, endAt | 200 + ReservationDetailResponse |
| V5 | PATCH | /api/reservations/{reservationId}/check-in | 없음 | 200 + ReservationDetailResponse |
| V6 | PATCH | /api/reservations/{reservationId}/cancel | 없음 | 200 + ReservationDetailResponse |
| V7 | POST | /api/reservations/{reservationId}/participants | body: memberId | 201 + ReservationDetailResponse |
| V8 | DELETE | /api/reservations/{reservationId}/participants/{memberId} | | 204 |
| S1 | GET | /api/stats/rooms | query: from, to (날짜, 필수) | 200 + List\<RoomStatResponse\> |

- **검색 조건 (R3):** minCapacity가 있으면 capacity >= minCapacity, active가 있으면 그 값과 같은 것만.
- **검색 조건 (V3):** 4개 모두 선택이고 있는 것만 AND로 적용. date는 "그 날 시작하는 예약" (예: `2026-12-21` → 12-21 00:00 이상, 12-22 00:00 미만). 조건이 4개라 메서드 이름 쿼리로 경우를 다 나누면 16개가 필요하다. 다른 방법이 필요하다(8장 5단계 힌트).
- participantIds는 비어 있어도 된다. 주최자는 자동으로 참석자가 되므로 넣지 않는다.

### 응답 모양

| DTO | 필드 |
| --- | --- |
| MemberResponse | id, name, email, createdAt |
| RoomResponse | id, name, capacity, floor, active, createdAt, updatedAt |
| ReservationResponse (목록용) | id, roomId, roomName, organizerId, organizerName, title, startAt, endAt, status, noShow |
| ReservationDetailResponse (상세용) | ReservationResponse의 필드 + checkedInAt, participants(목록) |
| ParticipantResponse | memberId, name, email |
| RoomStatResponse | roomId, roomName, reservationCount |

### 예시: V1 예약 만들기 (현재가 2026-12-14 09:00이라고 가정)

요청:

```json
{
  "roomId": 1,
  "organizerId": 1,
  "title": "주간 회의",
  "startAt": "2026-12-21T10:00:00",
  "endAt": "2026-12-21T11:00:00",
  "participantIds": [2, 3]
}
```

응답 201:

```json
{
  "id": 1,
  "roomId": 1,
  "roomName": "본관 3층 A",
  "organizerId": 1,
  "organizerName": "박도현",
  "title": "주간 회의",
  "startAt": "2026-12-21T10:00:00",
  "endAt": "2026-12-21T11:00:00",
  "status": "RESERVED",
  "noShow": false,
  "checkedInAt": null,
  "participants": [
    { "memberId": 1, "name": "박도현", "email": "dohyun@example.com" },
    { "memberId": 2, "name": "김민수", "email": "minsu@example.com" },
    { "memberId": 3, "name": "이지은", "email": "jieun@example.com" }
  ]
}
```

### 예시: S1 통계 (`GET /api/stats/rooms?from=2026-12-01&to=2026-12-31`)

```json
[
  { "roomId": 2, "roomName": "본관 5층 B", "reservationCount": 7 },
  { "roomId": 1, "roomName": "본관 3층 A", "reservationCount": 4 },
  { "roomId": 3, "roomName": "별관 1층", "reservationCount": 0 }
]
```

취소된 예약은 세지 않는다. 예약이 0건인 회의실도 포함한다(도서 대출 통계와 반대). 기간은 startAt의 날짜가 from 이상, to 이하인 예약이다. 정렬은 예약 수 내림차순, 동점이면 스스로 정한다.

## 6. 규칙

규칙은 도서 대출처럼 두 종류로 나눈다. 값 하나만 보면 되는 것은 DTO 검증(@Valid)으로, 다른 값·DB·**현재 시각**과 비교해야 하는 것은 서비스에서 `BusinessException`으로 처리한다.

### 6-1. 입력 검증 (DTO + @Valid → 400 INVALID_INPUT)

| 대상 | 규칙 |
| --- | --- |
| 회원 name | 공백 불가, 1~20자 |
| 회원 email | 공백 불가, 이메일 형식, 최대 100자 |
| 회의실 name | 공백 불가, 1~30자 |
| 회의실 capacity | 필수, 2~30 |
| 회의실 floor | 필수, 1~20 |
| 회의실 수정(R4)의 name, capacity | null이면 안 바꿈, 값이 있으면 위와 같은 규칙 (빈 문자열은 400) |
| 예약 roomId, organizerId | 필수, 1 이상 |
| 예약 title | 공백 불가, 1~50자 |
| 예약 startAt, endAt | 필수 (미래인지는 여기서 검사하지 않음, 6-2 참고) |
| 예약 participantIds | 없어도 됨(빈 목록으로 봄), 각 값은 1 이상 |
| 참석자 추가 memberId | 필수, 1 이상 |
| 회의실 검색 minCapacity | 있으면 1~30 |
| 통계 from, to | 필수, 날짜 형식 |

### 6-2. 시간 규칙 (서비스 + Clock → 400)

예약 만들기(V1)와 시간 변경(V4)에 똑같이 적용한다. 위에서부터 검사한다.

| 번호 | 규칙 | 예 | 위반 시 |
| --- | --- | --- | --- |
| T1 | 시작 < 끝, 같은 날, 길이 30분 이상 4시간 이하 | 10:00~10:00 ✗, 10:00~14:30 ✗ | 400 INVALID_TIME_RANGE |
| T2 | 시작·끝은 30분 단위 (분은 00 또는 30, 초는 0) | 10:15 ✗ | 400 INVALID_TIME_UNIT |
| T3 | 업무 시간 안: 시작 09:00 이후, 끝 21:00 이전 (경계 포함) | 08:30~09:30 ✗, 20:30~21:00 ✓ | 400 OUT_OF_BUSINESS_HOURS |
| T4 | 시작은 현재보다 미래, 그리고 오늘부터 14일 뒤 날짜까지 | 어제 ✗, 15일 뒤 ✗ | 400 INVALID_RESERVATION_DATE |

- **현재 시각과 비교하는 검사는 `@Future` 대신 서비스에서 한다.** `@Future`는 컴퓨터 시계를 직접 읽어서, 테스트에서 "지금"을 바꿀 수 없다.
- **현재 시각은 모두 주입받은 `Clock`으로 얻는다.** 코드 어디에도 `LocalDateTime.now()`(괄호 안이 빈 것)가 없어야 한다. 엔티티 메서드는 현재 시각을 파라미터로 받는다(예: 노쇼 여부를 계산하는 메서드가 now를 받음).

### 6-3. 시간 겹침 (→ 409 TIME_CONFLICT)

같은 회의실에, 취소되지 않은 예약 중 시간이 겹치는 것이 있으면 예약할 수 없다. 끝난 시각과 다음 시작 시각이 같은 것은 겹침이 아니다.

| 기존 예약 | 새 예약 | 결과 | 이유 |
| --- | --- | --- | --- |
| 10:00~11:00 | 11:00~12:00 | ✓ 가능 | 끝 = 시작 (경계) |
| 10:00~11:00 | 09:00~10:00 | ✓ 가능 | 끝 = 시작 (경계) |
| 10:00~11:00 | 10:30~11:30 | ✗ 409 | 뒷부분 겹침 |
| 10:00~11:00 | 09:30~10:30 | ✗ 409 | 앞부분 겹침 |
| 10:00~12:00 | 10:30~11:00 | ✗ 409 | 안에 들어감 |
| 10:30~11:00 | 10:00~12:00 | ✗ 409 | 밖을 감쌈 |
| 10:00~11:00 (취소됨) | 10:00~11:00 | ✓ 가능 | 취소된 예약은 무시 |
| 다른 회의실 10:00~11:00 | 10:00~11:00 | ✓ 가능 | 회의실이 다름 |

- 위 6가지 겹침 모양을 **조건 하나**로 표현하는 방법을 스스로 찾는 것이 이번 프로젝트의 핵심이다. 두 범위가 겹치지 않는 경우를 먼저 생각해 보면 쉽다.
- 시간 변경(V4)에서는 **자기 자신을 빼고** 검사한다. 빼지 않으면 10:00~11:00을 10:00~11:30으로 늘리는 것이 자기와 겹쳐서 항상 409가 난다.

### 6-4. 상태 전환

| 행동 | 허용되는 상태 | 시간 조건 (now = Clock의 현재) | 결과 | 상태 위반 | 시간 위반 |
| --- | --- | --- | --- | --- | --- |
| 체크인 (V5) | RESERVED | 시작 10분 전 ≤ now ≤ 시작 10분 후 | CHECKED_IN, checkedInAt = now | 409 INVALID_STATUS_TRANSITION | 409 CHECK_IN_NOT_ALLOWED |
| 취소 (V6) | RESERVED | now < 시작 | CANCELLED | 409 INVALID_STATUS_TRANSITION | 409 RESERVATION_ALREADY_STARTED |
| 시간 변경 (V4) | RESERVED | now < (기존) 시작 | 시각 변경 | 409 INVALID_STATUS_TRANSITION | 409 RESERVATION_ALREADY_STARTED |
| 참석자 추가·제외 (V7, V8) | RESERVED | now < 시작 | 참석자 변경 | 409 INVALID_STATUS_TRANSITION | 409 RESERVATION_ALREADY_STARTED |

- 노쇼 = RESERVED이고 now > 시작 10분 후. 체크인 가능 시간이 끝난 뒤부터 노쇼다. 두 경계가 딱 맞물리는지 테스트로 확인한다.
- 상태를 바꾸는 코드와 "이 전환이 허용되는지" 검사를 어디에 둘지(엔티티, enum, 서비스) 스스로 정하고 이유를 리뷰 때 말한다.

### 6-5. 참석자

| 번호 | 규칙 | 위반 시 |
| --- | --- | --- |
| P1 | 주최자는 예약을 만들 때 자동으로 참석자가 된다 | |
| P2 | participantIds의 회원이 하나라도 없으면 예약하지 않는다 | 404 MEMBER_NOT_FOUND |
| P3 | participantIds에 같은 사람이 두 번 있거나 주최자가 들어 있으면 안 됨. 이미 참석자인 사람을 또 추가(V7)해도 안 됨 | 409 DUPLICATE_PARTICIPANT |
| P4 | 참석 인원(주최자 포함)은 회의실 capacity 이하 | 409 CAPACITY_EXCEEDED |
| P5 | 참석자가 아닌 사람을 제외(V8)하면 안 됨 | 404 PARTICIPANT_NOT_FOUND |
| P6 | 주최자는 제외할 수 없다 | 409 CANNOT_REMOVE_ORGANIZER |

### 6-6. 회원, 회의실

| 번호 | 규칙 | 위반 시 |
| --- | --- | --- |
| U1 | 회원 email은 중복될 수 없다 | 409 DUPLICATE_EMAIL |
| RM1 | 회의실 이름은 중복될 수 없다. 수정(R4)할 때는 **자기 자신을 빼고** 검사 (자기 이름 그대로 보내도 통과) | 409 DUPLICATE_ROOM_NAME |
| RM2 | 비활성 회의실에는 예약을 만들거나 시간을 옮길 수 없다 | 409 ROOM_INACTIVE |
| RM3 | 앞으로의 예약(RESERVED이고 시작이 now 이후)이 있는 회의실은 비활성화할 수 없다 | 409 ROOM_HAS_UPCOMING_RESERVATIONS |
| RM4 | 이미 비활성인 회의실을 비활성화(또는 활성인데 활성화)하면 에러 없이 200 | |
| RM5 | capacity를 줄여도 이미 있는 예약은 검사하지 않는다 (검사하도록 바꾸는 것은 선택 도전) | |
| S1 | 통계 기간: from ≤ to | 400 INVALID_PERIOD |

- RM4처럼 같은 요청을 여러 번 보내도 결과가 같은 성질을 **멱등성**이라고 한다. 왜 에러 대신 200으로 정했는지 리뷰 때 물어본다.

### 6-7. 검사 순서

여러 규칙이 동시에 걸리면 **존재(404) → 입력·시간(400) → 상태·충돌(409)** 순서다. 같은 등급 안에서는 이 문서의 표 순서를 따른다. 예약 만들기(V1)를 예로 들면:

1. 회의실, 주최자, 참석자가 있는지 (404)
2. T1 → T2 → T3 → T4 (400)
3. RM2 비활성 회의실 → P3 중복 참석자 → P4 수용 인원 → 시간 겹침 (409)

## 7. 에러 상황

ErrorCode는 26개다. 도메인별(C 공통 / M 회원 / R 회의실 / V 예약 / S 통계)로 묶고, 코드 앞글자와 묶음을 맞춘다. 메시지는 "왜 안 되는지(규칙)"를 쓴다.

| ErrorCode | 코드 | HTTP | 발생 상황 |
| --- | --- | --- | --- |
| INVALID_INPUT | C001 | 400 | @Valid DTO 검증 실패 (errors에 필드별 이유) |
| RESOURCE_NOT_FOUND | C002 | 404 | 없는 URL |
| METHOD_NOT_ALLOWED | C003 | 405 | URL은 있는데 메서드가 다름 |
| INVALID_PARAMETER | C004 | 400 | 파라미터 타입 불일치, 필수 파라미터 없음, 파라미터 검증(@Min 등) 실패, 없는 필드로 정렬 |
| INVALID_REQUEST_BODY | C005 | 400 | 깨진 JSON, 날짜·시각 형식 오류 |
| INTERNAL_ERROR | C999 | 500 | 그 외 전부 |
| MEMBER_NOT_FOUND | M001 | 404 | 없는 회원 (주최자, 참석자 포함) |
| DUPLICATE_EMAIL | M002 | 409 | U1 |
| ROOM_NOT_FOUND | R001 | 404 | 없는 회의실 |
| DUPLICATE_ROOM_NAME | R002 | 409 | RM1 |
| ROOM_INACTIVE | R003 | 409 | RM2 |
| ROOM_HAS_UPCOMING_RESERVATIONS | R004 | 409 | RM3 |
| RESERVATION_NOT_FOUND | V001 | 404 | 없는 예약 |
| INVALID_TIME_RANGE | V002 | 400 | T1 |
| INVALID_TIME_UNIT | V003 | 400 | T2 |
| OUT_OF_BUSINESS_HOURS | V004 | 400 | T3 |
| INVALID_RESERVATION_DATE | V005 | 400 | T4 |
| TIME_CONFLICT | V006 | 409 | 시간 겹침 (6-3) |
| INVALID_STATUS_TRANSITION | V007 | 409 | 허용되지 않는 상태에서 체크인, 취소, 변경 (6-4) |
| CHECK_IN_NOT_ALLOWED | V008 | 409 | 체크인 가능 시간이 아님 |
| RESERVATION_ALREADY_STARTED | V009 | 409 | 시작 시각이 지나 취소, 변경, 참석자 변경 불가 |
| CAPACITY_EXCEEDED | V010 | 409 | P4 |
| DUPLICATE_PARTICIPANT | V011 | 409 | P3 |
| PARTICIPANT_NOT_FOUND | V012 | 404 | P5 |
| CANNOT_REMOVE_ORGANIZER | V013 | 409 | P6 |
| INVALID_PERIOD | S001 | 400 | 통계 from > to |

**처음부터 핸들러에 넣을 예외** (도서 대출에서 빠뜨려서 500이 났던 것 포함)

| 상황 | 도서 대출에서 | 이번에 |
| --- | --- | --- |
| @Valid DTO 검증 실패 | C001 | C001 |
| 파라미터에 직접 붙인 검증 실패 | 처음엔 500 | C004 |
| 필수 파라미터 없음 (예: 통계 from) | 500 | C004 |
| 없는 필드로 정렬 (`?sort=abc`) | 500 | C004 |
| 타입 불일치, 깨진 JSON, 없는 URL, 메서드 다름 | C004, C005, C002, C003 | 같음 |

각 상황에서 어떤 예외 클래스가 나오는지는 일부러 요청을 보내 로그의 `Caused by:`에서 찾는다. 핸들러를 만들면 **어노테이션의 예외 클래스와 파라미터 타입이 같은지**, 응답 본문의 code가 우리 형식으로 나오는지 확인한다.

## 8. 구현 순서

9단계로 나눈다. 한 단계가 Swagger(또는 테스트)로 확인되고 커밋까지 끝나야 다음 단계로 간다. "찾아볼 것"은 `Ctrl + Q`로 설명을 보고 `docs/annotations.md`에 기록한다.

| 단계 | 할 일 | 기능 | 찾아볼 어노테이션·키워드 |
| --- | --- | --- | --- |
| 1 | 프로젝트, 설정, 공통 예외(7장 핸들러 전부), PageResponse, BaseTimeEntity, Clock 빈 | 공통 | `@MappedSuperclass`, `@Configuration`, `@Bean`, `java.time.Clock` |
| 2 | 회원 | M1~M3 | `@Email` |
| 3 | 회의실 + 검색 + 비활성화(RM3 제외) | R1~R6 | 메서드 이름 키워드 `GreaterThanEqual`, `Not` |
| 4 | 예약 만들기 (4개로 쪼개서) | V1 | 아래 표 |
| 5 | 예약 조회 | V2, V3 | `@Query`, `@Param` |
| 6 | 상태 변경 + 참석자 + RM3 | V4~V8, R5 | |
| 7 | 통계 | S1 | JPQL `LEFT JOIN ... ON` |
| 8 | 테스트 (9장) | 전부 | `@SpringBootTest`, `@Test`, `@DisplayName`, `@BeforeEach`, 테스트에서의 `@Transactional`, MockMvc, `@TestConfiguration` 또는 `@MockitoBean` |
| 9 | README(ERD, 설계 결정), 회고 | | |

### 4단계를 나눠서

| 순서 | 할 일 | 확인 | 찾아볼 것 |
| --- | --- | --- | --- |
| 4-1 | Reservation, ReservationParticipant 엔티티. 규칙 없이 저장만 (주최자 자동 참석 포함) | H2에서 테이블 3개의 FK, 참석자 테이블의 묶음 유일 제약 | `@Table`, `@UniqueConstraint` |
| 4-2 | T1~T4 시간 규칙 (Clock 사용) | 10:15, 08:30, 어제, 15일 뒤 → 각 400 | `LocalDateTime`의 `toLocalDate`, `getMinute`, `plusMinutes`, `Duration.between` |
| 4-3 | 시간 겹침 | 6-3 표 8줄 전부 | 메서드 이름 키워드 `Before`, `After`, `Not` (또는 `@Query`) |
| 4-4 | 참석자 P2~P4 | 없는 회원 404, 중복 409, 인원 초과 409 | 여러 id를 한 번에 조회하는 방법 (`findAllById` 또는 `In`) |

### 단계별 힌트 (막혔을 때만 읽기)

<details><summary>1단계: Clock 빈</summary>

설정 클래스에서 `Clock`을 빈으로 등록하고, 서비스는 생성자로 주입받는다. 현재 시각은 `LocalDateTime.now(clock)`처럼 Clock을 넘겨서 얻는다. 실제 실행에서는 시스템 시계, 테스트에서는 고정된 시계를 넣는다.

</details>

<details><summary>4-3단계: 겹침 조건</summary>

두 시간 범위가 겹치지 않는 경우는 두 가지뿐이다. 기존이 새 것보다 완전히 앞에 있거나, 완전히 뒤에 있거나. 그 두 경우가 "아닌" 것을 식으로 쓰면 겹침 조건이 된다. 먼저 H2에서 SQL로 6-3 표를 확인해 보고 옮긴다. 시간 변경(V4)에서는 id 조건이 하나 더 필요하다.

</details>

<details><summary>5단계: 선택 조건 4개 검색</summary>

JPQL에서 "파라미터가 null이면 이 조건은 항상 참"이 되도록 쓸 수 있다. `IS NULL`과 `OR`를 조합해 보자. date는 서비스에서 "그 날 0시 ~ 다음 날 0시" 범위로 바꿔 넘긴다. 조건이 더 많아지면 쓰는 Specification, QueryDSL은 이름만 알아 둔다.

</details>

<details><summary>7단계: 0건 회의실까지 세기</summary>

도서 대출 통계는 대출(Loan)에서 시작해서 기록이 없는 책은 빠졌다. 이번에는 회의실(Room)에서 시작해 LEFT JOIN한다. 두 가지를 H2에서 직접 비교해 본다: (1) 기간·취소 조건을 WHERE에 두면 0건 회의실이 어떻게 되는지, (2) `COUNT(*)`와 `COUNT(예약 별칭)`의 결과가 0건 회의실에서 어떻게 다른지.

</details>

## 9. 테스트 요구사항

서비스 테스트 최소 28개와 컨트롤러 테스트 최소 3개를 만든다. 규칙 테스트는 시각을 고정해서 돌린다(예: 현재 = 2026-12-14 09:00).

### 작성 규칙

| 규칙 | 이유 |
| --- | --- |
| 테스트 이름은 한글로 규칙을 설명 (예: "끝 시각과 시작 시각이 같으면 예약할 수 있다") | 테스트 목록이 곧 규칙 문서가 된다 |
| 본문은 given / when / then 주석으로 나눔 | 준비, 실행, 확인이 섞이지 않게 |
| 테스트끼리 데이터를 공유하지 않음 | 실행 순서가 바뀌면 결과가 달라지는 테스트를 막으려고 |
| 예외는 종류뿐 아니라 **ErrorCode까지** 확인 | 도서 대출의 R6(L003이 나온 버그)같은 실수를 잡으려고 |
| 코드에 `LocalDateTime.now()`가 없는지 검색해 본다 | 하나라도 있으면 그 부분은 시각을 고정해도 테스트가 흔들린다 |

### 필수 테스트 목록 (서비스)

| 영역 | 테스트 | 개수 |
| --- | --- | --- |
| 시간 규칙 | T1, T2, T3, T4 각각 위반 → 해당 ErrorCode | 4 |
| 시간 규칙 경계 | 20:30~21:00은 가능, 14일 뒤 날짜는 가능 | 2 |
| 겹침 | 6-3 표에서 최소 5줄 (끝 = 시작 허용, 뒷부분 겹침, 감쌈, 취소된 예약 무시, 다른 회의실) | 5 |
| 시간 변경 | 자기 자신과는 겹쳐도 가능 | 1 |
| 체크인 | 시작 10분 전 가능, 11분 전 409, 10분 후 가능, 11분 후 409, 취소된 예약 409 | 5 |
| 노쇼 | 시작 10분 후 false, 11분 후 true, 체크인한 예약은 false | 3 |
| 취소 | 시작 1분 전 가능, 시작 시각 정각 409 | 2 |
| 참석자 | 수용 인원 초과, 중복, 주최자 제외 불가 | 3 |
| 회의실 | 앞으로의 예약이 있으면 비활성화 409, 비활성 회의실 예약 409 | 2 |
| 통계 | 취소 제외, 0건 회의실 포함 | 1 |
| | **합계** | **28** |

### 필수 테스트 목록 (컨트롤러, MockMvc)

| 테스트 | 확인할 것 |
| --- | --- |
| 예약 만들기에 title 없이 요청 | 400, code C001, errors에 title |
| 통계에 from 없이 요청 | 400, code C004 (500 아님) |
| 예약 만들기 정상 | 201, 응답 JSON의 participants 개수 |

### 시각 고정 방법 (힌트)

- 고정 시계는 `Clock.fixed(...)`로 만든다. 테스트용 설정에서 운영용 Clock 빈 대신 이것이 쓰이게 한다.
- 체크인처럼 **한 테스트 안에서 시각을 바꿔야** 할 때는, 예약을 만들 때와 체크인할 때의 "지금"이 달라야 한다. 방법은 두 가지 중 고른다: (1) Clock을 목(mock)으로 두고 단계마다 돌려줄 시각을 바꾼다, (2) 시각을 바꿀 수 있는 테스트용 Clock 클래스를 직접 만든다.
- Boot 4에서는 테스트 어노테이션 이름과 패키지가 일부 바뀌었다(예: `@MockBean` 대신 `@MockitoBean`). 인터넷 예제를 보면 import가 맞는지 확인한다.

## 10. 완료 기준

아래를 모두 체크하면 코드 리뷰를 요청한다. 이 프로젝트까지 끝나면 A구간을 졸업하고 B구간(로그인, 게시판)으로 간다.

### 기능

- [ ] 18개 API가 Swagger에서 성공 응답을 돌려준다
- [ ] 26개 ErrorCode를 모두 테스트나 Swagger로 발생시켜, 응답 본문의 code까지 확인했다
- [ ] 500 응답이 나오는 요청이 없다 (잘못된 입력은 모두 4xx)
- [ ] H2에서 reservation_participant 테이블의 (reservation_id, member_id) 유일 제약을 확인했다

### 코드

- [ ] 0장 회고 체크리스트를 모두 지켰다
- [ ] 코드에 `LocalDateTime.now()`(빈 괄호)가 하나도 없다
- [ ] 테스트 28 + 3개가 모두 통과한다
- [ ] 메서드 이름은 소문자 동사, 한 이름 규칙으로 통일했다
- [ ] 새로 쓴 코드에 "무엇 + 왜" 주석을 달았다 (특히 규칙 검사 블록에는 규칙 번호)
- [ ] `docs/annotations.md`에 이번에 처음 쓴 어노테이션을 기록했다

### 문서

- [ ] README: 소개, 기술 스택, 실행 방법, Swagger·H2 주소, ERD, 설계 결정(아래 질문의 답)
- [ ] 회고 md: 도서 대출 회고의 실수가 다시 나왔는지 비교

### 설명할 수 있어야 하는 것 (리뷰 때 질문함)

- [ ] `@ManyToMany` 대신 중간 엔티티를 쓴 이유 2가지 이상
- [ ] 시간 겹침 조건을 어떻게 만들었고, 끝 = 시작이 왜 허용되는지
- [ ] `@Future` 대신 Clock을 쓴 이유
- [ ] 상태 전환 검사를 어디에 두었고 왜
- [ ] 통계에서 LEFT JOIN의 조건을 ON에 둔 이유, `COUNT(*)`를 쓰지 않은 이유
- [ ] 회의실 비활성화를 두 번 해도 200인 이유 (멱등성)
- [ ] 같은 회의실 같은 시간에 예약 요청 2개가 동시에 들어오면 지금 코드에서 무슨 일이 생기는지 (해결은 선택)
- [ ] 예약 목록 조회에서 실행되는 SQL 개수 (콘솔에서 직접 세어 보기, B구간 N+1의 예고편)
