package com.freshloop.model;

import java.util.Locale;

public enum Weather {
    SUN, CLOUD, RAIN;

    /** Понимает «солнце», «облачно», «дождь», «снег» и английские варианты. Пустое или непонятное → null. */
    public static Weather parse(String text) {
        if (text == null) return null;
        String s = text.trim().toLowerCase(Locale.ROOT);
        if (s.isEmpty()) return null;
        if (s.startsWith("солн") || s.startsWith("ясно") || s.startsWith("sun") || s.startsWith("clear")) return SUN;
        if (s.startsWith("облач") || s.startsWith("пасмур") || s.startsWith("cloud")) return CLOUD;
        if (s.startsWith("дожд") || s.startsWith("снег") || s.startsWith("rain") || s.startsWith("snow")) return RAIN;
        return null;
    }

    public String label() {
        return switch (this) {
            case SUN -> "солнце";
            case CLOUD -> "облачно";
            case RAIN -> "дождь";
        };
    }
}
