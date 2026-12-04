# Schedule Develop (일정 관리 앱 Develop)

Spring 7기 CH3 **일정 관리 앱 Develop** 프로젝트의 **Lv 0 선행 설계 문서**입니다.  
본 문서는 API 명세서(엔드포인트, Request/Response DTO JSON, HTTP Status Code)와 ERD(Mermaid `erDiagram`)의 기준을 정의하며, 이후 기능 구현 및 코드 리뷰 진행에 맞춰 지속적으로 동기화됩니다.

---

## 1. 프로젝트 개요 및 기술 스택

- **문서 상태**: Lv 0 선행 설계 확정 (구현 진행에 따라 코드와 동기화 예정)
- **개발 환경 (`build.gradle` · `application.properties` 기준)**
  - **Language**: Java `17`
  - **Framework**: Spring Boot `4.2.0`
  - **Web**: `spring-boot-starter-webmvc`
  - **ORM / Data**: `spring-boot-starter-data-jpa` (Hibernate / Spring Data JPA / JPA Auditing)
  - **Validation**: `spring-boot-starter-validation`
  - **Database**: MySQL (`schedule_develop`, `com.mysql:mysql-connector-j`)
  - **Utility**: Lombok

---

## 2. 공통 설계 규칙

1. **고유 식별자(PK) 규칙**
   - 모든 테이블(`users`, `schedules`, `comments`)은 고유 식별자 `id` (`BIGINT`, `PK`, `AUTO_INCREMENT`)를 가집니다.
2. **DTO 기반 응답 및 HTTP Status Code 명시**
   - 모든 API 응답은 Entity를 직접 반환하지 않고 전용 Response DTO로 변환하여 반환합니다.
   - `password` 등 민감한 정보는 모든 응답 DTO에서 제외합니다.
   - 요청 처리 결과에 맞는 HTTP Status Code(`200`, `201`, `204`, `400`, `401`, `403`, `404`, `409` 등)를 명확히 반환합니다.
3. **인증/인가 방식 (Cookie / Session)**
   - 로그인(`POST /api/login`) 성공 시 서버의 `HttpSession`에 로그인한 유저의 식별자(`userId`)를 저장하고, 클라이언트에 세션 쿠키(`Set-Cookie: JSESSIONID=...`)를 발급합니다.
   - 세션 인증이 필요한 API 호출 시 세션에서 `userId`를 조회하여 인증 여부를 검증합니다.
   - **미로그인(세션 없음/만료)**: `401 Unauthorized` 반환
   - **권한 없음(타인의 유저·일정·댓글 수정/삭제 시도)**: `403 Forbidden` 반환
4. **JPA Auditing (생성일 / 수정일 자동 관리)**
   - `createdAt`, `modifiedAt` 필드에 JPA Auditing(`@CreatedDate`, `@LastModifiedDate`)을 적용합니다.
   - **컬럼 매핑 기준**: Java Entity 및 API Response JSON의 필드명은 `createdAt`, `modifiedAt`을 사용하고, DB 테이블 컬럼명은 ERD 기준에 따라 각각 `created_at`, `updated_at`으로 매핑합니다.
5. **공통 에러 응답 형식 (`ErrorResponse` 예시)**
   - 예외 발생 시 일관된 JSON 형태로 상태 코드와 사유를 반환합니다.

```json
{
  "status": 400,
  "error": "Bad Request",
  "message": "입력값 검증에 실패했습니다."
}
```

---

## 3. ERD (Entity Relationship Diagram)

### 관계 요약
- **`User` 1 : N `Schedule`**: 한 명의 유저(`users`)는 여러 개의 일정(`schedules`)을 작성할 수 있습니다. (`schedules.user_id` -> `users.id`)
- **`User` 1 : N `Comment`** *(Lv 7 도전)*: 한 명의 유저(`users`)는 여러 개의 댓글(`comments`)을 작성할 수 있습니다. (`comments.user_id` -> `users.id`)
- **`Schedule` 1 : N `Comment`** *(Lv 7 도전)*: 하나의 일정(`schedules`)에는 여러 개의 댓글(`comments`)이 달릴 수 있습니다. (`comments.schedule_id` -> `schedules.id`)

