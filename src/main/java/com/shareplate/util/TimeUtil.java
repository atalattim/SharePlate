package com.shareplate.util;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;

public final class TimeUtil {

    public static final ZoneId IST_ZONE = ZoneId.of("Asia/Kolkata");
    private static final DateTimeFormatter DISPLAY_FMT = DateTimeFormatter.ofPattern("dd MMM yyyy, hh:mm a 'IST'");

    private TimeUtil() {}

    public static LocalDateTime nowIst() {
        return LocalDateTime.now(IST_ZONE);
    }

    public static String formatIst(LocalDateTime dt) {
        if (dt == null) return "-";
        return dt.format(DISPLAY_FMT);
    }

    public static String formatIst(Instant instant) {
        if (instant == null) return "-";
        return LocalDateTime.ofInstant(instant, IST_ZONE).format(DISPLAY_FMT);
    }

    public static String formatRemainingTime(LocalDateTime expiresAt, LocalDateTime now) {
        if (expiresAt == null || now == null) return "Unknown";
        if (!expiresAt.isAfter(now)) return "Expired";
        Duration d = Duration.between(now, expiresAt);
        long hours = d.toHours();
        long mins = d.toMinutesPart();
        if (hours >= 24) {
            long days = hours / 24;
            long remH = hours % 24;
            return days + "d " + remH + "h left";
        }
        if (hours > 0) {
            return hours + "h " + mins + "m left";
        }
        return mins + "m left";
    }

    public static String urgencyLevel(LocalDateTime expiresAt, LocalDateTime now) {
        if (expiresAt == null || !expiresAt.isAfter(now)) return "EXPIRED";
        long hours = Duration.between(now, expiresAt).toHours();
        if (hours <= 3) return "CRITICAL";
        if (hours <= 8) return "URGENT";
        return "NORMAL";
    }
}
