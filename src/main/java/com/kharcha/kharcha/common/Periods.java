package com.kharcha.kharcha.common;

import java.time.*;
import java.time.format.DateTimeParseException;
import java.util.regex.Pattern;

public final class Periods {

    public record Range(Instant from, Instant to) {}   // from inclusive, to exclusive

    private static final ZoneId UTC = ZoneId.of("UTC");
    // Region ids only (Asia/Kolkata, UTC). Offsets like "+05:30" are rejected on purpose:
    // Postgres reads them POSIX-style, with the sign inverted, which silently shifts every bucket.
    private static final Pattern REGION_ID = Pattern.compile("[A-Za-z]+(/[A-Za-z_\\-]+){0,2}");

    private Periods() {}

    public static ZoneId zone(String id) {
        if (id == null || id.isBlank()) return UTC;
        if (!REGION_ID.matcher(id).matches()) {
            throw new BadRequestException("zone must be a region id like Asia/Kolkata");
        }
        try {
            return ZoneId.of(id);
        } catch (DateTimeException e) {
            throw new BadRequestException("Invalid zone: " + id);
        }
    }

    public static YearMonth month(String s, ZoneId zone) {
        if (s == null || s.isBlank()) return YearMonth.now(zone);
        try {
            return YearMonth.parse(s);   // 2026-12
        } catch (DateTimeParseException e) {
            throw new BadRequestException("month must look like 2026-12");
        }
    }

    public static Range of(YearMonth ym, ZoneId zone) {
        return new Range(ym.atDay(1).atStartOfDay(zone).toInstant(),
                ym.plusMonths(1).atDay(1).atStartOfDay(zone).toInstant());
    }

    public static Range ofYear(int year, ZoneId zone) {
        if (year < 2000 || year > 2100) throw new BadRequestException("year out of range");
        return new Range(Year.of(year).atDay(1).atStartOfDay(zone).toInstant(),
                Year.of(year + 1).atDay(1).atStartOfDay(zone).toInstant());
    }
}