```mermaid
erDiagram
    users ||--o{ schedules : "작성"
    users ||--o{ comments : "작성"
    schedules ||--o{ comments : "포함"

    users {
        BIGINT id PK "유저 고유 식별자 (AUTO_INCREMENT)"
        VARCHAR username "유저명 (NOT NULL)"
        VARCHAR email UK "이메일 (UNIQUE, NOT NULL)"
        VARCHAR password "비밀번호 (NOT NULL)"
        DATETIME created_at "생성일시 (JPA Auditing createdAt)"
        DATETIME updated_at "수정일시 (JPA Auditing modifiedAt)"
    }

    schedules {
        BIGINT id PK "일정 고유 식별자 (AUTO_INCREMENT)"
        BIGINT user_id FK "작성 유저 ID (users.id 참조, NOT NULL)"
        VARCHAR title "할일 제목 (NOT NULL)"
        TEXT contents "할일 내용 (NOT NULL)"
        DATETIME created_at "생성일시 (JPA Auditing createdAt)"
        DATETIME updated_at "수정일시 (JPA Auditing modifiedAt)"
    }

    comments {
        BIGINT id PK "댓글 고유 식별자 (AUTO_INCREMENT)"
        BIGINT user_id FK "작성 유저 ID (users.id 참조, NOT NULL)"
        BIGINT schedule_id FK "일정 ID (schedules.id 참조, NOT NULL)"
        TEXT contents "댓글 내용 (NOT NULL)"
        DATETIME created_at "생성일시 (JPA Auditing createdAt)"
        DATETIME updated_at "수정일시 (JPA Auditing modifiedAt)"
    }
```

### 테이블 컬럼 명세

#### 1) `users`
| 컬럼명 | 데이터 타입 | 제약조건 | 설명 |
| :--- | :--- | :--- | :--- |
| `id` | `BIGINT` | `PK`, `AUTO_INCREMENT`, `NOT NULL` | 유저 고유 식별자 |
| `username` | `VARCHAR(255)` | `NOT NULL` | 유저명 |
| `email` | `VARCHAR(255)` | `UNIQUE`, `NOT NULL` | 로그인용 이메일 (중복 불가) |
| `password` | `VARCHAR(255)` | `NOT NULL` | 비밀번호 (응답 DTO에서 항상 제외) |
| `created_at` | `DATETIME(6)` | `NOT NULL`, 수정 불가 | 생성일 (`createdAt`) |
| `updated_at` | `DATETIME(6)` | `NOT NULL` | 수정일 (`modifiedAt`) |

#### 2) `schedules`
| 컬럼명 | 데이터 타입 | 제약조건 | 설명 |
| :--- | :--- | :--- | :--- |
| `id` | `BIGINT` | `PK`, `AUTO_INCREMENT`, `NOT NULL` | 일정 고유 식별자 |
| `user_id` | `BIGINT` | `FK (users.id)`, `NOT NULL` | 작성 유저 식별자 |
| `title` | `VARCHAR(255)` | `NOT NULL` | 할일 제목 |
| `contents` | `TEXT` / `VARCHAR` | `NOT NULL` | 할일 내용 |
| `created_at` | `DATETIME(6)` | `NOT NULL`, 수정 불가 | 생성일 (`createdAt`) |
| `updated_at` | `DATETIME(6)` | `NOT NULL` | 수정일 (`modifiedAt`) |

#### 3) `comments` *(Lv 7 도전)*
| 컬럼명 | 데이터 타입 | 제약조건 | 설명 |
| :--- | :--- | :--- | :--- |
| `id` | `BIGINT` | `PK`, `AUTO_INCREMENT`, `NOT NULL` | 댓글 고유 식별자 |
| `user_id` | `BIGINT` | `FK (users.id)`, `NOT NULL` | 작성 유저 식별자 |
| `schedule_id` | `BIGINT` | `FK (schedules.id)`, `NOT NULL` | 대상 일정 식별자 |
| `contents` | `TEXT` / `VARCHAR` | `NOT NULL` | 댓글 내용 |
| `created_at` | `DATETIME(6)` | `NOT NULL`, 수정 불가 | 생성일 (`createdAt`) |
| `updated_at` | `DATETIME(6)` | `NOT NULL` | 수정일 (`modifiedAt`) |

