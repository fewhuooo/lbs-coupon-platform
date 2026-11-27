package com.lbs.coupon.common;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;

/**
 * Standardized timestamp utilities using SQLite-sortable yyyy-MM-dd HH:mm:ss format.
 */
public final class TimeUtils {

    public static final DateTimeFormatter FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private TimeUtils() {
    }

    public static String nowStr() {
        return LocalDateTime.now().format(FORMATTER);
    }

    public static String format(LocalDateTime time) {
        return time.format(FORMATTER);
    }

    public static LocalDateTime parse(String raw) {
        if (raw == null || raw.isBlank()) {
            throw new BusinessException("时间不能为空");
        }
        String normalized = raw.trim().replace('T', ' ');
        if (normalized.length() == 16) {
            normalized = normalized + ":00";
        }
        try {
            return LocalDateTime.parse(normalized, FORMATTER);
        } catch (DateTimeParseException ex) {
            throw new BusinessException("时间格式无效，请使用 yyyy-MM-dd HH:mm:ss: " + raw);
        }
    }

    public static String normalize(String raw) {
        return format(parse(raw));
    }

    public static boolean isValidRange(String startTime, String endTime) {
        return parse(startTime).isBefore(parse(endTime));
    }
}
