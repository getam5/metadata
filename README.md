# Metadata Dictionary

Oracle DB 스키마 메타데이터를 수집하고 데이터 사전 형태로 조회, 점검, 보정, 이관할 수 있는 Spring Boot 기반 관리 애플리케이션입니다.

## 주요 기능

* 대시보드에서 수집 현황, 미작성 코멘트, 표준화 이슈, 최근 작업 이력을 확인합니다.
* 테이블, 컬럼, 제약조건, 인덱스 메타데이터를 조회하고 CSV/Excel로 다운로드합니다.
* 배치 실행으로 원본 DB 메타데이터를 수집하고 실행 이력을 관리합니다.
* 컬럼명, 설명, 코멘트 보정값을 관리하고 변경 이력을 남깁니다.
* 코멘트 미작성 컬럼과 컬럼명 표준화 점검 결과를 별도 화면에서 확인합니다.
* 표준 용어와 약어 사전을 관리하고 컬럼명 표준화 점검에 활용합니다.
* 약어 사전은 화면 CRUD와 Excel 다운로드, 양식 다운로드, Excel 업로드를 지원합니다.
* 보정 완료된 컬럼 코멘트를 원본 DB에 반영하기 위한 이관 메뉴와 실행 이력을 제공합니다.
* ADMIN/USER 권한에 따라 관리 기능과 조회 기능 접근을 분리합니다.

## 메뉴 구성

상단 메뉴는 역할별 드롭다운으로 정리되어 있습니다.

* 대시보드
* 사전 조회: 테이블, 컬럼, 제약조건, 인덱스
* 품질 점검: 코멘트 미작성, 컬럼명 점검, 표준 용어 사전
* 컬럼 보정: 컬럼 수정, 수정 이력, 이관
* 배치/운영: 운영 가이드, 배치 실행 이력, 수집 대상 스키마
* 시스템 관리: 사용자 관리

## 최근 작업 기록

* 상단 메뉴를 드롭다운 구조로 재구성하고 hover 기반 하위 메뉴 선택이 가능하도록 개선했습니다.
* 동시에 여러 메뉴가 열리는 현상을 수정하고 현재 메뉴 기준으로 상단 메뉴 강조 상태가 유지되도록 정리했습니다.
* 컬럼명과 설명 수정 기능을 추가하고, 수정 이력을 조회할 수 있는 화면을 구성했습니다.
* 컬럼 보정 내용을 원본 DB에 적용할 수 있도록 이관 메뉴와 실행 이력 화면을 추가했습니다.
* 컬럼명 표준화 점검 기능을 추가하고 표준 용어/약어 사전과 연계했습니다.
* 약어 관리 메뉴를 추가해 약어 데이터의 등록, 수정, 삭제가 가능하도록 했습니다.
* 약어 Excel 다운로드, 업로드 양식 다운로드, Excel 업로드 기능을 추가했습니다.
* 작업 로그는 한글 기준으로 관리하도록 정리했습니다.

## 실행 방법

로컬 개발 실행:

```bash
mvn spring-boot:run
```

브라우저에서 다음 주소로 접속합니다.

```text
http://localhost:8080
```

빌드된 JAR 실행:

```bash
java -jar target/metadata-dictionary.jar
```

## 기본 계정

로컬 샘플 실행 시 기본 계정은 다음과 같습니다.

* 관리자: `admin` / `admin123`
* 일반 사용자: `user` / `user123`

운영 환경에서는 다음 환경 변수로 초기 비밀번호를 반드시 변경합니다.

* `METADATA_DEFAULT_ADMIN_PASSWORD`
* `METADATA_DEFAULT_USER_PASSWORD`

## Oracle 프로파일

Oracle 원본 DB와 연결할 때는 `oracle` 프로파일을 사용합니다.

로컬 Oracle 12c 컨테이너는 호스트 포트 `1521`이 공개되어 있어야 합니다.

```text
0.0.0.0:1521->1521/tcp
```

최초 한 번 테스트 계정과 `SOURCE_APP` 샘플 스키마를 생성합니다. SQL*Plus 실행 시
한글 코멘트가 깨지지 않도록 `NLS_LANG=AMERICAN_AMERICA.AL32UTF8`을 지정합니다.

```powershell
docker cp docker/oracle/bootstrap.sql oracle12c:/tmp/metadata-bootstrap.sql
docker exec -u oracle `
  -e ORACLE_SID=ORCLCDB `
  -e ORACLE_HOME=/u01/app/oracle/product/12.2.0/dbhome_1 `
  -e NLS_LANG=AMERICAN_AMERICA.AL32UTF8 `
  oracle12c `
  /u01/app/oracle/product/12.2.0/dbhome_1/bin/sqlplus `
  -s /nolog '@/tmp/metadata-bootstrap.sql'
```

로컬 테스트용 접속 정보:

* 서비스명: `ORCLPDB1.localdomain`
* 메타데이터 계정: `METADATA_APP` / `Metadata123!`
* 수집 대상 스키마: `SOURCE_APP`

PowerShell에서 Oracle 프로파일로 실행:

```powershell
$env:SPRING_PROFILES_ACTIVE = "oracle"
$env:METADATA_DB_URL = "jdbc:oracle:thin:@//localhost:1521/ORCLPDB1.localdomain"
$env:METADATA_DB_USERNAME = "METADATA_APP"
$env:METADATA_DB_PASSWORD = "Metadata123!"
$env:METADATA_TARGET_OWNERS = "SOURCE_APP"
.\apache-maven-3.9.10\bin\mvn.cmd spring-boot:run
```

필요한 주요 환경 변수:

* `METADATA_DB_URL`
* `METADATA_DB_USERNAME`
* `METADATA_DB_PASSWORD`
* `METADATA_TARGET_OWNERS`
* `METADATA_DEFAULT_ADMIN_PASSWORD`
* `METADATA_DEFAULT_USER_PASSWORD`

`oracle` 프로파일에서는 `schema-oracle.sql`과 `data-oracle.sql`이 비파괴 방식으로
관리 테이블, 뷰, 기본 역할 및 표준 용어를 초기화합니다.

## 검증

```bash
.\apache-maven-3.9.10\bin\mvn.cmd -q test
.\apache-maven-3.9.10\bin\mvn.cmd -q package
```

최근 검증에서는 테스트와 패키징을 통과했고, Oracle 12c의 `SOURCE_APP`에서
테이블 2개와 컬럼 7개를 반복 수집해 화면 조회 및 변경 이력 생성을 확인했습니다.

[프로젝트 문서 색인](docs/README.md)