---

## 4. API 명세서

### 전체 API 요약

| 도메인 | 기능 | HTTP Method | URI | 세션 인증 | 성공 Status Code | 실패 Status Code |
| :--- | :--- | :---: | :--- | :---: | :---: | :--- |
| **인증/유저** | 회원가입 | `POST` | `/api/users/signup` | 불필요 | `201 Created` | `400 Bad Request`, `409 Conflict` |
| **인증/유저** | 로그인 | `POST` | `/api/login` | 불필요 (세션 발급) | `200 OK` | `400 Bad Request`, `401 Unauthorized` |
| **인증/유저** | 로그아웃 | `POST` | `/api/logout` | 필요 (세션 무효화) | `204 No Content` | `401 Unauthorized` |
| **인증/유저** | 유저 전체 조회 | `GET` | `/api/users` | 불필요 | `200 OK` | - |
| **인증/유저** | 유저 단건 조회 | `GET` | `/api/users/{userId}` | 불필요 | `200 OK` | `404 Not Found` |
| **인증/유저** | 유저 수정 | `PATCH` | `/api/users/{userId}` | 필요 (본인) | `200 OK` | `400`, `401`, `403`, `404`, `409` |
| **인증/유저** | 유저 삭제 | `DELETE` | `/api/users/{userId}` | 필요 (본인) | `204 No Content` | `401 Unauthorized`, `403 Forbidden`, `404 Not Found` |
| **일정** | 일정 생성 | `POST` | `/api/schedules` | 필요 | `201 Created` | `400 Bad Request`, `401 Unauthorized` |
| **일정** | 일정 전체 조회 | `GET` | `/api/schedules` | 불필요 | `200 OK` | - |
| **일정 (Lv 8 도전)** | 일정 페이징 조회 | `GET` | `/api/schedules/page?page=0&size=10` | 불필요 | `200 OK` | `400 Bad Request` |
| **일정** | 일정 단건 조회 | `GET` | `/api/schedules/{scheduleId}` | 불필요 | `200 OK` | `404 Not Found` |
| **일정** | 일정 수정 | `PATCH` | `/api/schedules/{scheduleId}` | 필요 (작성자) | `200 OK` | `400`, `401`, `403`, `404` |
| **일정** | 일정 삭제 | `DELETE` | `/api/schedules/{scheduleId}` | 필요 (작성자) | `204 No Content` | `401 Unauthorized`, `403 Forbidden`, `404 Not Found` |
| **댓글 (Lv 7 도전)** | 댓글 생성 | `POST` | `/api/schedules/{scheduleId}/comments` | 필요 | `201 Created` | `400 Bad Request`, `401 Unauthorized`, `404 Not Found` |
| **댓글 (Lv 7 도전)** | 댓글 전체 조회 | `GET` | `/api/schedules/{scheduleId}/comments` | 불필요 | `200 OK` | `404 Not Found` |
| **댓글 (Lv 7 도전)** | 댓글 단건 조회 | `GET` | `/api/comments/{commentId}` | 불필요 | `200 OK` | `404 Not Found` |
| **댓글 (Lv 7 도전)** | 댓글 수정 | `PATCH` | `/api/comments/{commentId}` | 필요 (작성자) | `200 OK` | `400`, `401`, `403`, `404` |
| **댓글 (Lv 7 도전)** | 댓글 삭제 | `DELETE` | `/api/comments/{commentId}` | 필요 (작성자) | `204 No Content` | `401 Unauthorized`, `403 Forbidden`, `404 Not Found` |

---

### 4-1. 인증 / 유저 API (`/api/users`, `/api/login`, `/api/logout`)

#### 1) 회원가입 — `POST /api/users/signup`

