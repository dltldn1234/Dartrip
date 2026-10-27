package com.dartrip;

import java.util.Objects;
import javafx.application.Application;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

/** Dartrip의 기본 JavaFX 진입점. 비즈니스 기능은 이후 단계에서 추가한다. */
public final class MainApp extends Application {
    private static final String APP_NAME = "Dartrip";
    private static final String SLOGAN = "찍히는 곳이 오늘의 여행지.";
    private static final int INITIAL_WIDTH = 1200;
    private static final int INITIAL_HEIGHT = 800;
    private static final int MIN_WIDTH = 600;
    private static final int MIN_HEIGHT = 400;

    @Override
    public void start(Stage stage) {
        Label title = new Label(APP_NAME);
        title.getStyleClass().add("app-title");

        Label subtitle = new Label(SLOGAN);
        subtitle.getStyleClass().add("app-subtitle");
        subtitle.setWrapText(true);

        VBox introduction = new VBox(title, subtitle);
        introduction.setAlignment(Pos.CENTER);
        introduction.getStyleClass().add("introduction");

        // 중앙 콘텐츠 주변 여백은 향후 지도 화면을 배치할 공간으로 남긴다.
        StackPane root = new StackPane(introduction);
        root.getStyleClass().add("app-root");

        Scene scene = new Scene(root, INITIAL_WIDTH, INITIAL_HEIGHT);
        scene.getStylesheets().add(Objects.requireNonNull(
                MainApp.class.getResource("/styles/application.css"),
                "필수 스타일 파일 /styles/application.css를 찾을 수 없습니다.").toExternalForm());

        stage.setTitle(APP_NAME);
        stage.setMinWidth(MIN_WIDTH);
        stage.setMinHeight(MIN_HEIGHT);
        stage.setScene(scene);
        stage.show();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
