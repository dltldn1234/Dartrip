# Dartrip

**찍히는 곳이 오늘의 여행지.**

대한민국 지도 위에 다트를 던지는 애니메이션으로 랜덤 여행지를 선정하고,
해당 지역의 관광지·맛집·카페·놀거리를 추천하는 JavaFX 데스크톱 프로젝트입니다.
Java의 캡슐화·상속·다형성을 실제 도메인에 적용하며 개발합니다.

현재 **Phase 1: 초기 개발 환경 구성** 단계입니다. 기본 타이틀 화면만 제공하며
지도, 다트 애니메이션, 지역 선정, 추천 데이터·알고리즘, 외부 API, DB는 아직 없습니다.

## 기술 스택

| 항목 | 버전 / 구성 |
| --- | --- |
| Java | 21 toolchain, `--release 21`, UTF-8 |
| GUI | JavaFX 21.0.13 (`javafx.controls`) |
| 빌드 | Gradle 9.7.1 Wrapper, Groovy DSL |
| JavaFX Gradle 플러그인 | 0.1.0 |
| 테스트 | JUnit Jupiter 5.14.4 |
| 개발 | macOS, IntelliJ IDEA, Git / GitHub |

JavaFX 21은 [공식 JDK 호환 안내](https://docs.oracle.com/en/java/java-components/javafx/21/javafx-users-guide/supported-jdk-versions.html)에 따라 Java 21과 함께 사용합니다.
[JavaFX 플러그인](https://plugins.gradle.org/plugin/org.openjfx.javafxplugin)은 플랫폼별
JavaFX 의존성과 실행 module path를 구성합니다. Gradle 배포본은 SHA-256으로 검증합니다.

## 시작하기

JDK **21**을 설치하세요. JavaFX SDK나 전역 Gradle 설치는 필요하지 않습니다.
첫 실행에는 Gradle 배포본과 Maven 의존성을 받기 위한 네트워크 연결이 필요합니다.

```bash
cd ~/Desktop/Dartrip
# macOS: 셸에서 사용할 JDK를 21로 선택
export JAVA_HOME=$(/usr/libexec/java_home -v 21)
export PATH="$JAVA_HOME/bin:$PATH"
java -version
./gradlew --version
./gradlew clean build
./gradlew run
```

Windows에서는 `gradlew.bat`를 사용합니다. `run`은 데스크톱 GUI 세션이 필요하며
창을 닫으면 종료됩니다. 창의 기본 Scene 크기는 1200 × 800이고 타이틀 바를
포함한 OS 외곽 크기는 조금 다를 수 있습니다. 최소 창 크기는 600 × 400입니다.
창 크기를 바꾸어도 제목과 부제목은 중앙에 유지됩니다.

### IntelliJ IDEA

1. Java 21과 Gradle 9.7.1을 지원하는 IntelliJ IDEA에서 프로젝트 루트 또는
   `build.gradle`을 열고 Gradle 프로젝트로 가져옵니다.
2. Project SDK와 **Settings → Build, Execution, Deployment → Build Tools →
   Gradle → Gradle JVM**을 JDK 21로 선택합니다.
3. Gradle Distribution은 Wrapper로 선택하고 Gradle 프로젝트를 새로고침합니다.
4. Gradle 도구 창의 `application → run`, `verification → test`를 실행합니다.

기존 `src/Main.java`와 `.idea` 개인 설정은 보존되어 있습니다. `src/Main.java`는
IntelliJ가 만든 이전 예제로 Java 21 Gradle 빌드에서 제외되며 실제 진입점은
`src/main/java/com/dartrip/MainApp.java`입니다. 기존 일반 Java 모듈 설정이
남으면 Gradle 프로젝트로 연결하여 표준 source set을 사용하세요.

## 테스트와 CI

```bash
./gradlew test
```

결과는 `build/reports/tests/test/index.html`에서 확인합니다. 초기 테스트는
CSS가 런타임 classpath에 포함되고 읽을 수 있는지 검사합니다. 실제 GUI 렌더링은
별도로 `run`하여 확인해야 합니다.

`.github/workflows/ci.yml`은 PR과 main push에서 Temurin 21을 설정하고 Wrapper
JAR 검증, Gradle 캐시, `clean build`를 수행합니다. `build`에는 JUnit 테스트가
포함됩니다. CI에서는 GUI를 띄우지 않습니다.

## 프로젝트 구조

```text
Dartrip/
├── .github/
│   ├── ISSUE_TEMPLATE/task.md
│   ├── pull_request_template.md
│   └── workflows/ci.yml
├── AGENTS.md
├── README.md
├── .gitignore
├── build.gradle
├── settings.gradle
├── gradlew / gradlew.bat
├── gradle/wrapper/
├── src/Main.java                      # 보존된 기존 예제, 빌드 제외
└── src/
    ├── main/
    │   ├── java/com/dartrip/
    │   │   ├── MainApp.java
    │   │   ├── controller/
    │   │   ├── model/
    │   │   ├── service/
    │   │   ├── repository/
    │   │   └── util/
    │   └── resources/
    │       ├── images/
    │       ├── styles/application.css
    │       └── data/
    └── test/java/com/dartrip/ApplicationResourceTest.java
```

빈 예정 패키지와 리소스 디렉터리만 `.gitkeep`으로 유지합니다.

## 개발 컨벤션

- Issue에 목적·상세 작업·완료 조건을 작성한 뒤 개발합니다.
- 브랜치: `<이슈번호>-<작업유형>/<작업명>` (예: `1-chore/project-bootstrap`).
- 커밋: `<gitmoji> <작업유형>: <작업 내용>`; feat/fix/refactor/chore/docs/test를 사용합니다.
- PR: `[#이슈번호] 작업 내용`; Summary / Changes / Test Results / Related Issue를 작성합니다.
- main 직접 작업은 금지합니다. CI 통과와 리뷰·승인, 사용자 병합 승인 후
  가능하면 일반 Merge Commit으로 병합합니다.
- 원격이 없으면 Issue/PR은 보류하고 `<작업유형>/<작업명>` 로컬 브랜치를 사용합니다.
  원격 연결 후 Issue를 생성하고 정식 번호가 있는 브랜치로 전환합니다.
- 클래스 PascalCase, 메서드·변수 camelCase, 상수 UPPER_SNAKE_CASE, 패키지 소문자를 사용합니다.
- 상태는 private으로 캡슐화하고 UI·비즈니스·데이터 접근 책임을 분리합니다.
  세부 설계·리뷰·검증 규칙은 [AGENTS.md](AGENTS.md)를 따릅니다.

## Phase 2 구현 예정

- 대한민국 지도 화면 및 여행 지역 모델 `Region`
- 다트 애니메이션과 `DartController`, 랜덤 지역 선정 `DartManager`
- `Place`와 `TouristSpot`, `Restaurant`, `Cafe`, `ActivitySpot`의 객체지향 모델링
- `RegionRepository`의 지역 데이터 관리
- `RecommendationManager`의 추천 흐름과 결과 화면

상세 데이터 계약과 구현 순서는 Phase 2 요구사항에서 확정합니다.
