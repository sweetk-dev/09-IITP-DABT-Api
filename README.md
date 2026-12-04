# 09-IITP-DABT-Api

![version](https://img.shields.io/badge/version-v2.0.2-blue)

9.모델 연동 API 모듈

## 프로젝트 개요
IITP API 서비스는 장애인 통계 및 POI 정보를 제공하는 RESTful API 서버입니다.

## 기술 스택 및 주요 플러그인

- Java 21
- Spring Boot 3.2.5
- Spring Security, Spring Data JPA, QueryDSL 5.0.0
- PostgreSQL (PostGIS 확장 지원)
- Bucket4j 8.7.0 (Rate Limiting)
- SpringDoc OpenAPI 2.3.0
- Micrometer (Prometheus)
- Gradle 8+
- Lombok

### 주요 Gradle 플러그인
- org.springframework.boot
- io.spring.dependency-management
- org.springdoc.openapi-gradle-plugin
- com.github.node-gradle.node

### 자주 사용하는 빌드/실행 옵션
- `-Dfile.encoding=UTF-8` (출력 인코딩)
- `--rerun-tasks` (태스크 강제 실행)
- `--stacktrace` (에러 상세 로그)

### 주요 환경 변수
- `SPRING_PROFILES_ACTIVE` (Spring 프로필)
- `JASYPT_ENCRYPTOR_PASSWORD` (암호화 키)

## 주요 기능
- 통계 데이터/POI API, API Key 인증, Rate Limiting, 표준화된 에러/응답, API 버전 관리
- 위치 기반 검색 및 거리 계산 (PostGIS/PostgreSQL 지원)
- 기초(base) 통계 데이터 자동 제한 (Limit) 기능

## 프로젝트 구조
### Java 소스
```
src/main/java/com/sweetk/iitp/api/
├── controller/  # API 컨트롤러
├── service/     # 비즈니스 로직
├── repository/  # 데이터 접근
├── entity/      # JPA 엔티티
├── config/      # 설정
├── annotation/           # 커스텀 어노테이션
├── constant/            # 상수 정의
├── dto/                 # Data Transfer Objects
├── exception/           # 예외 처리
├── interceptor/         # 인터셉터
├── security/            # 보안 관련 클래스
├── util/                # 유틸리티 클래스
└── validation/          # 검증 관련 클래스
```
### 리소스
```
src/main/resources/
├── application.yml, application-{env}.yml
├── log4j2-common.xml, log4j2-{env}.xml
```

---

## 개발 환경 준비
1. **필수 요구사항**: Java 21, Gradle 8+, PostgreSQL
2. **프로젝트 클론**
   ```bash
   git clone [repository-url]
   cd iitp-api
   ```
3. **DB/환경설정**: PostgreSQL 설치 및 환경별 yml 파일 확인

### 거리 계산 설정
위치 기반 검색(관광지·공중화장실·지하철 엘리베이터·무장애 관광시설)의 거리 계산 방식을 설정으로 고를 수 있습니다. 결과 단위는 미터입니다.

#### 설정 옵션 (application.yml)
```yaml
app:
  distance-calculation:
    method: HAVERSINE  # HAVERSINE(기본), POSTGIS_SPHERE, POSTGIS_PLANAR, POSTGRESQL_EARTH
```

#### 거리 계산 방식 비교

| 방식 | 계산 | 요구사항 | 비고 |
|------|------|----------|------|
| **HAVERSINE** (기본) | 순수 SQL 하버사인 공식 | 없음 | 지구 반지름 6,371,008.8 m — `ST_DistanceSphere` 와 같은 값 |
| **POSTGIS_SPHERE** | `ST_DistanceSphere`, 반경은 geography `ST_DWithin` | PostGIS 확장 | 공간 인덱스 활용 가능 |
| **POSTGIS_PLANAR** | `ST_Distance` | PostGIS 확장 | 결과 단위가 도(degree)라 미터 반경과 맞지 않음 — 호환용 |
| **POSTGRESQL_EARTH** | `earth_distance` | `cube`, `earthdistance` 확장 | |

#### 권장 설정
- 기본값 `HAVERSINE` 은 DB 확장 없이 동작하므로 별도 설정이 필요 없습니다.
- PostGIS 가 설치된 DB 에서 대량 데이터를 반경 검색할 때만 `POSTGIS_SPHERE` 를 고려합니다.

#### 확장 설치 (해당 방식을 쓸 때만)
```sql
-- POSTGIS_SPHERE / POSTGIS_PLANAR
CREATE EXTENSION postgis;
-- POSTGRESQL_EARTH
CREATE EXTENSION cube;
CREATE EXTENSION earthdistance;
```

---

## 빌드 및 실행

### 1. 환경별 빌드

#### (1) Gradle 태스크 직접 사용
```bash
./gradlew buildLocal   # 로컬
./gradlew buildDev     # 개발
./gradlew buildStage   # 스테이지
./gradlew buildProd    # 운영
```
- 각 환경의 설정 파일(`application-{env}.yml`, `log4j2-{env}.xml`)만 JAR에 포함

#### (2) 빌드 자동화 스크립트
```bash
# Mac/Linux
./build.sh [local|dev|stage|prod]
# Windows
build.bat [local|dev|stage|prod]
```
- 옵션 생략 시 local
- OpenAPI 문서 생성/복사 + JAR 빌드 자동화

### 2. ## OpenAPI 문서 자동화 및 Stoplight Elements 그룹핑 안내

### 2.1. OpenAPI 문서 자동화
- 문서만 생성: `./gradlew generateOpenApiDocs`
- 문서 생성+복사: `./gradlew copyDocsToResources`
- build.sh/build.bat 사용 시 자동 포함
- 문서 위치: `docs-dist/`, `src/main/resources/static/docs/`

### 2.2. Stoplight Elements 그룹핑(x-tagGroups) 자동 추가
- Stoplight Elements에서 API 그룹핑을 위해 OpenAPI 문서의 root에 `x-tagGroups`가 필요합니다.
- 본 프로젝트는 빌드 후 파이썬 스크립트(`scripts/add-x-tagGroups.py`)로 자동 추가합니다.

#### 필수 사전 설치
**최초 1회만 아래 명령어로 PyYAML 패키지를 설치하세요:**
```sh
pip install pyyaml
```

#### 자동 실행 (권장)
- `./gradlew copyDocsToResources` 또는 빌드 스크립트 실행 시 자동으로 그룹핑 정보가 추가됩니다.
- build.sh/build.bat 사용 시 자동 포함됩니다.

#### 수동 실행
빌드 후 수동으로 그룹핑을 추가하려면:
```sh
# OpenAPI 문서 생성 후
./gradlew copyDocsToResources

# 그룹핑 정보 추가
python scripts/add-x-tagGroups.py
```

#### 그룹핑 확인
- `src/main/resources/static/docs/latest.yaml` 파일에 `x-tagGroups` 섹션이 추가되었는지 확인
- Stoplight Elements에서 `el.grouping = true` 속성 설정 필요

### 3. 서버 실행

서버 실행 시 SPRING_PROFILES_ACTIVE 환경변수는 스크립트 내에서 고정되어 export됩니다.
- 실행 환경에 따라서 환경변수를 설정하세요. : 
  ```bash
  ./api_run.sh
  ```
- 필요시 실행 권한: `chmod +x api_run.sh`
- 또는 직접 실행:
  ```bash
  java -jar iitp-api.jar --spring.profiles.active=dev
  ```
- 다른 profile로 실행하려면 스크립트 내의 `export SPRING_PROFILES_ACTIVE=dev` 부분을 수정하세요.

### 4. 서버 자동 시작 설정 (systemd)

서버 리부팅 후 API가 자동으로 시작되도록 systemd 서비스를 설정할 수 있습니다.

#### 4.1. 서비스 파일 설정
```bash
# 1. 서비스 파일을 systemd 디렉토리에 복사
sudo cp iitp-api.service /etc/systemd/system/

# 2. 서비스 파일 수정 (실제 API 디렉토리 경로로 변경)
sudo nano /etc/systemd/system/iitp-api.service
```

#### 4.2. 서비스 파일 내용 수정
`WorkingDirectory`와 `ExecStart` 부분을 실제 API 디렉토리 경로로 변경:
```ini
WorkingDirectory=/path/to/your/api/directory  # 실제 경로로 수정
ExecStart=/path/to/your/api/directory/api_run.sh  # 실제 경로로 수정
```

#### 4.3. 서비스 활성화 및 시작
```bash
# systemd 데몬 리로드
sudo systemctl daemon-reload

# 서비스 활성화 (부팅시 자동 시작)
sudo systemctl enable iitp-api

# 서비스 시작
sudo systemctl start iitp-api
```

#### 4.4. 서비스 관리 명령어
```bash
sudo systemctl start iitp-api     # 시작
sudo systemctl stop iitp-api      # 중지
sudo systemctl restart iitp-api   # 재시작
sudo systemctl status iitp-api    # 상태 확인
sudo journalctl -u iitp-api -f    # 실시간 로그 보기
```

#### 4.5. 기존 api_run.sh와의 관계
- **systemd 서비스는 `api_run.sh` 스크립트를 호출합니다**
- `api_run.sh`에서 환경변수와 JAR 실행 로직을 중앙 관리합니다
- 장점:
  - 환경변수나 JAR 옵션 변경 시 `api_run.sh`만 수정하면 됨
  - systemd와 수동 실행이 동일한 로직을 사용하여 일관성 보장
  - 유지보수성 향상
- 주의사항:
  - systemd와 수동 실행은 동시에 실행할 수 없습니다 (포트 충돌)
  - systemd는 리부팅 후 자동으로 시작되며, `api_run.sh`는 수동 실행용입니다

---

## API 문서
- OpenAPI: `/v3/api-docs`, `/docs/latest.yaml`
- Stoplight Studio 등에서 yaml 파일 활용 가능

### 장애인 고용 API (`/api/v1/emp/...`) — 원천 판(edition) 선택
고용 데이터는 원천 파일의 과거 판을 지우지 않고 함께 보관하며, 각 행에 원천 판 기준일(`srcBaseDt`, YYYY-MM-DD)을 기록한다.
- **연도 컬럼이 없는 9종** (구직자 집계 `/job/seeker/stats/*`, 구인 `/job/posting`, 훈련센터 이용 `/center/usage`, 고용의무 현황 `/obligation/status`, 고용컨설팅 `/emp/consul-his`, 신규고용장려금 `/emp/incentive`, 표준사업장 `/workplace/standard`, 전문인력 교육과정 `/edu/training/staff`, 발달장애인 지원기관 `/dev/support-org`): 기본은 **가장 최근 판**만 돌려준다. `baseDt=YYYY-MM-DD` 를 주면 그 기준일 판만 조회한다(형식 오류 400, 없는 판은 빈 결과). 페이징 API 의 총 건수도 같은 판 기준이다.
- **연도 컬럼이 있는 5종** (지역별 고용 현황 `/emp/region`, 산업별 의무고용 `/obligation/industry`, 의무고용 사업체 현황 `/obligation/fulfillment`, 부담금감면 연계고용사업장 `/workplace/burden-redct`, 창업넷 강좌 `/edu/lecture/startup`): 연도마다 한 판이라 판 선택 없이 **최신 연도부터** 돌려주며, 응답에 `year` 와 `srcBaseDt` 를 함께 준다.
- 장애유형별 고용현황 `/obligation/dis-type` 은 판 기준일이 없다.

### 장애인 구직자 현황 집계 (`/api/v1/emp/job/seeker/stats/...`)
원천(한국장애인고용공단 장애인 구직자 현황)은 구직자 한 사람이 한 행인 자료다. 개별 행은 제공하지 않고, 소수 칸을 가린 집계표 2종만 제공한다(v2.0.0 에서 레코드 조회 `/job/seeker` 를 없앴다).
- **표 A** `/job/seeker/stats/age` — 시도 × 장애유형 × 중증여부 × 연령대(10세 단위)
- **표 B** `/job/seeker/stats/sigungu` — 시도 × 시군구 × 장애유형 × 중증여부. 시군구는 희망지역의 두 번째 낱말이며 구는 시로 합친다(예: 안양시 = 만안구 + 동안구)
- 시도는 17개 시도 약칭으로 정규화하고, 시도를 특정하지 않은 희망지역(전체·전국·기타)은 `전국·기타` 로 묶는다
- 선택 인자: `baseDt`(원천 판, 생략 시 최신 판), `sido`(약칭·정식 이름 모두 가능), `disabilityType`, `severity` — 필터는 가리기를 마친 표에서 행만 고른다
- 칸마다 `count` 와 `countText` 를 준다. 1~4명 칸은 `countText="5 미만"`, `count=null`
- 두 표는 (시도·장애유형·중증여부) 묶음의 인원 합이 같아서, 가린 칸이 다른 표의 합에서 역산될 수 있다. 이런 칸이 생기는 묶음에서만 보이는 칸 중 가장 작은 칸을 추가로 가린다(`countText="비공개"`). 가린 칸의 값 범위(1~4, 5 이상)까지 써서 값이 하나로 정해지는 칸이 없어질 때까지 반복하고, 더 가릴 칸이 없는 묶음은 표 B 의 시군구 칸을 `기타(통합)` 한 칸으로 합친다
- 0명 칸과 표 밖의 합계(전체 인원, 시도별 총계 등)는 제공하지 않는다. 원천 판마다 같은 기준으로 다시 계산한다
- 공개 전에 값이 확정되는 칸 수를 다시 센다(0 이 아니면 응답하지 않음). 시도 목록에 없는 희망지역 표기가 원천에 나타나면 `전국·기타`로 넣고 서버 로그에 경고를 남긴다
- 검증: 계산기의 판정과 별도로 만든 판정기(합 집합 계산)를 실제 규모 묶음에서 대조하고, 원천에 나온 희망지역 표기 전체를 시험 자료로 둔다(`src/test/resources/jobseeker/region_samples.txt`)

### 지역(시군·구·읍면동) 단위 등록장애인 (`/api/v1/basic/housing/reg/...`)
- **시군구별**: `/reg/sggSevGen/info`·`/latest`·`/{statYear}` — KOSIS 「장애인현황」 시군구별,장애정도별,성별 등록장애인수(DT_11761_N009). 구가 있는 시는 구 단위만 있고 시 합계 행이 없다(예: 안양시 = 만안구 + 동안구)
- **경기 읍면동별**: `/reg/ggEmd/latest` (페이징) — 경기데이터드림 「경기도 내 등록장애인 집계현황」 읍면동·장애유형·장애정도·성별. 시군마다 원천 기준일(`base_dt`)이 달라 판을 쌓아 두며, 기본은 시군마다 최신 판이다. `baseDt` 로 지난 판, `/reg/ggEmd/editions` 로 판 목록을 본다. 합계 행은 들어 있지 않다
- **시군 요약**: `/reg/local/summary?sigunName=안양시` — 위 두 원천을 원천명·기준 시점(경기 집계 기준일, KOSIS 연도)과 함께 나란히 주고, 구별 값·장애유형별 값(경기 집계)을 함께 준다. 경기도 시군 대상

### 정서 자립 현황 (`/api/v1/basic/emotion/{statKey}/...`)
- `/{statKey}/info`·`/latest`·`/{statYear}` — 다른 기초 통계와 같은 응답 형식·기간 규칙(기본 최종 3개년, 최대 10년)
- 통계키 24종 — KOSIS 장애인삶패널조사(한국장애인개발원) 14종: `depression` 우울수준, `selfEsteem` 자아존중감, `suicideIdeation` 자살 생각·이유·충동 행동 시도 경험, `stress` 스트레스 인지 정도, `resilience` 회복탄력성, `happiness` 주관적 행복감, `lifeSatisfaction` 현재 삶의 만족도, `disabilityAcceptance` 장애수용, `disabilityExperience` 장애와 관련한 경험, `decisionMaker` 의사결정 주체, `emotionalSupport` 정서적 도움 및 지지, `socialSupport` 사회적 지지, `counselPartner` 어려움 상담 상대, `discrimination` 차별 경험 및 대처방법 / 장애인고용패널조사·발달장애인 일과 삶 실태조사(한국장애인고용공단) 6종: `empSelfEsteem`, `empDiscrimination`, `empDiscrimRespect`, `empSocialSupport`, `empLifeSatisfaction`, `devDiscrimination`
- 2023년 장애인실태조사 보고서 장애유형별 표 4종(KOSIS 미제공, 보고서 표를 옮겨 넣은 통계, 2023년 한 시점): `rptMentalHealth` 정신건강 지표(스트레스·우울감·자살 생각·자살 시도·전문가 상담), `rptLifeSatisfaction` 생활 영역별 만족도·행복감, `rptSupport` 장애로 인한 어려움·도움받을 사람, `rptDiscrimination` 차별 인식·장애인차별금지법 인지
- 없는 통계키는 400

### 위치 기반 검색 API
프로젝트는 다음과 같은 위치 기반 검색 API를 제공합니다:

#### POI 검색 API
- **일반 검색**: `/api/v1/poi/search` - 카테고리, 키워드 기반 검색
- **위치 검색**: `/api/v1/poi/search/location` - 위도/경도 기반 반경 검색 (거리 정보 포함)
- **상세 조회**: `/api/v1/poi/{poiId}` - 개별 POI 상세 정보

#### 특화 POI API
- **지하철 엘리베이터**: `/api/v1/poi/elevator/subway/search`
- **무장애 관광지**: `/api/v1/poi/barrier-free/tour/search`
- **공중화장실**: `/api/v1/poi/public-toilet/search`
- **장애인 문화·체육 시설**: `/api/v1/poi/culture-sports/search` — 점자도서관·책나래서비스 제공도서관·장애인체육시설·장애인체육회 (`facilityType` 로 구분, 현재 경기도 자료, 원천: 경기데이터드림)
- **건물 장애인편의시설**: `/api/v1/poi/building-accessibility/search/paging` — 승강기·장애인 화장실·전용 주차구역·주출입구 경사로 설치 여부 (현재 안양시, 원천: 한국사회보장정보원)
- **긴급대응 지원 거점**: `/api/v1/poi/emergency-support/search/paging` — 전동보장구 급속충전기(전국)·보조기기 수리·지원 센터(경기)·교통약자 이동지원센터 (`supportType` 으로 구분)
- **장애인복지시설**: `/api/v1/poi/welfare-facility/search/paging`, `/search/location/paging`, `/{facilityId}` — 장애유형별 거주시설·단기거주시설·보호작업장(정원·현원·종사자)·중증장애인자립생활지원센터·장애인 관련 시설 (`facilityType` 으로 구분, 현재 경기도 자료, 원천: 경기데이터드림, 응답의 `checked_dt` 는 원천과 대조한 날)

#### 교통 API
- **경기 버스**: `/api/v1/transit/bus/routes/search/paging`, `/routes/{routeId}/stations`, `/stations/search/location/paging`, `/stations/{stationId}/routes` — 노선·정류소·경유 순서·저상버스 운행 여부 (현재 안양시를 지나는 노선, 원천: 경기도 버스노선·정류소 조회)
- **철도 역사 편의설비**: `/api/v1/transit/rail/stations/search/paging`, `/elevators`·`/platforms`·`/toilets`·`/wheelchair-lifts` `/search/paging` — 역별 교통약자 편의 현황과 설비별 상세 (원천: 한국철도공사·국가철도공단)

신규 목록 조회는 페이징만 제공하며 `size` 는 1000 이하다.

위치 검색(`.../search/location`)의 `radius` 는 **미터** 단위다(예: `radius=1000` → 1km, 최대 100000). 결과는 가까운 순이며 `distance`(미터)를 함께 준다.

#### 거리 계산 방식
위치 검색 API는 설정에 따라 다음 방식으로 거리를 계산합니다:
- **PostGIS Sphere**: 지구 곡률을 고려한 정확한 구면 거리 (미터 단위)
- **PostGIS Planar**: 단순 유클리드 거리 (빠른 계산)
- **PostgreSQL Earth**: PostgreSQL 기본 함수 (확장 불필요)

---

## 기초(base) 통계 데이터 제한 (Limit) 기능

통계 API는 대량의 데이터 조회로 인한 성능 문제를 방지하기 위해 응답 데이터 건수 제한 기능을 제공합니다.

### 설정 방법 (application.yml)
```yaml
app:
  stats-data:
    limit-count: 10000  # 통계 데이터 최대 건수 (0 또는 미설정 시 제한 없음)
```

### 동작 방식

#### 1. 데이터 제한 적용
- 조회된 데이터 리스트의 크기가 설정된 `limit-count`를 초과하면 자동으로 제한됩니다
- limit 크기만큼만 잘라서 클라이언트에 반환합니다
- **API 실패(에러)를 반환하지 않고**, 정상 응답으로 제한된 데이터를 전달합니다

#### 2. 구현 위치
- **공통 함수**: `BasicService.limitStatsDataList()`
  - 모든 Basic 통계 서비스(`BasicAidReadService`, `BasicEduReadService`, `BasicEmpReadService`, `BasicFacilityReadService`, `BasicHealthReadService`, `BasicHousingReadService`, `BasicSocialReadService`)에서 공통으로 사용
  - 데이터 변환(`makeStatDataItemList()`) 이후, 응답 생성 전에 자동 적용

#### 3. 적용 예시
```java
// 데이터 변환
List<StatDataItem> items = makeStatDataItemList(dataList, cMetaCodes, iMetaCodes);

// limit 적용: limit이 설정되어 있고 크기가 limit보다 크면 limit 만큼만 반환
items = limitStatsDataList(items);

// 응답 반환
return StatsDataConverter.toResponseFromItems(srcDataInfo, items);
```

#### 4. 참고 함수
- `checkStatsDataLimitOrThrow()`: 데이터 건수 제한 체크 함수 (현재 사용 안 함)
  - 과거에는 limit을 초과하면 에러를 던졌으나, 현재는 사용하지 않음
  - 함수는 유지되어 있지만 호출되지 않음
- `limitStatsDataList()`: 데이터 리스트를 limit 크기로 제한하여 반환

---

## 모니터링
- Actuator: `/actuator`
- Prometheus: `/actuator/prometheus`
- 주요 메트릭: 요청 수, 응답 시간, 에러율, Rate Limiting

---

## 배포
- 빌드 후 deploy/ 디렉토리 구성 예시 및 환경별 설정 파일 위치 안내

---

## 라이선스

이 프로젝트는 MIT 라이선스로 배포됩니다. 전문은 [LICENSE](LICENSE) 파일을 참고하십시오.

본 연구는 정부(과학기술정보통신부)의 재원으로 정보통신기획평가원의 지원을 받아 수행된 연구입니다.
(연구개발과제번호 RS-2024-003976, 데이터 기반 장애인 데이터 탐색·활용 해결기술 개발)

---

## 보안: Jasypt를 이용한 민감정보 암호화

운영 등 민감정보 보호가 필요한 환경에서는 Jasypt를 이용해 application.yml에 암호화된 값을 사용할 수 있습니다.

### 1. 암호화 방법 (Gradle 태스크)
```bash
./gradlew encrypt --plain-text 내비밀번호 --password 암호화키 -Dfile.encoding=UTF-8
```
- 한글 등 다국어 암호화 시 반드시 `-Dfile.encoding=UTF-8` 옵션을 추가하세요.
- 출력된 암호문을 `ENC(암호문)` 형태로 yml에 사용

### 2. application.yml 예시
```yml
spring:
  datasource:
    password: ENC(암호화된패스워드)
```

### 3. 복호화 환경변수
- 서버 실행 시 반드시 암호화키를 환경변수로 지정해야 합니다.
  - 환경변수: `JASYPT_ENCRYPTOR_PASSWORD=암호화키`
  - 또는 실행 옵션: `-Djasypt.encryptor.password=암호화키`

### 4. 참고
- Jasypt는 ENC()로 감싼 값만 복호화합니다. 평문은 그대로 사용됩니다.
- 암호화 알고리즘은 기본적으로 `PBEWITHHMACSHA512ANDAES_256`를 사용합니다.
- 암호화키는 외부에 노출되지 않도록 주의하세요.

### 4-1. 암호화 스크립트 사용법
- Mac/Linux: `./encrypt.sh 평문 암호화키`
- Windows: `encrypt.bat 평문 암호화키`
- 인코딩 옵션이 자동 적용되어 한글/다국어도 안전하게 암호화됩니다.

---

## 기타
- 문의/이슈는 [이슈 트래커/연락처]로

---