package org.lineageos.china;

import android.content.Context;
import android.util.Log;
import org.json.JSONArray;
import org.json.JSONObject;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.Map;
import java.util.zip.GZIPInputStream;

/** Best effort online holiday refresh. Embedded reviewed data remains the offline fallback. */
public final class ChinaHolidaySync {
    private static final String TAG = "ChinaHolidaySync";
    private static final String BLOG = "https://ying-zhang.cn/jiejiari/";
    private static final String APPLE = "https://calendars.icloud.com/holidays/cn_zh.ics";
    private static final String MIUI = "https://api.comm.miui.com/holiday/holiday.jsp";
    private static volatile boolean started;
    private ChinaHolidaySync() {}

    public static void start(Context context) {
        if (started) return;
        synchronized (ChinaHolidaySync.class) {
            if (started) return;
            started = true;
        }
        new Thread(() -> refresh(), "china-holiday-sync").start();
    }

    private static void refresh() {
        try {
            LocalDate now = LocalDate.now();
            Map<Integer, Map<LocalDate, ChinaHolidayData.DayInfo>> apple = parseApple(download(APPLE));
            JSONObject miui = new JSONObject(download(MIUI));
            for (int year = now.getYear() - 1; year <= now.getYear() + 1; year++) {
                Map<LocalDate, ChinaHolidayData.DayInfo> blog = parseBlog(year);
                if (blog != null) { ChinaHolidayData.replaceYear(year, blog); continue; }
                Map<LocalDate, ChinaHolidayData.DayInfo> fallback = apple.get(year);
                if (fallback != null && !fallback.isEmpty()) {
                    ChinaHolidayData.replaceYear(year, fallback);
                    continue;
                }
                fallback = parseMiuiYear(miui, year);
                if (fallback != null && !fallback.isEmpty()) ChinaHolidayData.replaceYear(year, fallback);
            }
            Log.i(TAG, "online holiday refresh complete");
        } catch (Exception e) {
            Log.w(TAG, "online holiday refresh failed; using embedded data", e);
        }
    }

    private static Map<LocalDate, ChinaHolidayData.DayInfo> parseBlog(int year) {
        try {
            JSONObject root = new JSONObject(download(BLOG + year + ".json"));
            if (!root.optBoolean("complete", false)) return null;
            JSONArray rows = root.optJSONArray("exceptions");
            if (rows == null) return null;
            Map<LocalDate, ChinaHolidayData.DayInfo> result = new HashMap<>();
            for (int i = 0; i < rows.length(); i++) {
                JSONObject row = rows.getJSONObject(i);
                LocalDate day = LocalDate.parse(row.getString("date"));
                if (day.getYear() == year) result.put(day, ChinaHolidayData.of(
                        row.optString("name", "节假日"), "holiday".equals(row.optString("type"))));
            }
            return result;
        } catch (Exception ignored) {
            try { return parseBlogIcs(download(BLOG + year + ".ics"), year); }
            catch (Exception unused) { return null; }
        }
    }

    private static Map<LocalDate, ChinaHolidayData.DayInfo> parseBlogIcs(String body, int year) {
        Map<LocalDate, ChinaHolidayData.DayInfo> result = new HashMap<>();
        String[] events = body.replace("\r\n ", "").replace("\n ", "").split("BEGIN:VEVENT");
        for (String event : events) {
            String type = field(event, "X-JIEJIARI-TYPE:");
            if (!("holiday".equals(type) || "makeup_workday".equals(type))) continue;
            String start = field(event, "DTSTART;VALUE=DATE:");
            String end = field(event, "DTEND;VALUE=DATE:");
            if (start.length() != 8) continue;
            try {
                LocalDate first = LocalDate.of(Integer.parseInt(start.substring(0, 4)),
                        Integer.parseInt(start.substring(4, 6)), Integer.parseInt(start.substring(6, 8)));
                LocalDate last = end.length() == 8 ? LocalDate.of(Integer.parseInt(end.substring(0, 4)),
                        Integer.parseInt(end.substring(4, 6)), Integer.parseInt(end.substring(6, 8))) : first.plusDays(1);
                boolean off = "holiday".equals(type);
                for (LocalDate day = first; day.isBefore(last); day = day.plusDays(1))
                    if (day.getYear() == year) result.put(day, ChinaHolidayData.of(off ? "节假日" : "调休", off));
            } catch (RuntimeException ignored) { }
        }
        return result.isEmpty() ? null : result;
    }

