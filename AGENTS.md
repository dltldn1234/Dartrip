# Dartrip 개발 규칙

## 프로젝트 개요와 범위

Dartrip — **찍히는 곳이 오늘의 여행지.** 대한민국 지도 위 다트 애니메이션으로
여행지를 고르고 관광지·맛집·카페·놀거리를 추천하는 데스크톱 앱이다.
Phase 1은 초기 환경과 기본 실행 화면만 제공한다. 지도, 다트, 추천, API, DB는
다음 단계에서 요구사항을 확인한 뒤 구현한다.

## 기술 스택과 실행

- Java 21 toolchain, Gradle 9.7.1 Wrapper / Groovy DSL
- JavaFX 21.0.13, `org.openjfx.javafxplugin` 0.1.0
- JUnit Jupiter 5.14.4, UTF-8, macOS / IntelliJ IDEA
- JDK 21을 설치하고 `./gradlew clean build`, `./gradlew test`, `./gradlew run`을 사용한다.
- Wrapper를 사용하고 개인 JDK 경로나 IDE 설정을 커밋하지 않는다.

## 디렉터리와 책임

```text
src/main/java/com/dartrip/
  MainApp.java   JavaFX 진입점과 초기 화면 구성
  controller/   화면 입력, 화면 상태와 애니메이션 제어
  model/        도메인 모델
  service/      지역 선정과 추천 등 비즈니스 로직
  repository/   데이터 접근
  util/         실제로 공통 사용되는 작은 도구
src/main/resources/{images,styles,data}/
src/test/java/com/dartrip/
.github/workflows/ci.yml
```

기본 Gradle source set을 유지한다. 기존 `src/Main.java`는 보존된 IntelliJ
예제이며 빌드 대상이 아니다. 실제 앱은 `MainApp`에서 실행한다.
새 클래스를 추가한 패키지의 `.gitkeep`은 제거한다.

## Java 코딩과 객체지향 설계

- 들여쓰기 4칸, UTF-8. 클래스는 PascalCase, 메서드·변수는 camelCase,
  상수는 UPPER_SNAKE_CASE, 패키지는 소문자로 작성한다.
- 클래스는 명사, 메서드는 역할이 드러나는 동사로 명명한다.
- 접근 제어자를 명시하고 내부 상태는 기본적으로 `private`으로 캡슐화한다.
  변경할 필요 없는 값은 `final`로 두고 getter/setter는 필요한 경우에만 제공한다.
- 단일 책임을 지키고 중복 코드와 매직 넘버를 줄인다. 이해하기 쉬운 작은
  메서드와 클래스를 작성한다. 설명 없는 하드코딩을 피한다.
- UI 로직과 비즈니스 로직을 분리하고 모델·서비스가 JavaFX 화면에 의존하지 않게 한다.
- 상속은 실제 is-a 관계에만 적용한다. 객체 조합을 우선 검토하고 다형성이
  필요한 경계에만 인터페이스나 추상 클래스를 도입한다.
- 향후 Region, Place와 하위 장소 타입, DartManager, RecommendationManager,
  DartController, RegionRepository를 고려하되 필요 전 빈 기능 클래스를 만들지 않는다.
- 기존 코드와 문서를 먼저 읽고 확인된 계약만 사용한다. 관련 없는 변경과
  불필요한 추상화를 피하고 기존 사용자 작업을 보존한다.

## Git / GitHub 협업

1. 원격 연결과 권한이 있으면 **Issue를 먼저 생성**한다. 목적, 상세 작업 목록,
   완료 조건을 기록한다. 하나의 Issue에 하나의 Branch를 사용한다.
2. 브랜치는 `<이슈번호>-<작업유형>/<작업명>` 형식이다.
   예: `1-chore/project-bootstrap`. 유형은 feat, fix, refactor, chore, docs, test다.
3. 원격이 없으면 로컬 Git에서만 작업한다. Issue 번호를 지어내지 않고
   `<작업유형>/<작업명>` 브랜치를 임시 사용하며 Issue/PR 보류 사실을 보고한다.
   원격 저장소를 임의 생성하지 않는다. 원격 연결 후 실제 Issue를 만들고 정식
   형식의 브랜치로 전환한다.
4. 커밋은 `<gitmoji> <작업유형>: <작업 내용>` 형식으로 작업 단위를 나눈다.
   예: `🔧 chore: configure Gradle environment`, `✅ test: add resource smoke test`.
5. PR 제목은 `[#이슈번호] 작업 내용`, 본문은 Summary, Changes, Test Results,
   Related Issue를 포함한다. 관련 Issue를 `Closes #번호`로 연결한다.
6. main에 직접 작업하지 않는다. CI 통과, 리뷰·승인, **사용자의 명시적 병합 승인**
   이후 병합한다. 가능하면 일반 Merge Commit을 사용하며 자동 병합을 켜지 않는다.
7. 기존 기록을 보존하고 force push, 무단 삭제, 작업물 되돌리기를 하지 않는다.

## 테스트와 코드 리뷰

- JUnit 5로 동작과 실패 조건을 검증한다. 서비스·도메인 테스트는 GUI와 외부망
  없이 재현 가능하게 작성한다. 구현을 그대로 복제하는 테스트를 피한다.
- 초기 smoke test는 런타임 CSS 리소스 포함 여부를 확인한다. 이를 화면 렌더링
  검증으로 보고하지 않는다. CI에서는 GUI 화면 테스트를 강제 실행하지 않는다.
- 리뷰 시 요구사항, 책임 분리, 캡슐화, 오류 처리, 리소스 경로, Java 21 호환성,
  회귀 위험, 테스트 실효성과 범위 외 기능 추가 여부를 확인한다.

## 완료와 검증 기준

- `./gradlew clean build`, `./gradlew test`, `git diff --check` 결과를 확인한다.
- 화면 변경은 가능하면 `./gradlew run`으로 실제 창, CSS, 창 크기 변경을 확인한다.
- CI는 PR과 main push에서 Java 21, Wrapper 검증, 캐시, 빌드와 JUnit 테스트를 수행한다.
- 변경 파일·커밋·브랜치, 로컬 빌드/테스트, 화면/IDE 확인, 원격 CI, Issue/PR/병합을
  각각 구분해 보고한다. 실행하지 않은 검증을 성공으로 표시하지 않는다.
- 실패는 원인을 확인하여 수정·재검증하고 환경 제한이나 미검증 사항을 명시한다.
