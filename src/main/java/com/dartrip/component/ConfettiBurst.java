package com.dartrip.component;

import com.dartrip.util.MapCoordinateConverter.Point;
import java.util.ArrayList;
import java.util.List;
import java.util.random.RandomGenerator;
import javafx.animation.Animation;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.scene.Group;
import javafx.scene.paint.Color;
import javafx.scene.shape.Rectangle;
import javafx.util.Duration;

/** 다트가 꽂힌 지점에서 색종이 조각이 위로 터졌다가 중력으로 떨어지며 사라지는 효과. */
public final class ConfettiBurst {
    private static final int PIECE_COUNT = 34;
    private static final double MIN_SPEED = 170;
    private static final double MAX_SPEED = 360;
    /** 위쪽 반원(-170°~-10°)으로만 터지게 해 아래로 바로 떨어지는 조각이 없게 한다. */
    private static final double MIN_ANGLE = Math.toRadians(-170);
    private static final double MAX_ANGLE = Math.toRadians(-10);
    private static final double MAX_SPIN_DEGREES_PER_SECOND = 720;
    private static final double PIECE_WIDTH = 6;
    private static final double PIECE_HEIGHT = 10;
    private static final double PIECE_CORNER = 2;
    private static final double LIFETIME_SECONDS = 1.1;
    /** 수명 중 이 비율이 지나면 서서히 투명해진다. */
    private static final double FADE_START = 0.6;
    private static final double NANOS_PER_SECOND = 1e9;
    private static final Duration FRAME = Duration.millis(16);
    private static final List<Color> COLORS = List.of(
            Color.web("#f0603f"), Color.web("#ffb347"), Color.web("#2fa57a"),
            Color.web("#3f8cf0"), Color.web("#f5d547"), Color.web("#c46bd6"));

    private ConfettiBurst() {
    }

    /** 초기 속도(px/s)와 회전 속도(°/s)를 가진 조각 하나의 운동. */
    public record Particle(double velocityX, double velocityY, double spinDegreesPerSecond) {
        /** 화면 좌표 기준 중력 가속도(px/s²). */
        public static final double GRAVITY = 620;

        /** 각도(라디안)와 속력(px/s)으로 만든 조각. 화면 좌표라 음수 각도가 위쪽이다. */
        public static Particle launched(double angleRadians, double speed, double spinDegreesPerSecond) {
            return new Particle(Math.cos(angleRadians) * speed, Math.sin(angleRadians) * speed,
                    spinDegreesPerSecond);
        }

        /** 출발점 기준 {@code seconds}초 뒤 위치. y가 클수록 아래다. */
        public Point offsetAt(double seconds) {
            return new Point(velocityX * seconds,
                    velocityY * seconds + GRAVITY * seconds * seconds / 2);
        }

        public double rotationAt(double seconds) {
            return spinDegreesPerSecond * seconds;
        }
    }

    /**
     * 조각을 {@code layer}에 올려 터뜨리고, 수명이 끝나면 스스로 지우는 애니메이션을 돌려준다.
     * 도중에 멈추면 조각이 남으므로 호출하는 쪽에서 레이어를 비운다.
     */
    public static Animation create(Group layer, Point origin, RandomGenerator random) {
        List<Rectangle> pieces = new ArrayList<>();
        List<Particle> particles = new ArrayList<>();
        for (int index = 0; index < PIECE_COUNT; index++) {
            Rectangle piece = new Rectangle(PIECE_WIDTH, PIECE_HEIGHT, COLORS.get(index % COLORS.size()));
            piece.setArcWidth(PIECE_CORNER);
            piece.setArcHeight(PIECE_CORNER);
            pieces.add(piece);
            particles.add(Particle.launched(
                    random.nextDouble(MIN_ANGLE, MAX_ANGLE),
                    random.nextDouble(MIN_SPEED, MAX_SPEED),
                    random.nextDouble(-MAX_SPIN_DEGREES_PER_SECOND, MAX_SPIN_DEGREES_PER_SECOND)));
        }

        long[] startedAt = {0};
        Timeline timeline = new Timeline();
        timeline.getKeyFrames().add(new KeyFrame(FRAME, event -> {
            if (startedAt[0] == 0) {
                startedAt[0] = System.nanoTime();
                layer.getChildren().addAll(pieces);
            }
            double seconds = (System.nanoTime() - startedAt[0]) / NANOS_PER_SECOND;
            double progress = Math.min(1.0, seconds / LIFETIME_SECONDS);
            double opacity = progress < FADE_START ? 1.0 : (1.0 - progress) / (1.0 - FADE_START);
            for (int index = 0; index < pieces.size(); index++) {
                Particle particle = particles.get(index);
                Point offset = particle.offsetAt(seconds);
                Rectangle piece = pieces.get(index);
                piece.setX(origin.x() + offset.x() - PIECE_WIDTH / 2);
                piece.setY(origin.y() + offset.y() - PIECE_HEIGHT / 2);
                piece.setRotate(particle.rotationAt(seconds));
                piece.setOpacity(opacity);
            }
            if (progress >= 1.0) {
                timeline.stop();
                layer.getChildren().removeAll(pieces);
            }
        }));
        timeline.setCycleCount(Animation.INDEFINITE);
        return timeline;
    }
}
