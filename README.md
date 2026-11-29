# 실물 소장본 식별 기반 모바일 도서관 대출·예약 통합 시스템

> **개발팀**: 데이터베이스 설계 및 구축 프로젝트 3팀

도서의 공통 서지 정보(`BOOK`)와 개별 실물 도서(`BOOK_COPY`)를 분리하여 소장본 단위의 실시간 상태(`AVAILABLE`, `LOANED`, `RESERVED`)를 추적하고, 모든 핵심 비즈니스 규칙을 MySQL 스토어드 프로시저(29개)로 캡슐화한 3계층(Android - FastAPI - MySQL) 모바일 도서관 통합 시스템입니다.

---

## 1. 시스템 아키텍처

```text
[Android App (Kotlin)]  <-- REST / JSON -->  [FastAPI Server (Python)]  <-- CALL sp_* -->  [MySQL 8.0 (library_db)]
```

- **Database (`database/`)**: MySQL 8.0+ (핵심 테이블 5개, 조회·통계 VIEW 16개, 스토어드 프로시저 29개, 최소 권한 기반 3개 DB 역할 분리)
- **Backend (`backend/`)**: Python FastAPI 중계 서버 (역할별 DB 커넥션 분리, SHA-256 해싱, `SQLSTATE 45000` 업무 예외 변환)
- **Mobile App (`android/`)**: Android Kotlin 네이티브 앱 (회원용 탐색·대출·예약 및 관리자용 대시보드·예약 배정)

---

## 2. 디렉터리 구조

```text
smart-library-archive/
├── README.md                              # 프로젝트 개요, 아키텍처 및 실행 가이드
├── .gitignore                             # 빌드 산출물 및 환경 설정 제외 규칙
├── database/
│   ├── SQL_OBJECTS_SPEC.md                # 스토어드 프로시저 29개 및 VIEW 16개 전체 명세
│   └── tests/
│       ├── 15_integration_test.sql        # 전체 업무 흐름 10단계 종단간(E2E) 통합 테스트
│       ├── 18_permission_test.sql         # 계정별 허용·차단 권한 검증 테스트
│       └── SQL_TEST_RESULTS.md            # 통합 테스트 및 권한 검증 실행 결과 보고서
├── backend/
│   ├── main.py                            # FastAPI REST API 서버
│   ├── requirements.txt                   # Python 패키지 의존성
│   └── run_server.bat                     # 로컬 서버 원클릭 실행 배치 파일
└── android/
    └── AndroidApp_Library/                # Android Studio 프로젝트 전체 소스
```

---

## 3. 설치 및 실행 가이드

### 3.1 데이터베이스 검증 (MySQL 8.0+)
- `database/SQL_OBJECTS_SPEC.md`에서 29개 프로시저 및 16개 VIEW의 입출력 역할을 확인할 수 있습니다.
- `database/tests/15_integration_test.sql`을 실행하여 회원가입·대출·연장·반납·예약·관리자 배정·통계 정합성 10단계 시나리오를 검증할 수 있습니다.
- `database/tests/18_permission_test.sql`을 통해 `library_auth`, `library_app`, `library_admin` 계정의 최소 권한 분리 동작을 확인할 수 있습니다.
- `database/tests/SQL_TEST_RESULTS.md`에서 위 두 테스트 스크립트의 단계별 실행 및 검증 결과(`STAGE6_ALL_10_TESTS_PASSED` 및 계정별 접근 제어 결과)를 확인할 수 있습니다.

### 3.2 FastAPI 백엔드 서버 실행
```bash
cd backend
pip install -r requirements.txt
uvicorn main:app --host 0.0.0.0 --port 8000
```
- 환경 변수(`DB_HOST`, `DB_PORT`, `DB_AUTH_PASS`, `DB_APP_PASS`, `DB_ADMIN_PASS`)를 통해 MySQL 접속 정보를 설정할 수 있습니다.
- 서버 실행 후 `http://127.0.0.1:8000/docs`에서 Swagger API 명세를 확인할 수 있습니다.

### 3.3 Android 모바일 앱 실행
1. Android Studio에서 `android/AndroidApp_Library` 폴더를 엽니다.
2. Gradle 동기화 완료 후 에뮬레이터(기본 접속 주소: `http://10.0.2.2:8000`)에서 앱을 실행합니다.
   - 실기기 테스트 시 `ApiClient.kt`의 `BASE_URL`을 PC의 로컬 IPv4 주소로 변경합니다.

---

## 4. 주요 운영 규칙 요약
- **대출 정책**: 회원 1인당 최대 **2권**, 기본 대출 기간 **7일**, 연체 도서 보유 시 신규 대출 제한
- **연장 정책**: 미연체 상태의 대출 건에 한해 **1회(7일)** 반납 예정일 연장 가능
- **예약 정책**: 해당 도서의 모든 실물 소장본이 대출 중일 때 예약 신청 가능, 반납 시 소장본 상태를 `RESERVED`로 자동 전환하여 관리자 배정 대기
