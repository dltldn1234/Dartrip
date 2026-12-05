package com.dartrip.component;

import com.dartrip.model.Place;
import java.util.List;

/** 장소를 지도 위 핀으로 보여 주는 화면. 목록·코스 패널이 지도 구현을 몰라도 핀을 그릴 수 있게 한다. */
public interface PlacePinBoard {
    /**
     * 이전 핀을 지우고 좌표가 있는 장소만 핀으로 그린다. 좌표가 없는 장소는 건너뛴다.
     *
     * @param numbered 참이면 목록 순서대로 번호를 달고 경로선으로 잇는다(여행 코스)
     */
    void showPins(List<Place> places, boolean numbered);

    /** {@code showPins}에 넘긴 목록의 {@code index}번째 장소 핀을 강조하거나 원래대로 돌린다. */
    void highlightPin(int index, boolean active);

    void clearPins();
}
