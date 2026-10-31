# Dartrip

**찍히는 곳이 오늘의 여행지.**

대한민국 지도 위에 다트를 던지는 애니메이션으로 랜덤 여행지를 선정하고,
해당 지역의 관광지·맛집·카페·놀거리를 추천하는 JavaFX 데스크톱 프로젝트입니다.
Java의 캡슐화·상속·다형성을 실제 도메인에 적용하며 개발합니다.

현재 Phase 4의 지역 랜덤 선정과 다트 투척 화면까지 구현했습니다. 지도는 외부 이미지 없이
JavaFX 벡터 도형으로 그린 개략도이며, 실제 지리 경계 지도 타일이 아닙니다. 지역 좌표는
이 화면의 정규화된 벡터 영역에 맞춰 사용합니다. 지역별 추천 데이터와 알고리즘은 아직 없습니다.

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
지도 벡터와 지역 마커는 창 크기에 맞춰 비율을 유지하며 다시 배치됩니다.

## 추천 및 코스 생성 (Phase 5–6)

`RecommendationManager`는 `List<Place>` 다형성을 사용해 유형별 필터와 결정적인 스타일 점수를 적용합니다. 먹방은 음식점, 힐링은 카페·관광지, 관광은 관광지, 액티비티는 체험 장소를 우선하며 동점은 장소명순입니다. 실제 장소 데이터는 아직 검증된 출처를 확보하지 못해 비워 두었으며 UI도 이를 명확히 안내합니다. 임의의 명소·주소·가격은 넣지 않습니다.

`TravelCourseManager`는 기간별 보수적 개수(반나절 2, 당일 4, 1박2일 6)를 정하고 가능한 장소 유형을 교차 선정하며 이름 중복을 방지합니다. 광범위한 시간대만 보여주며 이동시간·정확한 체류시간·가격·인원 수용 여부를 추정하지 않습니다. 예산과 인원은 입력 모델의 참고 선호값입니다.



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

결과는 `build/reports/tests/test/index.html`에서 확인합니다. 도메인 테스트는
GUI나 외부망 없이 입력 검증, 목록 보호, 상속 및 다형성 동작을 검사합니다.
기존 리소스 테스트는 CSS가 런타임 classpath에 포함되고 읽을 수 있는지 검사합니다.
실제 GUI 렌더링은 별도로 `run`하여 확인해야 합니다.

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
    │   │   ├── model/                 # Region, Place와 네 장소 유형, 내부 검증 도구
    │   │   ├── service/
    │   │   ├── repository/
    │   │   └── util/
    │   └── resources/
    │       ├── images/
    │       ├── styles/application.css
    │       └── data/
    └── test/java/com/dartrip/
        ├── ApplicationResourceTest.java
        └── model/
            ├── RegionTest.java
            ├── PlaceTest.java
            └── PlacePolymorphismTest.java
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

## Phase 2 도메인 모델

모든 모델은 `com.dartrip.model`에 있으며 JavaFX에 의존하지 않는 순수 Java 코드입니다.

| 클래스 | 책임 / 고유 정보 |
| --- | --- |
| `Region` | 지역명, 정규화 지도 좌표 `mapX`, `mapY`, `List<Place>` 관리 |
| `Place` (추상) | 장소명·주소·설명과 `getRecommendationInfo()` 계약 |
| `TouristSpot extends Place` | 관광지 유형 `attractionType` |
| `Restaurant extends Place` | 대표 메뉴 `signatureMenu` |
| `Cafe extends Place` | 카페 특징 `specialty` |
| `ActivitySpot extends Place` | 체험 종류 `activityType` |
| `ModelValidation` (패키지 내부) | 중복된 필수 문자열 검증 공유 |

### 캡슐화: 유효한 상태를 객체가 보호

필드는 모두 `private final`이며 필요한 getter만 제공합니다. setter는 없습니다.
문자열은 null·빈 문자열·공백만 있는 값을 `IllegalArgumentException`으로 거부하고,
양끝 공백은 `strip()`으로 제거합니다. 좌표는 양 끝을 포함한 `[0.0, 1.0]`의
유한한 값만 허용하며 NaN·무한대도 거부합니다.

