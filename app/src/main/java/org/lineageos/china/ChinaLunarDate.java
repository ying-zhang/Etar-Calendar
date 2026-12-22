// SPDX-License-Identifier: Apache-2.0
package org.lineageos.china;

import com.nlf.calendar.Lunar;
import com.nlf.calendar.Solar;
import java.time.LocalDate;

/** Convert a displayed Chinese civil date offline, independently of the device timezone. */
public final class ChinaLunarDate {
    private static final String[] MONTHS = {"正月", "二月", "三月", "四月", "五月", "六月",
            "七月", "八月", "九月", "十月", "冬月", "腊月"};
    private static final String[] DAYS = {"初一", "初二", "初三", "初四", "初五", "初六", "初七",
            "初八", "初九", "初十", "十一", "十二", "十三", "十四", "十五", "十六", "十七",
            "十八", "十九", "二十", "廿一", "廿二", "廿三", "廿四", "廿五", "廿六", "廿七",
            "廿八", "廿九", "三十"};
    public final String longLabel;
    public final String shortLabel;
    public final String festival;
    public final String animal;
    public final boolean isMonthStart;

    private ChinaLunarDate(String full, String shortName, String festival, String animal,
            boolean isMonthStart) {
        this.longLabel = full;
        this.shortLabel = shortName;
        this.festival = festival;
        this.animal = animal;
        this.isMonthStart = isMonthStart;
    }

    /** Whether the official holiday name belongs on this date rather than the rest of its break. */
    public static boolean isHolidayNameDate(LocalDate date, ChinaHolidayData.DayInfo holiday) {
        return !holidayNameForDate(date, holiday).isEmpty();
    }

    public static String holidayNameForDate(LocalDate date, ChinaHolidayData.DayInfo holiday) {
        if (holiday == null || !holiday.dayOff || holiday.name == null) return "";
        Lunar lunar = Solar.fromYmd(date.getYear(), date.getMonthValue(), date.getDayOfMonth()).getLunar();
        java.util.List<String> matches = new java.util.ArrayList<>();
        for (String part : holiday.name.split("、")) {
            String name = part.trim();
            if (isFestivalDate(date, lunar, name) && !matches.contains(name)) matches.add(name);
        }
        return String.join("、", matches);
    }

    private static boolean isFestivalDate(LocalDate date, Lunar lunar, String name) {
        boolean regularMonth = lunar.getMonth() > 0;
        int month = Math.abs(lunar.getMonth());
        int day = lunar.getDay();
        switch (name) {
            case "春节": return regularMonth && month == 1 && day == 1;
            case "元旦": return date.getMonthValue() == 1 && date.getDayOfMonth() == 1;
            case "清明节": return "清明".equals(lunar.getJieQi());
            case "劳动节": return date.getMonthValue() == 5 && date.getDayOfMonth() == 1;
            case "端午节": return regularMonth && month == 5 && day == 5;
            case "中秋节": return regularMonth && month == 8 && day == 15;
            case "国庆节": return date.getMonthValue() == 10 && date.getDayOfMonth() == 1;
            default: return false;
        }
    }

    public static ChinaLunarDate of(LocalDate date) {
        Lunar lunar = Solar.fromYmd(date.getYear(), date.getMonthValue(),
                date.getDayOfMonth()).getLunar();
        int month = Math.abs(lunar.getMonth());
        int day = lunar.getDay();
        boolean leap = lunar.getMonth() < 0;
        String monthName = (leap ? "闰" : "") + MONTHS[month-1];
        String festival = "";
        if (!leap) {
            switch (month * 100 + day) {
                case 101: festival = "春节"; break;
                case 115: festival = "元宵节"; break;
                case 505: festival = "端午节"; break;
                case 707: festival = "七夕"; break;
                case 815: festival = "中秋节"; break;
                case 909: festival = "重阳节"; break;
                case 1208: festival = "腊八节"; break;
                default: break;
            }
            if (month == 12 && day >= 29) {
                Lunar next = Solar.fromYmd(date.getYear(), date.getMonthValue(),
                        date.getDayOfMonth()).next(1).getLunar();
                if (next.getMonth() == 1 && next.getDay() == 1) festival = "除夕";
            }
        }
        ChinaHolidayData.DayInfo holiday = ChinaHolidayData.get(date);
        String jieQi = lunar.getJieQi();
        if (holiday != null) {
            if (holiday.dayOff) {
                String actualName = holidayNameForDate(date, holiday);
                if (!actualName.isEmpty()) {
                    festival = actualName;
                } else if (!festival.isEmpty()) {
                    // Keep an actual lunar festival (for example New Year's Eve) on its date.
                } else if (jieQi != null && !jieQi.isEmpty()) {
                    festival = jieQi;
                } else {
                    // Other days of a break show the lunar day; the badge marks them as off.
                    festival = "";
                }
            } else {
                // Do not hide a solar term that happens to fall on a makeup workday.
                festival = (jieQi == null || jieQi.isEmpty()) ? "调休上班" : jieQi + "·调休上班";
            }
        } else {
            if (festival.isEmpty()) festival = jieQi == null ? "" : jieQi;
        }
        String animal = lunar.getYearShengXiao();
        return new ChinaLunarDate("农历" + monthName + DAYS[day-1],
                day == 1 ? monthName : DAYS[day-1], festival, animal, day == 1);
    }
}
