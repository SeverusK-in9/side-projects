# 나의 여행 플래너 — 프로젝트 안내 (Claude Code용)

트리플(Triple) 앱이 사라진 뒤 직접 쓰려고 만든 여행 플래너. claude.ai에서 프로토타입(`prototype/planner.html`)을 만들었고, 이 저장소에서 그 화면을 그대로 살려 독립 웹앱(PWA)으로 확장한다.

## 결정 사항 (2026-12-09)

- 프론트: **Vue 3 + Vite + Vue Router + Pinia** (JavaScript) — 이 폴더 `projects/trip`
- 백엔드: **Spring Boot + JPA + PostgreSQL** — `projects/trip-api` (예정). 로그인·권한도 Spring에서 처리.
- 배포: 프론트 GitHub Pages, 서버 Render, DB Neon (예정)
- 저장 위치: `.env.local`에 `VITE_API_URL`(예: `http://localhost:8081`)이 있으면 trip-api(DB), 없으면 localStorage(`planner.v1`, GitHub Pages 데모). 화면은 `stores/planner.js` 함수만 쓰고, 서버 호출은 `api/planner.js`에 모은다.
- 로그인(2026-12-11): 구글 로그인 버튼(GIS) → trip-api가 ID 토큰 검증 → 자체 JWT(30일)를 `Authorization: Bearer`로 보냄. 세션 쿠키는 화면(Pages)과 서버(Render) 주소가 달라 사파리에서 막혀서 쓰지 않음. 권한은 `trip_access`(OWNER/EDITOR/VIEWER), 남의 여행은 404, 보기 전용 수정은 403.
- 탭 5개: **한눈에(보기 전용, 기본 탭)** | 일정(입력·수정) | 항공·숙소 | 정산 | 준비물. 화면 최대 폭은 프로토타입의 760px 대신 **1080px**(사용자 요청).
- 사용자는 SI 6년 차 Java 개발자. Vue는 처음이라 JSP/jQuery/Spring과 비교하며 단계별로 설명.

## 가장 중요한 원칙

- **화면 디자인은 프로토타입을 그대로 유지한다.** 색, 글꼴, 레이아웃, 보딩패스 헤더, 일정 리스트 모양을 바꾸지 말 것. 새 기능도 같은 스타일로 만든다.
- 프로토타입은 claude.ai 아티팩트 전용 API(`window.claude.use('db' | 'user' | 'mcp')`)에 기대고 있다. 이 부분만 새 백엔드로 바꾸고 나머지 로직은 최대한 옮겨 쓴다.
- 사용자는 한국어로 쓴다. UI 문구는 모두 한국어.

## 디자인 토큰 (prototype `<style>` 기준)

- 콘셉트: 탑승권 + 여행 수첩. 위는 남색 보딩패스(D-day 크게), 아래는 날짜별 일정표.
- 색: 배경 흰색 / 다크 `#0e1322`, 잉크 `#151a2e`, 남색(하카타오리) `#1d2b5a`, 포인트 매화 분홍 `#d6336c`, 분홍 배경 `#fde8ef`(다크 `#3a1424`), 선 `#e6e8ef`, 카드 `#f5f6fa`.
- 글꼴: IBM Plex Sans KR (400/500/700).
- 라이트/다크 모두 `light-dark()`로 지원. 휴대폰 우선, 최대 폭 760px 한 열.
- 분류 태그 색: 관광 초록, 식사 주황, 쇼핑 보라, 이동 파랑, 투어 청록, 숙소·항공 분홍.

## 현재 기능 (프로토타입에 구현됨)

- **여행 목록**: 여러 여행을 저장하고 전환. 마지막으로 본 여행 기억, 없으면 가장 가까운 다가오는 여행.
- **여행 정보**: 이름, 도시, 출발/도착 공항 코드, 날짜, 현지 통화(JPY·USD·EUR 등 12개, 엔·동은 100단위 환율), 환율, 일행 목록, '친구에게 공유' 여부.
- **헤더**: 보딩패스 모양. D-day / 여행 중 n일차 / 완료.
- **일정 탭**: Day 칩으로 날짜 선택, 시간순 리스트(큰 시각 표시).
  - 항공편은 해당 날짜 일정에 자동 표시.
  - **숙소 고정 일정**: 체크인 날 = 도착 항공편 바로 뒤 '체크인' + 맨 끝 '숙소로 복귀', 중간 날 = 맨 위 '숙소에서 출발' + 맨 끝 '복귀', 체크아웃 날 = 맨 위 '체크아웃'만. 숙소를 옮기는 날도 자동 처리. (정렬 키: 시작 `00:00`/`00:01`, 체크인 `도착시각~`, 복귀 `99:99`, 시간 없는 일정 `98:00`)
  - **패키지 투어**: 분류 '투어' → 시작/해산 시각, 집결 장소, 여행사, 예약번호, 코스(→ 구분). 카드 하나로 표시.
  - 일정별 비용(현지 통화) 합계와 원화 환산.
  - **오늘 동선 버튼**: 그날 장소를 순서대로 구글맵 길찾기 URL(`/maps/dir/?api=1&origin&destination&waypoints&travelmode=transit`, 최대 10곳)로 연다.