`Region(String name, double mapX, double mapY)`는 빈 장소 목록으로 시작합니다.
`addPlace(Place)`로만 장소를 추가하며 null은 거부합니다. 목록 참조가 final이어도
내용은 추가할 수 있으므로 Region 자체는 불변 객체가 아닙니다. `getPlaces()`는
`List.copyOf()`로 읽기 전용 스냅샷을 반환합니다. 외부에서 추가·삭제·교체할 수 없고,
이후 지역에 장소를 추가해도 이전 스냅샷은 바뀌지 않습니다.

### 상속: 장소의 공통점과 차이 분리

네 장소 유형은 모두 Place의 일종이므로 `extends Place`를 사용합니다.
각 생성자는 `super(name, address, description)`로 공통 정보를 초기화하고,
자기 유형의 고유 정보만 추가로 관리합니다. Place는 추상 클래스이므로 직접
생성할 수 없습니다. 각 하위 클래스는 `@Override`로 추천 정보 메서드를 구현하며,
관광지 유형·대표 메뉴·카페 특징·체험 종류를 각각 반환합니다.

### 다형성: 같은 호출, 실제 객체에 맞는 결과

Region은 Place를 **포함**하는 관계이고, 네 장소 유형은 Place를 **상속**하는 관계입니다.
`List<Place>`는 다양한 하위 객체를 함께 저장합니다. 호출하는 쪽이 구체적인 유형을
분기하지 않아도 Java가 실제 객체의 `getRecommendationInfo()`를 호출합니다.

```java
// 가상의 테스트 데이터와 임시 좌표이며 실제 지도 매핑이 아닙니다.
Region region = new Region("서울", 0.5, 0.5);
region.addPlace(new TouristSpot("테스트 공원", "테스트 주소", "산책 공간", "공원"));
region.addPlace(new Restaurant("테스트 식당", "테스트 주소", "식사 공간", "비빔밥"));
region.addPlace(new Cafe("테스트 카페", "테스트 주소", "휴식 공간", "직접 볶은 커피"));
region.addPlace(new ActivitySpot("테스트 체험장", "테스트 주소", "체험 공간", "도자기"));

for (Place place : region.getPlaces()) {
    System.out.println(place.getRecommendationInfo());
}
```

위 예시에는 `com.dartrip.model`의 각 클래스 import가 필요합니다.
`PlacePolymorphismTest`는 부모 타입으로 네 객체를 호출하고, Region에 함께 저장한
뒤에도 각 유형의 고유한 추천 문자열이 반환되는지 검증합니다. `RegionTest`는
좌표 경계·잘못된 좌표·목록 추가와 보호를, `PlaceTest`는 모든 장소 유형의 모든
문자열 필드 검증·getter·추상 계약·필드 접근 제한을 검사합니다.

```bash
./gradlew clean build
./gradlew test
# 도메인 테스트만 실행
./gradlew test --tests 'com.dartrip.model.*'
```

## Phase 4 지도·다트 구현 범위

`RegionRepository`는 현재 서울·부산·광주·여수·제주를 제공하며, `DartManager`는
주입 가능한 `RandomGenerator`로 지역 객체를 선택하고 직전 지역을 제외합니다.
`MapCoordinateConverter`는 normalized 좌표를 비율 보존 bounds로 옮깁니다.
`MapView`는 JavaFX 벡터 개략도와 지역 마커를 렌더링하고 `DartController`가
비행·충돌·당첨 공개 상태를 관리합니다. 다트는 바늘 끝을 원점으로 둔 Shape 그룹이며,
비행 경로의 순수 계산은 `DartFlightPath`에서 테스트합니다.

지도 경계와 정규화 좌표는 상호작용 시연을 위한 개략 배치입니다. 실제 지리 경계의
정확한 좌표나 실측 위치를 보증하지 않으며, Phase 5 이전에 라이선스가 확인된 지도
자료와 공식 좌표를 적용해야 합니다. 외부 관광지 데이터·추천 알고리즘·API·DB는
아직 구현하지 않았습니다.
