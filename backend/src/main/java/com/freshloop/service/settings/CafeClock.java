package com.freshloop.service.settings;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;

/** Часы по времени кафе: часовой пояс меняется, когда кафе выбирает другой город в настройках. */
public class CafeClock extends Clock {

    private volatile ZoneId zone;

    public CafeClock(ZoneId zone) {
        this.zone = zone;
    }

    public void setZone(ZoneId zone) {
        this.zone = zone;
    }

    @Override
    public ZoneId getZone() {
        return zone;
    }

    @Override
    public Clock withZone(ZoneId zone) {
        return Clock.system(zone);
    }

    @Override
    public Instant instant() {
        return Instant.now();
    }
}