- **항공·숙소 탭**: 보딩패스 카드 / 숙소 카드, 구글맵 검색 링크.
- **정산 탭**: 일행 관리, 지출(엔/원, 결제자, 나눌 사람), 지출 입력 시점 환율을 지출에 저장, 총액·1인 평균, 사람별 낸 돈/쓴 몫/차액, 최소 송금 목록(그리디), 환율 카드(최신값·등락·스파크라인·기록).
- **준비물 탭**: 체크리스트. 새 여행 만들 때 이전 여행 목록을 체크 해제해서 복사.
- **공유**: 소유자가 아닌 사람은 `shared`가 켜진 여행만, 보기 전용으로 본다.
- **일정 텍스트 복사**: 카톡에 붙여 넣을 요약(정산 포함).

## 데이터 모델 (프로토타입 기준, 문서형)

- `trips/{id}`: `{title, dest, airport, home, cur, start, end, rate, members[], shared, ts}`
- `flights/{id}`: `{trip, dir('가는 편'|'오는 편'|'기타'), air, no, from, to, date, dep, arr, memo, ts}`
- `hotels/{id}`: `{trip, name, addr, in, cinT, out, coutT, conf, memo, ts}`
- `items/{id}`: `{trip, date, time, endT, title, cat, meet, op, conf, course, cost, memo, ts}`
- `expenses/{id}`: `{trip, date, title, amount, cur('₩' 또는 현지 기호), payer, split[], rate, memo, ts}`
- `check/{id}`: `{trip, text, done, ts}`
- `fx/{YYYY-MM-DD}`: `{date, rate(100엔당 원), source}` — 한국수출입은행 매매기준율
- `trip` 필드가 없는 옛 문서는 `'fukuoka'` 여행 소속으로 간주한다.
- 날짜는 `YYYY-MM-DD` 문자열, 시각은 `HH:MM`. 날짜 파싱은 로컬 기준(`new Date(y, m-1, d)`).

## 교체해야 할 플랫폼 의존 부분

| 프로토타입 | 새 앱에서 |
|---|---|
| `claude.use('db')` (onSnapshot, set, delete) | Spring Boot REST API + PostgreSQL (실시간 반영은 나중에 폴링/SSE/WebSocket 중 선택) |
| `claude.use('user')` (isOwner, can) | Spring Security 로그인 + 여행별 멤버·권한 테이블 (보기 전용 / 편집) |
| `claude.use('mcp')` SlickTrip `flight_lookup`, `search_hotels` | 항공 스케줄 API(예: AeroDataBox, Aviationstack), 숙소는 Google Places |
| 예약 작업이 쓰는 `fx` 기록 | 앱이 열릴 때 환율 API 직접 호출 + 날짜별 캐시 |

## 진행 단계

1. 프로토타입을 Vue 컴포넌트로 옮기기 — 일정·항공숙소·준비물 탭, 입력 시트, 텍스트 복사 (진행 중)
2. 정산 탭(일행, 지출, 최소 송금, 환율)
3. Spring API 연결 + 로그인 + 실시간 공동 편집 + 여행 단위 공유(보기 전용 / 편집) — 프로토타입보다 권한을 제대로 잠글 것.
4. **Google Maps JavaScript API**로 앱 안에 지도: 날짜별 핀·동선. **Places API** 장소 자동완성(주소·좌표 저장). **Routes API** 일정 간 이동 시간.
5. 앱을 열 때마다 현재 환율 조회·기록.
6. 항공편 편명 조회로 자동 입력, 숙소 검색으로 자동 입력.
7. PWA(홈 화면 설치, 오프라인 보기).
8. My Maps는 공개 API가 없어 연동 불가 → 필요하면 CSV/KML 내보내기만.

## 주의

- API 키는 저장소에 커밋하지 말 것(.env, 도메인 제한).
- 포트폴리오 겸용 프로젝트라 README, 커밋 이력, 구조를 깔끔하게.
