package com.tcmmall.util;

import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

public final class BusinessNumbers {
    private static final SecureRandom RANDOM = new SecureRandom();
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");

    private BusinessNumbers() {}

    public static String next(String prefix) {
        return prefix + LocalDateTime.now().format(TIME)
                + String.format(Locale.ROOT, "%06d", RANDOM.nextInt(1_000_000));
    }
}