| 항목 | 명세 |
| :--- | :--- |
| **Method / URI** | `POST /api/users/signup` |
| **세션 인증** | 불필요 |
| **Request Body** | `username` (필수), `email` (필수, 이메일 형식, 중복 불가), `password` (필수, **8자 이상**) |
| **성공 Status Code** | `201 Created` |
| **실패 Status Code** | `400 Bad Request` (입력값 누락·이메일 형식 오류·비밀번호 8자 미만)<br>`409 Conflict` (이미 등록된 이메일) |

**Request JSON**
```json
{
  "username": "김인성",
  "email": "insung@example.com",
  "password": "password1234"
}
```

**Response JSON (`201 Created` — `password` 제외)**
```json
{
  "id": 1,
  "username": "김인성",
  "email": "insung@example.com",
  "createdAt": "2026-12-03T12:00:00",
  "modifiedAt": "2026-12-03T12:00:00"
}
```

**실패 Response JSON 예시 (`400 Bad Request` / `409 Conflict`)**
```json
{
  "status": 400,
  "error": "Bad Request",
  "message": "비밀번호는 최소 8자 이상이어야 합니다."
}
```

---

#### 2) 로그인 — `POST /api/login`

| 항목 | 명세 |
| :--- | :--- |
| **Method / URI** | `POST /api/login` |
| **세션 인증** | 불필요 (성공 시 서버 세션에 `userId` 저장 및 `JSESSIONID` 쿠키 발급) |
| **Request Body** | `email` (필수), `password` (필수) |
| **성공 Status Code** | `200 OK` (`Set-Cookie: JSESSIONID=...; Path=/; HttpOnly`) |
| **실패 Status Code** | `400 Bad Request` (필수값 누락·이메일 형식 오류)<br>`401 Unauthorized` (이메일 미존재 또는 비밀번호 불일치) |

**Request JSON**
```json
{
  "email": "insung@example.com",
  "password": "password1234"
}
```

**Response JSON (`200 OK`)**
```json
{
  "id": 1,
  "username": "김인성",
  "email": "insung@example.com"
}
```

**실패 Response JSON 예시 (`401 Unauthorized`)**
```json
{
  "status": 401,
  "error": "Unauthorized",
  "message": "이메일 또는 비밀번호가 일치하지 않습니다."
}
```

---

#### 3) 로그아웃 — `POST /api/logout`

| 항목 | 명세 |
| :--- | :--- |
| **Method / URI** | `POST /api/logout` |
| **세션 인증** | 필요 (`Cookie: JSESSIONID=...`) — 세션 무효화(`invalidate`) |
| **Request Body** | 없음 |
| **성공 Status Code** | `204 No Content` (응답 본문 없음) |
| **실패 Status Code** | `401 Unauthorized` (유효한 로그인 세션이 없는 경우) |

---

#### 4) 유저 전체 조회 — `GET /api/users`

| 항목 | 명세 |
| :--- | :--- |
| **Method / URI** | `GET /api/users` |
| **세션 인증** | 불필요 |
| **Request Body** | 없음 |
| **성공 Status Code** | `200 OK` |
| **실패 Status Code** | - (등록된 유저가 없으면 빈 배열 `[]` 반환) |

**Response JSON (`200 OK` — `password` 제외)**
```json
[
  {
    "id": 1,
    "username": "김인성",
    "email": "insung@example.com",
    "createdAt": "2026-12-03T12:00:00",
    "modifiedAt": "2026-12-03T12:00:00"
  }
]
```

---

#### 5) 유저 단건 조회 — `GET /api/users/{userId}`

| 항목 | 명세 |
| :--- | :--- |
| **Method / URI** | `GET /api/users/{userId}` |
| **세션 인증** | 불필요 |
| **Path Variable** | `userId` (`Long`, 필수): 조회할 유저 ID |
| **성공 Status Code** | `200 OK` |
| **실패 Status Code** | `404 Not Found` (해당 `userId`의 유저가 존재하지 않는 경우) |