    private static Map<Integer, Map<LocalDate, ChinaHolidayData.DayInfo>> parseApple(String body) {
        Map<Integer, Map<LocalDate, ChinaHolidayData.DayInfo>> result = new HashMap<>();
        String[] events = body.replace("\r\n ", "").replace("\n ", "").split("BEGIN:VEVENT");
        for (String event : events) {
            String special = field(event, "X-APPLE-SPECIAL-DAY:");
            if (!("WORK-HOLIDAY".equals(special) || "ALTERNATE-WORKDAY".equals(special))) continue;
            String start = field(event, "DTSTART;VALUE=DATE:");
            String end = field(event, "DTEND;VALUE=DATE:");
            if (start.length() != 8) continue;
            try {
                LocalDate first = LocalDate.of(Integer.parseInt(start.substring(0, 4)),
                        Integer.parseInt(start.substring(4, 6)), Integer.parseInt(start.substring(6, 8)));
                LocalDate last = first.plusDays(1);
                if (end.length() == 8) last = LocalDate.of(Integer.parseInt(end.substring(0, 4)),
                        Integer.parseInt(end.substring(4, 6)), Integer.parseInt(end.substring(6, 8)));
                boolean off = "WORK-HOLIDAY".equals(special);
                for (LocalDate day = first; day.isBefore(last); day = day.plusDays(1)) {
                    result.computeIfAbsent(day.getYear(), ignored -> new HashMap<>()).put(day,
                            ChinaHolidayData.of(off ? "节假日" : "调休", off));
                }
            } catch (RuntimeException ignored) { }
        }
        return result;
    }

    private static Map<LocalDate, ChinaHolidayData.DayInfo> parseMiuiYear(JSONObject root, int year) {
        JSONArray years = root.optJSONArray("holiday");
        if (years == null) return null;
        for (int i = 0; i < years.length(); i++) {
            JSONObject row = years.optJSONObject(i);
            if (row == null || row.optInt("year", -1) != year) continue;
            Map<LocalDate, ChinaHolidayData.DayInfo> result = new HashMap<>();
            addDayOfYear(result, year, row.optJSONArray("freeday"), true);
            addDayOfYear(result, year, row.optJSONArray("workday"), false);
            return result;
        }
        return null;
    }

    private static void addDayOfYear(Map<LocalDate, ChinaHolidayData.DayInfo> result, int year,
            JSONArray days, boolean dayOff) {
        if (days == null) return;
        for (int i = 0; i < days.length(); i++) {
            try { result.put(LocalDate.ofYearDay(year, days.optInt(i, -1)),
                    ChinaHolidayData.of(dayOff ? "节假日" : "调休", dayOff)); }
            catch (RuntimeException ignored) { }
        }
    }

    private static String field(String event, String prefix) {
        int start = event.indexOf(prefix);
        if (start < 0) return "";
        start += prefix.length();
        int end = event.indexOf('\n', start);
        if (end < 0) end = event.length();
        return event.substring(start, end).trim().replace("\r", "");
    }

    private static String download(String address) throws Exception {
        HttpURLConnection connection = (HttpURLConnection) new URL(address).openConnection();
        connection.setConnectTimeout(12000); connection.setReadTimeout(12000);
        connection.setRequestProperty("Accept-Encoding", "gzip");
        connection.setRequestProperty("User-Agent", "LineageOS-CN-Calendar");
        try (InputStream raw = connection.getInputStream()) {
            byte[] bytes = readAll(raw);
            if (bytes.length >= 2 && (bytes[0] & 0xff) == 0x1f && (bytes[1] & 0xff) == 0x8b)
                bytes = readAll(new GZIPInputStream(new ByteArrayInputStream(bytes)));
            return new String(bytes, StandardCharsets.UTF_8);
        } finally { connection.disconnect(); }
    }

    private static byte[] readAll(InputStream input) throws Exception {
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        byte[] buffer = new byte[8192]; int count;
        while ((count = input.read(buffer)) != -1) output.write(buffer, 0, count);
        return output.toByteArray();
    }
}
