// SPDX-License-Identifier: Apache-2.0
package org.lineageos.china;

import org.junit.Test;
import static org.junit.Assert.*;
import java.time.LocalDate;
import java.util.Calendar;
import java.util.HashMap;
import java.util.Map;
import java.util.TimeZone;

public class ChinaHolidayDataTest {
    private static Calendar day(int year, int month, int day) {
        Calendar time = Calendar.getInstance(TimeZone.getTimeZone("Asia/Shanghai"));
        time.clear();
        time.set(year, month - 1, day, 8, 0);
        return time;
    }

    @Test public void ordinarySaturdayIsNotAnExplicitHoliday() {
        assertNull(ChinaHolidayData.get(LocalDate.of(2026, 12, 19)));
        assertTrue(ChinaHolidayData.distance(day(2026, 12, 19), false, false) > 0);
    }

    @Test public void announcedHolidayMatchesButMakeupDayDoesNot() {
        assertEquals(0, ChinaHolidayData.distance(day(2027, 1, 1), false, false));
        assertFalse(ChinaHolidayData.get(LocalDate.of(2027, 1, 31)).dayOff);
        assertEquals(0, ChinaHolidayData.distance(day(2027, 1, 31), false, true));
        assertTrue(ChinaHolidayData.distance(day(2027, 1, 31), false, false) > 0);
    }

    @Test public void unknownYearWaitsInsteadOfAssumingWeekdays() {
        assertEquals(-1, ChinaHolidayData.distance(day(2098, 1, 6), false, true));
        assertEquals(-1, ChinaHolidayData.distance(day(2098, 1, 6), false, false));
    }

    @Test public void replacementChangesCoverageAndSchedulingTogether() {
        Map<LocalDate, ChinaHolidayData.DayInfo> dates = new HashMap<>();
        LocalDate monday = LocalDate.of(2099, 1, 5);
        dates.put(monday, ChinaHolidayData.of("test", true));
        try {
            ChinaHolidayData.replaceYear(2099, dates);
            assertTrue(ChinaHolidayData.covers(2099));
            assertEquals(0, ChinaHolidayData.distance(day(2099, 1, 5), false, false));
            assertEquals(1, ChinaHolidayData.distance(day(2099, 1, 5), false, true));
        } finally {
            ChinaHolidayData.replaceYear(2099, new HashMap<>());
        }
    }

    @Test public void multiDayHolidayNameAppearsOnlyOnItsActualDate() {
        assertTrue(ChinaLunarDate.isHolidayNameDate(LocalDate.of(2026, 2, 17),
                ChinaHolidayData.of("春节", true)));
        assertFalse(ChinaLunarDate.isHolidayNameDate(LocalDate.of(2026, 2, 18),
                ChinaHolidayData.of("春节", true)));
        assertTrue(ChinaLunarDate.isHolidayNameDate(LocalDate.of(2026, 10, 1),
                ChinaHolidayData.of("国庆节", true)));
        assertFalse(ChinaLunarDate.isHolidayNameDate(LocalDate.of(2026, 10, 2),
                ChinaHolidayData.of("国庆节", true)));
        assertFalse(ChinaLunarDate.isHolidayNameDate(LocalDate.of(2026, 10, 2),
                ChinaHolidayData.of("春节", false)));
        // Combined festival names only apply to each festival's own date.
        assertTrue(ChinaLunarDate.isHolidayNameDate(LocalDate.of(2023, 9, 29),
                ChinaHolidayData.of("中秋节、国庆节", true)));
        assertTrue(ChinaLunarDate.isHolidayNameDate(LocalDate.of(2023, 10, 1),
                ChinaHolidayData.of("中秋节、国庆节", true)));
        assertFalse(ChinaLunarDate.isHolidayNameDate(LocalDate.of(2023, 10, 2),
                ChinaHolidayData.of("中秋节、国庆节", true)));
        assertFalse(ChinaLunarDate.isHolidayNameDate(LocalDate.of(2023, 9, 30),
                ChinaHolidayData.of("中秋节、国庆节", true)));
        // Unknown/generic fallback names never claim every day of a break.
        assertFalse(ChinaLunarDate.isHolidayNameDate(LocalDate.of(2026, 10, 2),
                ChinaHolidayData.of("节假日", true)));
    }

    @Test public void productionFestivalContainsOnlyNamesForThisDate() {
        assertEquals("中秋节", ChinaLunarDate.of(LocalDate.parse("2023-09-29")).festival);
        assertEquals("国庆节", ChinaLunarDate.of(LocalDate.parse("2023-10-01")).festival);
        assertEquals("国庆节", ChinaLunarDate.of(LocalDate.parse("2025-10-01")).festival);
        assertEquals("中秋节", ChinaLunarDate.of(LocalDate.parse("2025-10-06")).festival);
        assertEquals("国庆节、中秋节", ChinaLunarDate.holidayNameForDate(
                LocalDate.parse("2020-10-01"), ChinaHolidayData.of("国庆节、中秋节", true)));
        assertEquals("除夕", ChinaLunarDate.of(LocalDate.parse("2026-02-16")).festival);
    }
}