**Response JSON (`200 OK` — `password` 제외)**
```json
{
  "id": 1,
  "username": "김인성",
  "email": "insung@example.com",
  "createdAt": "2026-12-03T12:00:00",
  "modifiedAt": "2026-12-03T12:00:00"
}
```

---

#### 6) 유저 수정 — `PATCH /api/users/{userId}`

| 항목 | 명세 |
| :--- | :--- |
| **Method / URI** | `PATCH /api/users/{userId}` |
| **세션 인증** | **필요** (세션의 `userId`와 경로 변수 `userId` 일치 여부 검증) |
| **Path Variable** | `userId` (`Long`, 필수): 수정할 유저 ID |
| **Request Body** | `username` (선택, 전달 시 공백 불가), `email` (선택, 전달 시 이메일 형식·중복 불가) — **부분 수정 허용** (`null`이 아닌 전달된 필드만 반영하며, 수정할 필드가 모두 누락되면 `400 Bad Request`) |
| **성공 Status Code** | `200 OK` |
| **실패 Status Code** | `400 Bad Request` (입력값 오류)<br>`401 Unauthorized` (미로그인)<br>`403 Forbidden` (본인이 아닌 타인 계정 수정 시도)<br>`404 Not Found` (유저 미존재)<br>`409 Conflict` (변경하려는 이메일 중복) |

**Request JSON**
```json
{
  "username": "김인성_수정",
  "email": "insung_new@example.com"
}
```

**Response JSON (`200 OK` — `password` 제외)**
```json
{
  "id": 1,
  "username": "김인성_수정",
  "email": "insung_new@example.com",
  "createdAt": "2026-12-03T12:00:00",
  "modifiedAt": "2026-12-03T12:30:00"
}
```

---

#### 7) 유저 삭제 — `DELETE /api/users/{userId}`

| 항목 | 명세 |
| :--- | :--- |
| **Method / URI** | `DELETE /api/users/{userId}` |
| **세션 인증** | **필요** (세션의 `userId`와 경로 변수 `userId` 일치 여부 검증, 삭제 후 세션 무효화) |
| **Path Variable** | `userId` (`Long`, 필수): 삭제할 유저 ID |
| **Request Body** | 없음 |
| **성공 Status Code** | `204 No Content` (응답 본문 없음) |
| **실패 Status Code** | `401 Unauthorized` (미로그인)<br>`403 Forbidden` (본인이 아닌 타인 계정 삭제 시도)<br>`404 Not Found` (유저 미존재) |

---

### 4-2. 일정 API (`/api/schedules`)

#### 1) 일정 생성 — `POST /api/schedules`

| 항목 | 명세 |
| :--- | :--- |
| **Method / URI** | `POST /api/schedules` |
| **세션 인증** | **필요** (세션의 `userId`를 일정 작성자 `user_id`로 설정) |
| **Request Body** | `title` (필수, 할일 제목), `contents` (필수, 할일 내용) |
| **성공 Status Code** | `201 Created` |
| **실패 Status Code** | `400 Bad Request` (제목·내용 누락 또는 공백/길이 초과)<br>`401 Unauthorized` (미로그인) |

**Request JSON**
```json
{
  "title": "Spring Develop 과제",
  "contents": "쿠키/세션 기반 인증 및 일정 CRUD 구현"
}
```

**Response JSON (`201 Created`)**
```json
{
  "id": 1,
  "userId": 1,
  "username": "김인성",
  "title": "Spring Develop 과제",
  "contents": "쿠키/세션 기반 인증 및 일정 CRUD 구현",
  "createdAt": "2026-12-03T12:10:00",
  "modifiedAt": "2026-12-03T12:10:00"
}
```

---

#### 2) 일정 전체 조회 — `GET /api/schedules`

| 항목 | 명세 |
| :--- | :--- |
| **Method / URI** | `GET /api/schedules` |
| **세션 인증** | 불필요 |
| **Request Body** | 없음 |
| **정렬 기준** | 수정일(`modifiedAt` / `updated_at`) **내림차순(`DESC`)** |
| **성공 Status Code** | `200 OK` |
| **실패 Status Code** | - (등록된 일정이 없으면 빈 배열 `[]` 반환) |

