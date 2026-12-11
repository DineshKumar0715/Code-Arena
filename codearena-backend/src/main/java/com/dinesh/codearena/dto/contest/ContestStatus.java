package com.dinesh.codearena.dto.contest;

import java.time.Instant;

public enum ContestStatus {
    UPCOMING,
    LIVE,
    ENDED;

    public static ContestStatus fromWindow(Instant startTime, Instant endTime, Instant now) {
        if (now.isBefore(startTime)) {
            return UPCOMING;
        }
        if (now.isBefore(endTime)) {
            return LIVE;
        }
        return ENDED;
    }
}
