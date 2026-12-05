package com.dartrip;

import com.dartrip.controller.DartController;
import java.util.Objects;
import javafx.application.Application;
import javafx.scene.Scene;
import javafx.stage.Stage;

/** Dartrip JavaFX application entry point. */
public final class MainApp extends Application {
    private static final String APP_NAME = "Dartrip";
    private static final int INITIAL_WIDTH = 1200;
    private static final int INITIAL_HEIGHT = 800;
    private static final int MIN_WIDTH = 860;
    private static final int MIN_HEIGHT = 560;

    @Override
    public void start(Stage stage) {
        Scene scene = new Scene(new DartController(getHostServices()::showDocument), INITIAL_WIDTH, INITIAL_HEIGHT);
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