**Response JSON (`200 OK`)**
```json
[
  {
    "id": 2,
    "userId": 1,
    "username": "김인성",
    "title": "두 번째 일정",
    "contents": "일정 페이징 조회 확인",
    "createdAt": "2026-12-03T12:15:00",
    "modifiedAt": "2026-12-03T12:20:00"
  },
  {
    "id": 1,
    "userId": 1,
    "username": "김인성",
    "title": "Spring Develop 과제",
    "contents": "쿠키/세션 기반 인증 및 일정 CRUD 구현",
    "createdAt": "2026-12-03T12:10:00",
    "modifiedAt": "2026-12-03T12:10:00"
  }
]
```

---

#### 3) 일정 페이징 조회 *(Lv 8 도전)* — `GET /api/schedules/page?page=0&size=10`

| 항목 | 명세 |
| :--- | :--- |
| **Method / URI** | `GET /api/schedules/page?page=0&size=10` |
| **세션 인증** | 불필요 |
| **Query Parameter** | `page` (`int`, 선택, 기본값 `0` — 0부터 시작)<br>`size` (`int`, 선택, 기본값 `10` — 페이지 크기) |
| **정렬 기준** | 수정일(`modifiedAt` / `updated_at`) **내림차순(`DESC`)** |
| **반환 필드** | `title`(할일 제목), `contents`(할일 내용), `commentCount`(댓글 개수), `createdAt`(작성일), `modifiedAt`(수정일), `username`(작성 유저명) *(+ `id`)* |
| **성공 Status Code** | `200 OK` |
| **실패 Status Code** | `400 Bad Request` (`page < 0` 또는 `size <= 0` 등 잘못된 페이징 파라미터) |

**Response JSON (`200 OK`)**
```json
{
  "content": [
    {
      "id": 2,
      "title": "두 번째 일정",
      "contents": "일정 페이징 조회 확인",
      "commentCount": 3,
      "username": "김인성",
      "createdAt": "2026-12-03T12:15:00",
      "modifiedAt": "2026-12-03T12:20:00"
    },
    {
      "id": 1,
      "title": "Spring Develop 과제",
      "contents": "쿠키/세션 기반 인증 및 일정 CRUD 구현",
      "commentCount": 1,
      "username": "김인성",
      "createdAt": "2026-12-03T12:10:00",
      "modifiedAt": "2026-12-03T12:10:00"
    }
  ],
  "page": 0,
  "size": 10,
  "totalElements": 2,
  "totalPages": 1,
  "first": true,
  "last": true
}
```

---

#### 4) 일정 단건 조회 — `GET /api/schedules/{scheduleId}`

| 항목 | 명세 |
| :--- | :--- |
| **Method / URI** | `GET /api/schedules/{scheduleId}` |
| **세션 인증** | 불필요 |
| **Path Variable** | `scheduleId` (`Long`, 필수): 조회할 일정 ID |
| **성공 Status Code** | `200 OK` |
| **실패 Status Code** | `404 Not Found` (해당 `scheduleId`의 일정이 존재하지 않는 경우) |

**Response JSON (`200 OK`)**
```json
{
  "id": 1,
  "userId": 1,
  "username": "김인성",
  "title": "Spring Develop 과제",
  "contents": "쿠키/세션 기반 인증 및 일정 CRUD 구현",
  "createdAt": "2026-12-03T12:10:00",
  "modifiedAt": "2026-12-03T12:10:00"
}
```

---

#### 5) 일정 수정 — `PATCH /api/schedules/{scheduleId}`

| 항목 | 명세 |
| :--- | :--- |
| **Method / URI** | `PATCH /api/schedules/{scheduleId}` |
| **세션 인증** | **필요** (세션의 `userId`와 일정 작성자 `schedule.user_id` 일치 검증) |
| **Path Variable** | `scheduleId` (`Long`, 필수): 수정할 일정 ID |
| **Request Body** | `title` (선택, 전달 시 공백 불가), `contents` (선택, 전달 시 공백 불가) — **부분 수정 허용** (`null`이 아닌 전달된 필드만 반영하며, 수정할 필드가 모두 누락되면 `400 Bad Request`) |
| **성공 Status Code** | `200 OK` |
| **실패 Status Code** | `400 Bad Request` (입력값 오류)<br>`401 Unauthorized` (미로그인)<br>`403 Forbidden` (작성자 외 타인이 수정 시도)<br>`404 Not Found` (일정 미존재) |

