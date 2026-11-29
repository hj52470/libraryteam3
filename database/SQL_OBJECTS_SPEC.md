# 데이터베이스 객체 명세서 (프로시저 29개 · VIEW 16개)

## 1. 스토어드 프로시저 목록 (총 29개)

| 번호 | 프로시저명 | 호출 권한 | 핵심 비즈니스 로직 설명 |
| :---: | :--- | :---: | :--- |
| 1 | `sp_member_register` | 인증(`auth`) | 신규 일반 회원(USER) 가입 처리 및 중복 아이디 차단 |
| 2 | `sp_member_check_login_id` | 인증(`auth`) | 회원가입 전 로그인 아이디 중복 여부(0/1) 확인 |
| 3 | `sp_member_login_lookup` | 인증(`auth`) | 로그인 검증을 위한 회원 정보 및 비밀번호 해시 조회 |
| 4 | `sp_require_admin` | 내부(`internal`) | 요청자의 ADMIN 권한 여부를 검증하는 내부 공통 프로시저 |
| 5 | `sp_admin_add_book` | 관리자(`admin`) | 신규 도서 서지 정보 등록 및 생성된 book_id 반환 |
| 6 | `sp_admin_update_book` | 관리자(`admin`) | 기존 도서의 제목, 저자, 출판사, 카테고리 정보 수정 |
| 7 | `sp_admin_add_copy` | 관리자(`admin`) | 특정 도서에 새로운 실물 소장본(AVAILABLE) 추가 |
| 8 | `sp_admin_delete_copy` | 관리자(`admin`) | 대출·예약 이력이 없는 AVAILABLE 상태의 소장본 삭제 |
| 9 | `sp_admin_delete_book` | 관리자(`admin`) | 대출·예약 이력이 없는 도서 서지 및 하위 소장본 일괄 삭제 |
| 10 | `sp_loan_checkout` | 회원(`app`) | 실물 소장본 대출 실행 (최대 2권, 연체 여부, 예약 배정 검증) |
| 11 | `sp_loan_return` | 회원(`app`) | 대출 도서 반납 처리 및 대기 예약 존재 시 RESERVED 전환 |
| 12 | `sp_loan_extend` | 회원(`app`) | 미연체 대출 건에 대한 1회(7일) 반납 예정일 연장 |
| 13 | `sp_reservation_request` | 회원(`app`) | 전량 대출 중인 도서에 대한 회원 예약 신청 등록 |
| 14 | `sp_reservation_cancel` | 회원(`app`) | 활성 예약 취소 및 배정되었던 소장본 상태 복구 |
| 15 | `sp_admin_assign_reservation` | 관리자(`admin`) | 반납 보관 중인 소장본(RESERVED)을 대기 예약자에게 배정 |
| 16 | `sp_admin_dashboard` | 관리자(`admin`) | 전체 회원, 장서, 대출, 연체, 예약 현황 종합 KPI 조회 |
| 17 | `sp_admin_member_stats` | 관리자(`admin`) | 일반 회원별 누적 대출, 현재 대출, 연체, 예약 통계 조회 |
| 18 | `sp_admin_book_stats` | 관리자(`admin`) | 도서별 소장 권수, 대출 건수, 예약 대기 현황 통계 조회 |
| 19 | `sp_admin_popular_books` | 관리자(`admin`) | 누적 대출 횟수 기준 상위 N개 인기 도서 순위 조회 |
| 20 | `sp_admin_category_stats` | 관리자(`admin`) | 카테고리별 장서 수, 대출률, 연체 현황 통계 조회 |
| 21 | `sp_admin_monthly_stats` | 관리자(`admin`) | 최근 12개월간 월별 대출·반납·예약 추이 통계 조회 |
| 22 | `sp_admin_active_loans` | 관리자(`admin`) | 현재 진행 중인 전체 대출 또는 연체 대출 목록 필터 조회 |
| 23 | `sp_admin_reservation_list` | 관리자(`admin`) | 예약 상태별(WAITING, ASSIGNED 등) 관리자 전체 목록 조회 |
| 24 | `sp_member_profile` | 회원(`app`) | 회원 개인 프로필 및 현재 대출 가능 잔여 슬롯 조회 |
| 25 | `sp_book_search` | 공통(`app/admin`) | 키워드(제목/저자), 카테고리, 도서 ID 조건별 실시간 재고 검색 |
| 26 | `sp_book_copies` | 공통(`app/admin`) | 특정 도서에 속한 개별 실물 소장본(copy_id) 목록 및 상태 조회 |
| 27 | `sp_member_loan_history` | 회원(`app`) | 회원 본인의 전체·진행중·연체·반납 완료 대출 이력 조회 |
| 28 | `sp_member_reservation_history` | 회원(`app`) | 회원 본인의 예약 신청, 배정 완료, 취소, 대출 전환 이력 조회 |
| 29 | `sp_admin_assignable_copies` | 관리자(`admin`) | 예약 배정이 가능한 보관 소장본(RESERVED 미배정) 목록 조회 |

## 2. 데이터베이스 VIEW 목록 (총 16종)

| VIEW 이름 | 집계 및 조회 역할 |
| :--- | :--- |
| `v_member_profile` / `v_member_loan_status` | 회원 기본 정보(비밀번호 해시 제외) 및 회원별 대출 가능 잔여 권수·연체 여부 집계 |
| `v_book_stock` | 도서별 총 소장본 수, 대출 가능(`AVAILABLE`), 대출 중(`LOANED`), 예약 보관(`RESERVED`) 수량 집계 |
| `v_loan_history` / `v_active_loans` / `v_overdue_loans` | 전체 대출 이력, 현재 미반납 대출 목록, 반납 예정일 경과 연체 대출 목록 및 연체 일수 산출 |
| `v_reservation_history` / `v_active_reservations` / `v_pending_reservations` | 전체 예약 이력, 활성 예약 목록, 소장본 미배정 대기 예약(`WAITING`) 목록 조회 |
| `v_assignable_copies` | 반납 후 예약 대기자 배정을 위해 보관 중인 소장본 목록 조회 |
| `v_admin_dashboard` / `v_admin_member_stats` / `v_admin_book_stats` | 관리자용 전체 현황 지표, 회원별 이용 통계, 도서별 상세 이용 통계 제공 |
| `v_admin_book_ranking` / `v_admin_category_stats` / `v_admin_monthly_stats` | 누적 대출 순위(`RANK`/`DENSE_RANK`), 카테고리별 대출률, 최근 12개월 월별 추이 집계 |
