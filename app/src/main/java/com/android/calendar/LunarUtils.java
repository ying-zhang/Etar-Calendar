/*
 * Copyright (c) 2014, The Linux Foundation. All rights reserved.
 *
 * Redistribution and use in source and binary forms, with or without
 * modification, are permitted provided that the following conditions are
 * met:
 *     Redistributions of source code must retain the above copyright
 *     notice, this list of conditions and the following disclaimer.
 *     Redistributions in binary form must reproduce the above
 *     copyright notice, this list of conditions and the following
 *     disclaimer in the documentation and/or other materials provided
 *     with the distribution.
 *     Neither the name of The Linux Foundation nor the names of its
 *     contributors may be used to endorse or promote products derived
 *     from this software without specific prior written permission.
 *
 * THIS SOFTWARE IS PROVIDED "AS IS" AND ANY EXPRESS OR IMPLIED
 * WARRANTIES, INCLUDING, BUT NOT LIMITED TO, THE IMPLIED WARRANTIES OF
 * MERCHANTABILITY, FITNESS FOR A PARTICULAR PURPOSE AND NON-INFRINGEMENT
 * ARE DISCLAIMED.  IN NO EVENT SHALL THE COPYRIGHT OWNER OR CONTRIBUTORS
 * BE LIABLE FOR ANY DIRECT, INDIRECT, INCIDENTAL, SPECIAL, EXEMPLARY, OR
 * CONSEQUENTIAL DAMAGES (INCLUDING, BUT NOT LIMITED TO, PROCUREMENT OF
 * SUBSTITUTE GOODS OR SERVICES; LOSS OF USE, DATA, OR PROFITS; OR
 * BUSINESS INTERRUPTION) HOWEVER CAUSED AND ON ANY THEORY OF LIABILITY,
 * WHETHER IN CONTRACT, STRICT LIABILITY, OR TORT (INCLUDING NEGLIGENCE
 * OR OTHERWISE) ARISING IN ANY WAY OUT OF THE USE OF THIS SOFTWARE, EVEN
 * IF ADVISED OF THE POSSIBILITY OF SUCH DAMAGE.
 */

package com.android.calendar;

import android.content.AsyncTaskLoader;
import android.content.Context;
import android.util.LruCache;
import com.android.calendar.settings.GeneralPreferences;
import org.lineageos.china.ChinaLunarDate;
import java.time.LocalDate;
import java.util.ArrayList;

/** Offline lunar labels shared by the month, day/week, and toolbar views. */
public class LunarUtils {
    public static final int FORMAT_LUNAR_LONG = 0x00001;
    public static final int FORMAT_LUNAR_SHORT = 0x00002;
    public static final int FORMAT_ONE_FESTIVAL = 0x00004;
    public static final int FORMAT_MULTI_FESTIVAL = 0x00008;
    public static final int FORMAT_ANIMAL = 0x00010;
    private static final LruCache<LocalDate, ChinaLunarDate> CACHE = new LruCache<>(512);
    public static boolean showLunar(Context context) {
        return GeneralPreferences.Companion.getSharedPreferences(context)
                .getBoolean("preferences_china_calendar", true);
    }
    public static synchronized void clearInfo() { CACHE.evictAll(); }
    public static synchronized ChinaLunarDate getDateInfo(LocalDate date) {
        ChinaLunarDate info = CACHE.get(date);
        if (info == null) {
            info = ChinaLunarDate.of(date);
            CACHE.put(date, info);
        }
        return info;
    }
    public static String get(Context context, int year, int month, int day, int format,
            boolean showLunarBeforeFestival, ArrayList<String> result) {
        if (context == null) return null;
        ChinaLunarDate info = getDateInfo(LocalDate.of(year, month + 1, day));
        StringBuilder text = new StringBuilder();
        if (showLunarBeforeFestival || info.festival.isEmpty()) {
            if ((format & FORMAT_LUNAR_LONG) != 0) append(text, info.longLabel, result);
            else if ((format & FORMAT_LUNAR_SHORT) != 0) append(text, info.shortLabel, result);
        }
        if ((format & (FORMAT_ONE_FESTIVAL | FORMAT_MULTI_FESTIVAL)) != 0) {
            append(text, info.festival, result);
        }
        if ((format & FORMAT_ANIMAL) != 0) append(text, info.animal, result);
        return text.toString();
    }
    private static void append(StringBuilder text, String value, ArrayList<String> result) {
        if (value.isEmpty()) return;
        if (text.length() > 0) text.append(' ');
        text.append(value);
        if (result != null) result.add(value);
    }
    /** Compatibility with CalendarViewAdapter: labels are computed on demand and cached. */
    public static class LunarInfoLoader extends AsyncTaskLoader<Void> {
        public LunarInfoLoader(Context context) { super(context); }
        public void load(int year, int month, int day) { startLoading(); forceLoad(); }
        public void load(int year, int month) { startLoading(); forceLoad(); }
        public void load(int fy, int fm, int fd, int ty, int tm, int td) {
            startLoading(); forceLoad();
        }
        @Override public Void loadInBackground() { return null; }
    }
}