**Request JSON**
```json
{
  "title": "수정된 일정 제목",
  "contents": "수정된 일정 내용"
}
```

**Response JSON (`200 OK`)**
```json
{
  "id": 1,
  "userId": 1,
  "username": "김인성",
  "title": "수정된 일정 제목",
  "contents": "수정된 일정 내용",
  "createdAt": "2026-12-03T12:10:00",
  "modifiedAt": "2026-12-03T12:40:00"
}
```

---

#### 6) 일정 삭제 — `DELETE /api/schedules/{scheduleId}`

| 항목 | 명세 |
| :--- | :--- |
| **Method / URI** | `DELETE /api/schedules/{scheduleId}` |
| **세션 인증** | **필요** (세션의 `userId`와 일정 작성자 `schedule.user_id` 일치 검증) |
| **Path Variable** | `scheduleId` (`Long`, 필수): 삭제할 일정 ID |
| **Request Body** | 없음 |
| **성공 Status Code** | `204 No Content` (응답 본문 없음) |
| **실패 Status Code** | `401 Unauthorized` (미로그인)<br>`403 Forbidden` (작성자 외 타인이 삭제 시도)<br>`404 Not Found` (일정 미존재) |

---

### 4-3. 댓글 API (`/api/schedules/{scheduleId}/comments`, `/api/comments/{commentId}`) *(Lv 7 도전)*

#### 1) 댓글 생성 — `POST /api/schedules/{scheduleId}/comments`

| 항목 | 명세 |
| :--- | :--- |
| **Method / URI** | `POST /api/schedules/{scheduleId}/comments` |
| **세션 인증** | **필요** (세션의 `userId`를 댓글 작성자 `user_id`로 설정) |
| **Path Variable** | `scheduleId` (`Long`, 필수): 댓글을 작성할 일정 ID |
| **Request Body** | `contents` (필수, 댓글 내용, **최대 500자**) |
| **성공 Status Code** | `201 Created` |
| **실패 Status Code** | `400 Bad Request` (댓글 내용 누락·공백·길이 초과)<br>`401 Unauthorized` (미로그인)<br>`404 Not Found` (대상 일정 미존재) |

**Request JSON**
```json
{
  "contents": "API 명세 확인했습니다!"
}
```

**Response JSON (`201 Created`)**
```json
{
  "id": 1,
  "scheduleId": 1,
  "userId": 1,
  "username": "김인성",
  "contents": "API 명세 확인했습니다!",
  "createdAt": "2026-12-03T12:45:00",
  "modifiedAt": "2026-12-03T12:45:00"
}
```

---

#### 2) 댓글 전체 조회 — `GET /api/schedules/{scheduleId}/comments`

| 항목 | 명세 |
| :--- | :--- |
| **Method / URI** | `GET /api/schedules/{scheduleId}/comments` |
| **세션 인증** | 불필요 |
| **Path Variable** | `scheduleId` (`Long`, 필수): 댓글 목록을 조회할 일정 ID |
| **성공 Status Code** | `200 OK` |
| **실패 Status Code** | `404 Not Found` (대상 일정이 존재하지 않는 경우) |

**Response JSON (`200 OK`)**
```json
[
  {
    "id": 1,
    "scheduleId": 1,
    "userId": 1,
    "username": "김인성",
    "contents": "API 명세 확인했습니다!",
    "createdAt": "2026-12-03T12:45:00",
    "modifiedAt": "2026-12-03T12:45:00"
  }
]
```

---

#### 3) 댓글 단건 조회 — `GET /api/comments/{commentId}`

