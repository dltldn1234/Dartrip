package com.dartrip.controller;

import javafx.scene.Group;
import javafx.scene.paint.Color;
import javafx.scene.shape.Polygon;
import javafx.scene.transform.Rotate;

/** Shape 기반 다트 그래픽. Group의 원점은 바늘 끝이다. */
public final class DartView extends Group {
    private double flightAngle;

    public DartView() {
        Polygon shaft = new Polygon(0.0, 0.0, 40.0, -3.0, 55.0, 0.0, 40.0, 3.0);
        shaft.setFill(Color.web("#b8c4c8"));
        shaft.setStroke(Color.web("#27343a"));
        shaft.setStrokeWidth(0.7);
        Polygon point = new Polygon(0.0, 0.0, 13.0, -2.0, 13.0, 2.0);
        point.setFill(Color.web("#e7edef"));
        Polygon flights = new Polygon(42.0, -2.4, 58.0, -11.0, 55.0, -2.0,
                61.0, 0.0, 55.0, 2.0, 58.0, 11.0, 42.0, 2.4);
        flights.setFill(Color.web("#e45c42"));
        flights.setStroke(Color.web("#27343a"));
        flights.setStrokeWidth(0.8);
        Polygon grip = new Polygon(25.0, -3.1, 33.0, -3.1, 33.0, 3.1, 25.0, 3.1);
        grip.setFill(Color.web("#27343a"));
        getChildren().addAll(shaft, point, flights, grip);
        setScaleX(0.82);
        setScaleY(0.82);
        setMouseTransparent(true);
    }

    public void setFlightAngle(double degrees) {
        flightAngle = degrees;
        getTransforms().setAll(new Rotate(degrees, 0, 0));
    }

    public double getFlightAngle() {
        return flightAngle;
    }
}
