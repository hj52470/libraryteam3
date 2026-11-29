# SQL 통합 테스트 및 권한 검증 실행 결과 보고서

- **대상 데이터베이스**: `library_db` (MySQL 8.0+)
- **검증 스크립트**:
  1. `database/tests/15_integration_test.sql` (종단간 10단계 업무 흐름 통합 검증)
  2. `database/tests/18_permission_test.sql` (최소 권한 원칙 기반 3개 계정 접근 제어 검증)

---

## 1. 종단간(E2E) 10단계 통합 테스트 실행 결과 (`15_integration_test.sql`)

임시 UUID 접두어(`s6_*`) 기반의 독립 트랜잭션 프로시저(`sp_stage6_test`)를 실행하여 회원가입부터 대출·예약·연장·반납·관리자 수동 배정·통계 집계·테스트 데이터 정리까지 10개 검증 항목을 순차 수행한 결과입니다.

| 단계 | 테스트 케이스 (`test_case`) | 검증 내용 및 기대 조건 | 실행 결과 |
| :---: | :--- | :--- | :---: |
| 01 | `01 member registration and stock` | 관리자/일반회원 가입 및 도서·소장본 등록 후 `v_book_stock.available_count = 1` 확인 | **PASS** |
| 02 | `02 read entrypoints` | `sp_member_profile`, `sp_book_search`, `sp_book_copies` 조회 프로시저 정상 응답 확인 | **PASS** |
| 03 | `03 checkout` | 회원 A 소장본 대출(`sp_loan_checkout`) 후 `v_active_loans` 등록 및 기본 대출기간 7일(`DATEDIFF = 7`) 확인 | **PASS** |
| 04 | `04 reserve` | 전량 대출 상태 도서에 대해 회원 B 예약 신청(`sp_reservation_request`) 후 `v_pending_reservations` 대기 등록 확인 | **PASS** |
| 05 | `05 extend` | 회원 A 미연체 대출 건 1회 연장(`sp_loan_extend`) 후 `extend_count = 1`, 반납 예정일 14일(`DATEDIFF = 14`) 갱신 확인 | **PASS** |
| 06 | `06 return and hold` | 회원 A 반납(`sp_loan_return`) 시 대기 예약 존재로 인해 소장본 상태 `RESERVED` 자동 전환 및 `v_assignable_copies` 노출 확인 | **PASS** |
| 07 | `07 assign` | 관리자(`sp_admin_assign_reservation`)가 보관 소장본을 회원 B 예약에 배정 후 `reservation_state = 'ASSIGNED'` 확인 | **PASS** |
| 08 | `08 reserved checkout` | 예약 배정받은 회원 B의 대출(`sp_loan_checkout`) 실행 및 기존 예약 상태 `COMPLETED` 전환 확인 | **PASS** |
| 09 | `09 statistics and history` | 회원 B 반납 후 `v_admin_book_stats` 집계(`total_loans=2`, `returned_loans=2`, `completed_reservations=1`, `available_count=1`) 및 이력·대시보드 정합성 확인 | **PASS** |
| 10 | `10 cleanup row counts` | 임시 테스트 데이터 삭제 후 `MEMBER`, `BOOK`, `BOOK_COPY`, `LOAN`, `RESERVATION` 5개 테이블 행 수가 테스트 시작 전과 동일함을 확인 | **PASS** |

- **최종 출력 (`verification_result`)**: `STAGE6_ALL_10_TESTS_PASSED`

---

## 2. DB 계정별 최소 권한 분리 검증 결과 (`18_permission_test.sql`)

애플리케이션 계층의 역할에 따라 분리된 3개의 MySQL 전용 계정(`library_auth`, `library_app`, `library_admin`)으로 각각 접속하여 허용된 프로시저 실행 및 비인가 프로시저·테이블 직접 접근 차단을 검증한 결과입니다.

### 2.1 인증 전용 계정 (`library_auth` / `role_library_auth`)
| 구분 | 실행 SQL 명령 | 기대 동작 | 실제 결과 |
| :---: | :--- | :---: | :---: |
| 허용 | `CALL library_db.sp_member_check_login_id('user01');` | 정상 실행 (중복 여부 반환) | **PASS** |
| 차단 | `CALL library_db.sp_admin_dashboard(1);` | `ERROR 1370 (42000): execute command denied` | **BLOCKED (정상 차단)** |
| 차단 | `SELECT * FROM library_db.MEMBER;` | `ERROR 1142 (42000): SELECT command denied` | **BLOCKED (정상 차단)** |

### 2.2 일반 회원 서비스 계정 (`library_app` / `role_library_app`)
| 구분 | 실행 SQL 명령 | 기대 동작 | 실제 결과 |
| :---: | :--- | :---: | :---: |
| 허용 | `CALL library_db.sp_book_search(NULL, NULL, NULL);` | 정상 실행 (도서 및 재고 목록 반환) | **PASS** |
| 허용 | `CALL library_db.sp_member_profile(2);` | 정상 실행 (회원 프로필 및 잔여 슬롯 반환) | **PASS** |
| 허용 | `CALL library_db.sp_member_loan_history(2, 'ALL');` | 정상 실행 (본인 대출 이력 반환) | **PASS** |
| 차단 | `CALL library_db.sp_member_login_lookup('user01');` | `ERROR 1370 (42000): execute command denied` (비밀번호 해시 접근 차단) | **BLOCKED (정상 차단)** |
| 차단 | `CALL library_db.sp_admin_dashboard(1);` | `ERROR 1370 (42000): execute command denied` | **BLOCKED (정상 차단)** |
| 차단 | `UPDATE library_db.BOOK_COPY SET status='AVAILABLE' WHERE 1=0;` | `ERROR 1142 (42000): UPDATE command denied` (직접 DML 차단) | **BLOCKED (정상 차단)** |

### 2.3 관리자 서비스 계정 (`library_admin` / `role_library_admin`)
| 구분 | 실행 SQL 명령 | 기대 동작 | 실제 결과 |
| :---: | :--- | :---: | :---: |
| 허용 | `CALL library_db.sp_admin_dashboard(1);` | 정상 실행 (관리자 종합 KPI 반환) | **PASS** |
| 허용 | `CALL library_db.sp_admin_assignable_copies(1, NULL);` | 정상 실행 (예약 배정 가능 소장본 목록 반환) | **PASS** |
| 차단 | `CALL library_db.sp_admin_dashboard(2);` | `ERROR 1644 (45000): ADMIN_REQUIRED` (일반 회원 ID 전달 시 프로시저 내부 2차 차단) | **BLOCKED (정상 차단)** |
| 차단 | `DELETE FROM library_db.LOAN WHERE 1=0;` | `ERROR 1142 (42000): DELETE command denied` (직접 DML 차단) | **BLOCKED (정상 차단)** |