| 항목 | 명세 |
| :--- | :--- |
| **Method / URI** | `GET /api/comments/{commentId}` |
| **세션 인증** | 불필요 |
| **Path Variable** | `commentId` (`Long`, 필수): 조회할 댓글 ID |
| **성공 Status Code** | `200 OK` |
| **실패 Status Code** | `404 Not Found` (해당 `commentId`의 댓글이 존재하지 않는 경우) |

**Response JSON (`200 OK`)**
```json
{
  "id": 1,
  "scheduleId": 1,
  "userId": 1,
  "username": "김인성",
  "contents": "API 명세 확인했습니다!",
  "createdAt": "2026-12-03T12:45:00",
  "modifiedAt": "2026-12-03T12:45:00"
}
```

---

#### 4) 댓글 수정 — `PATCH /api/comments/{commentId}`

| 항목 | 명세 |
| :--- | :--- |
| **Method / URI** | `PATCH /api/comments/{commentId}` |
| **세션 인증** | **필요** (세션의 `userId`와 댓글 작성자 `comment.user_id` 일치 검증) |
| **Path Variable** | `commentId` (`Long`, 필수): 수정할 댓글 ID |
| **Request Body** | `contents` (필수, 수정할 댓글 내용, **최대 500자**) |
| **성공 Status Code** | `200 OK` |
| **실패 Status Code** | `400 Bad Request` (입력값 오류·댓글 내용 500자 초과)<br>`401 Unauthorized` (미로그인)<br>`403 Forbidden` (작성자 외 타인이 수정 시도)<br>`404 Not Found` (댓글 미존재) |

**Request JSON**
```json
{
  "contents": "수정된 댓글 내용입니다."
}
```

**Response JSON (`200 OK`)**
```json
{
  "id": 1,
  "scheduleId": 1,
  "userId": 1,
  "username": "김인성",
  "contents": "수정된 댓글 내용입니다.",
  "createdAt": "2026-12-03T12:45:00",
  "modifiedAt": "2026-12-03T12:50:00"
}
```

---

#### 5) 댓글 삭제 — `DELETE /api/comments/{commentId}`

| 항목 | 명세 |
| :--- | :--- |
| **Method / URI** | `DELETE /api/comments/{commentId}` |
| **세션 인증** | **필요** (세션의 `userId`와 댓글 작성자 `comment.user_id` 일치 검증) |
| **Path Variable** | `commentId` (`Long`, 필수): 삭제할 댓글 ID |
| **Request Body** | 없음 |
| **성공 Status Code** | `204 No Content` (응답 본문 없음) |
| **실패 Status Code** | `401 Unauthorized` (미로그인)<br>`403 Forbidden` (작성자 외 타인이 삭제 시도)<br>`404 Not Found` (댓글 미존재) |

---

## 5. HTTP Status Code 정책 요약

| Status Code | 의미 | 적용 상황 |
| :---: | :--- | :--- |
| `200 OK` | 조회·로그인·수정 성공 | 단건/전체/페이징 조회, 로그인, 유저·일정·댓글 수정 |
| `201 Created` | 리소스 생성 성공 | 회원가입, 일정 생성, 댓글 생성 |
| `204 No Content` | 본문 없는 처리 성공 | 로그아웃, 유저 삭제, 일정 삭제, 댓글 삭제 |
| `400 Bad Request` | 잘못된 요청/검증 실패 | 필수값 누락·공백, 비밀번호 8자 미만, 이메일 형식 오류, 댓글 내용 500자 초과, 잘못된 페이징 파라미터 |
| `401 Unauthorized` | 인증 실패 | 미로그인 상태에서 세션 필요 API 호출, 로그인 시 이메일/비밀번호 불일치 |
| `403 Forbidden` | 인가 실패 | 로그인한 사용자가 타인의 유저·일정·댓글을 수정 또는 삭제 시도 |
| `404 Not Found` | 리소스 미존재 | 존재하지 않는 `userId`, `scheduleId`, `commentId` 조회·수정·삭제 |
| `409 Conflict` | 리소스 충돌 | 회원가입 또는 유저 수정 시 이미 존재하는 `email` 사용 |
