# Dartrip

**찍히는 곳이 오늘의 여행지.**

대한민국 지도 위에 다트를 던지는 애니메이션으로 랜덤 여행지를 선정하고,
해당 지역의 관광지·맛집·카페·놀거리를 추천하는 JavaFX 데스크톱 프로젝트입니다.
Java의 캡슐화·상속·다형성을 실제 도메인에 적용하며 개발합니다.

현재 Phase 4 전국 지도·다트 인터랙션, Phase 5 지역별 추천, Phase 6 여행 코스 생성을 구현했습니다. 전국 행정동
경계와 실제 장소 데이터가 포함되며, 장소 데이터는 OSM 커뮤니티 정보와 공개 관광·체험
자료를 결합합니다. 출처·라이선스·범위 제한은 [MAP_DATA_LICENSE.md](MAP_DATA_LICENSE.md)를
참조하세요. 장소 정보는 전국에서 완전하지 않으며, 확인되지 않은 가격·평점은 표시하지 않습니다.

## 기술 스택

| 항목 | 버전 / 구성 |
| --- | --- |
| Java | 21 toolchain, `--release 21`, UTF-8 |
| GUI | JavaFX 21.0.13 (`javafx.controls`, `javafx.web`) |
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
지도와 행정구역 오버레이는 창 크기에 맞춰 다시 배치됩니다.

## 추천 (Phase 5)

`PlaceRepository`는 `places.tsv`를 지역 코드에 맞춰 불러오고, `RecommendationManager`는
`List<Place>` 다형성으로 유형을 필터링합니다. 음식·힐링·관광·액티비티 스타일은 해당
유형을 우선하고, 같은 유형 안에서는 장소 상세·이름에 스타일 키워드(힐링: 공원·해변·전망,
관광: 박물관·유적, 액티비티: 체험·스포츠 등)가 있는 곳을 앞세운 뒤 이름순으로 표시합니다. OSM은 커뮤니티 데이터라 누락되거나 최신이
아닐 수 있고, 공식 관광·농어촌 체험 데이터도 전체 영업 장소를 열거하지 않습니다.
따라서 장소가 없는 지역은 빈 상태로 알리고, 임의 장소·주소·가격·평점은 만들지 않습니다.

## 여행 코스 (Phase 6)

결과 화면의 **여행 코스** 탭에서 여행 기간(반나절·당일치기·1박 2일)과 스타일을 고르면
`TravelCourseManager`가 시간대별 일정을 만듭니다. 스타일마다 하루 구성이 다릅니다(먹방: 카페·맛집·
카페·맛집, 관광: 관광지·맛집·관광지·관광지, 액티비티: 놀거리·맛집·놀거리·놀거리, 힐링: 관광지·맛집·
카페·관광지, 랜덤: 관광지·맛집·카페·놀거리). 시간대 유형에 맞는 장소를 먼저 배치하고, 해당 유형이 없으면 남은 후보로 채우며
같은 장소는 한 코스에 한 번만 넣습니다. **다른 코스 보기**는 이전 코스와 겹치지 않는 장소로
다시 구성하고, 후보가 부족하면 그 사실을 안내합니다. 이동 시간·비용·인원 적합성은 확인된
데이터가 없으므로 계산하거나 표시하지 않으며, 코스 화면에 그 한계를 함께 적습니다.

## IntelliJ IDEA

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

결과는 `build/reports/tests/test/index.html`에서 확인합니다. 도메인·리포지토리 테스트는
GUI나 외부망 없이 모델 검증, 다형성, 전국 지역 데이터, 장소 카탈로그 로딩을 검사합니다.
`tools/test_import_place_data.py`는 좌표 배정과 데이터 분류를 확인합니다. 실제 GUI 렌더링은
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
├── src/
│   ├── Main.java                       # 보존된 기존 예제, 빌드 제외
│   ├── main/
│   │   ├── java/com/dartrip/
│   │   │   ├── MainApp.java
│   │   │   ├── component/              # 지도(MapView), 장소 카드, 코스 타임라인
│   │   │   ├── controller/
│   │   │   ├── model/                  # Region, Place와 장소 유형
│   │   │   ├── service/
│   │   │   ├── repository/
│   │   │   └── util/
│   │   └── resources/
│   │       ├── images/
│   │       ├── styles/application.css
│   │       ├── maps/                   # 로컬 Leaflet + 지도 템플릿
│   │       └── data/                   # 경계·전국 지역·추천 장소
│   └── test/java/com/dartrip/
│       ├── component/
│       ├── repository/
│       ├── service/
│       └── util/
└── tools/
    ├── build_korea_outline.py
    ├── import_place_data.py
    ├── requirements-data.txt
    └── test_import_place_data.py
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

## 전국 지도·다트·추천 구현 범위

`RegionRepository`는 행정동 경계 리소스와 대응하는 전국 3,558개 지역 코드를 제공합니다.
`DartManager`는 주입 가능한 `RandomGenerator`로 지역을 고르고 직전 지역의 연속 선택을
피합니다. `MapView`는 JavaFX `WebView`에 로컬 Leaflet을 로드해 전국 범위의 OpenStreetMap
도로 지도를 고정 표시합니다. 전체 행정경계는 한꺼번에 그리지 않고, 다트가 고른 지역 경계만
선택 결과로 표시합니다. 지도 타일은 인터넷 연결이 필요합니다.
전국 보기에서는 `korea-outline.geojson` 바깥(바다·주변 국가)을 배경색 마스크로 가려
대한민국만 보이게 하고, 10배율 이상 확대하면 마스크를 걷어 실제 해안선을 보여 줍니다.
지도 이동 범위도 대한민국 주변으로 제한합니다.
추천 장소와 코스의 장소 카드를 누르면(또는 포커스 후 Enter) 꽂힌 시·군·구 이름과 함께
카카오맵 검색을 기본 브라우저로 엽니다. 여행 코스 탭의 "코스 복사"는 지역·기간·스타일과
시간대별 장소를 일반 텍스트로 클립보드에 넣습니다.
꽂힌 지역은 최근 6곳까지 기록되고, 결과 카드의 ☆ 버튼으로 찜할 수 있습니다. 지도 왼쪽 아래
"내 여행지" 칩(찜 ★ 먼저)을 누르면 다트 없이 그 지역 결과를 다시 엽니다. 기록은
`~/.dartrip/journal.properties`에 행정동 코드로만 저장하며, 저장에 실패해도 앱은 계속 동작합니다.
추천 장소 탭에서는 지도에 유형별 색 핀을, 여행 코스 탭에서는 번호 핀과 경로선을 그립니다.
카드에 마우스를 올리면 같은 장소의 핀이 커지고 이름이 표시됩니다.

`tools/import_place_data.py`는 공식 관광지·농어촌체험휴양마을 표준자료와 Geofabrik의
대한민국 OSM 추출본에서 이름 있는 POI를 가져와 행정동 경계에 매칭하고 `places.tsv`를
만듭니다. 데이터 가져오기 도구는 `tools/requirements-data.txt`에 별도 Python 의존성을
고정합니다. `tools/build_korea_outline.py`는 읍·면·동 경계를 합쳐 지도 마스크용
`korea-outline.geojson`을 다시 만듭니다. 변환·라이선스·갱신 범위는 [MAP_DATA_LICENSE.md](MAP_DATA_LICENSE.md)를 참조하세요.
