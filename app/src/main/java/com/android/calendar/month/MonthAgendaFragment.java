/*
 * SPDX-License-Identifier: Apache-2.0
 */
package com.android.calendar.month;

import android.content.ContentUris;
import android.content.Context;
import android.content.Intent;
import android.database.Cursor;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.provider.CalendarContract;
import android.provider.CalendarContract.Events;
import android.provider.CalendarContract.Instances;
import android.text.TextUtils;
import android.text.format.DateFormat;
import android.text.format.DateUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.graphics.ColorUtils;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.loader.app.LoaderManager;
import androidx.loader.content.CursorLoader;
import androidx.loader.content.Loader;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.android.calendar.CalendarController;
import com.android.calendar.CalendarController.EventInfo;
import com.android.calendar.CalendarController.EventType;
import com.android.calendar.EventInfoActivity;
import com.android.calendar.Utils;
import com.android.calendar.theme.DynamicThemeKt;

import java.time.Instant;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.TreeMap;

import ws.xsoh.etar.R;

/** A bounded agenda for the displayed month, separate from the full, pageable agenda view. */
public final class MonthAgendaFragment extends Fragment implements
        CalendarController.EventHandler, LoaderManager.LoaderCallbacks<Cursor> {
    private static final String MONTH = "displayed_month";
    private static final String INITIAL_TIME = "initial_time";
    private static final String[] PROJECTION = {Instances.EVENT_ID, Instances.TITLE,
            Instances.BEGIN, Instances.END, Instances.ALL_DAY, Instances.EVENT_LOCATION,
            Instances.DISPLAY_COLOR};

    private YearMonth mMonth;
    private ZoneId mZone;
    private TextView mHeading;
    private TextView mToday;
    private TextView mEmpty;
    private RecyclerView mList;
    private MonthAdapter mAdapter;

    public static MonthAgendaFragment newInstance(long timeMillis) {
        MonthAgendaFragment result = new MonthAgendaFragment();
        Bundle args = new Bundle();
        args.putLong(INITIAL_TIME, timeMillis);
        result.setArguments(args);
        return result;
    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        mZone = ZoneId.of(Utils.getTimeZone(requireContext(), null));
        mMonth = savedInstanceState != null && savedInstanceState.containsKey(MONTH)
                ? YearMonth.parse(savedInstanceState.getString(MONTH))
                : YearMonth.from(Instant.ofEpochMilli(requireArguments().getLong(INITIAL_TIME))
                        .atZone(mZone));
    }

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup parent,
            @Nullable Bundle state) {
        View root = inflater.inflate(R.layout.month_agenda, parent, false);
        root.setBackgroundColor(DynamicThemeKt.getColor(requireContext(),
                "agenda_general_background_color"));
        mHeading = root.findViewById(R.id.month_agenda_heading);
        mToday = root.findViewById(R.id.month_agenda_today);
        mEmpty = root.findViewById(R.id.month_agenda_empty);
        mList = root.findViewById(R.id.month_agenda_list);
        int secondary = DynamicThemeKt.getColor(requireContext(), "agenda_day_item_text_color");
        mHeading.setTextColor(secondary);
        mToday.setTextColor(secondary);
        mEmpty.setTextColor(secondary);
        mList.setLayoutManager(new LinearLayoutManager(requireContext()));
        mAdapter = new MonthAdapter();
        mList.setAdapter(mAdapter);
        updateHeading();
        return root;
    }

    @Override
    public void onResume() {
        super.onResume();
        mZone = ZoneId.of(Utils.getTimeZone(requireContext(), null));
        reload();
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle out) {
        super.onSaveInstanceState(out);
        out.putString(MONTH, mMonth.toString());
    }

    @Override
    public void onDestroyView() {
        LoaderManager.getInstance(this).destroyLoader(0);
        mList.setAdapter(null);
        mList = null;
        mAdapter = null;
        mHeading = null;
        mToday = null;
        mEmpty = null;
        super.onDestroyView();
    }

    @Override
    public long getSupportedEventTypes() { return EventType.UPDATE_TITLE | EventType.EVENTS_CHANGED; }

    @Override
    public void eventsChanged() { reload(); }

    @Override
    public void handleEvent(EventInfo event) {
        if (event.eventType == EventType.EVENTS_CHANGED) {
            reload();
        } else if (event.eventType == EventType.UPDATE_TITLE && event.startTime != null) {
            YearMonth month = YearMonth.of(event.startTime.getYear(), event.startTime.getMonth() + 1);
            if (!month.equals(mMonth)) {
                mMonth = month;
                updateHeading();
                if (mAdapter != null) {
                    mAdapter.replace(new ArrayList<>());
                    mEmpty.setText(R.string.month_agenda_loading);
                    mEmpty.setVisibility(View.VISIBLE);
                    mList.scrollToPosition(0);
                }
                reload();
            }
        }
    }

    private void updateHeading() {
        if (mHeading != null) {
            String month = mMonth.format(DateTimeFormatter.ofPattern(
                    DateFormat.getBestDateTimePattern(Locale.getDefault(), "yMMMM")));
            mHeading.setText(getString(R.string.month_agenda_title, month));
            updateToday(false);
        }
    }

    /** Keep today's date visible when the agenda starts on a different date. */
    private void updateToday(boolean startsToday) {
        if (mToday == null) return;
        String date = LocalDate.now(mZone).format(DateTimeFormatter.ofPattern(
                DateFormat.getBestDateTimePattern(Locale.getDefault(), "yMMMEd")));
        mToday.setText(getString(R.string.month_agenda_today, date));
        mToday.setVisibility(startsToday ? View.GONE : View.VISIBLE);
    }

    private void reload() {
        if (mList == null || !isResumed()) return;
        if (!Utils.isCalendarPermissionGranted(requireContext(), false)) {
            mAdapter.replace(new ArrayList<>());
            mEmpty.setText(R.string.month_agenda_permission);
            mEmpty.setVisibility(View.VISIBLE);
            return;
        }
        LoaderManager.getInstance(this).restartLoader(0, null, this);
    }

    @NonNull
    @Override
    public Loader<Cursor> onCreateLoader(int id, @Nullable Bundle args) {
        LocalDate first = mMonth.atDay(1);
        LocalDate after = mMonth.plusMonths(1).atDay(1);
        // All-day instances are encoded in UTC, timed instances in the calendar's display zone.
        long from = Math.min(first.atStartOfDay(mZone).toInstant().toEpochMilli(),
                first.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli());
        long to = Math.max(after.atStartOfDay(mZone).toInstant().toEpochMilli(),
                after.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli());
        Uri.Builder uri = Instances.CONTENT_URI.buildUpon();
        ContentUris.appendId(uri, from);
        ContentUris.appendId(uri, to);
        String selection = CalendarContract.Calendars.VISIBLE + "=1 AND ("
                + Events.STATUS + " IS NULL OR " + Events.STATUS + "!=" + Events.STATUS_CANCELED + ")";
        if (Utils.getHideDeclinedEvents(requireContext())) {
            selection += " AND " + Instances.SELF_ATTENDEE_STATUS + "!="
                    + CalendarContract.Attendees.ATTENDEE_STATUS_DECLINED;
        }
        return new CursorLoader(requireContext(), uri.build(), PROJECTION, selection, null,
                Instances.BEGIN + " ASC, " + Instances.TITLE + " ASC");
    }

    @Override
    public void onLoadFinished(@NonNull Loader<Cursor> loader, Cursor cursor) {
        if (mAdapter == null) return;
        TreeMap<LocalDate, List<AgendaEntry>> grouped = new TreeMap<>();
        if (cursor != null) {
            cursor.moveToPosition(-1);
            while (cursor.moveToNext()) {
                AgendaEntry entry = new AgendaEntry(cursor, requireContext());
                ZoneId zone = entry.allDay ? ZoneOffset.UTC : mZone;
                LocalDate start = Instant.ofEpochMilli(entry.begin).atZone(zone).toLocalDate();
                LocalDate last = Instant.ofEpochMilli(entry.end > entry.begin
                        ? entry.end - 1 : entry.begin).atZone(zone).toLocalDate();
                if (start.isBefore(mMonth.atDay(1))) start = mMonth.atDay(1);
                if (last.isAfter(mMonth.atEndOfMonth())) last = mMonth.atEndOfMonth();
                for (LocalDate day = start; !day.isAfter(last); day = day.plusDays(1)) {
                    grouped.computeIfAbsent(day, ignored -> new ArrayList<>()).add(entry);
                }
            }
        }
        List<AgendaRow> rows = new ArrayList<>();
        for (LocalDate day : grouped.keySet()) {
            rows.add(new AgendaRow(day, null));
            List<AgendaEntry> entries = grouped.get(day);
            entries.sort(Comparator.comparing((AgendaEntry e) -> !e.allDay)
                    .thenComparingLong(e -> e.begin));
            for (AgendaEntry entry : entries) rows.add(new AgendaRow(day, entry));
        }
        mAdapter.replace(rows);
        // Hide the "Today" banner for an empty agenda as well as when it already starts today.
        updateToday(grouped.isEmpty() || grouped.firstKey().equals(LocalDate.now(mZone)));
        mEmpty.setText(R.string.month_agenda_empty);
        mEmpty.setVisibility(rows.isEmpty() ? View.VISIBLE : View.GONE);
    }

    @Override
    public void onLoaderReset(@NonNull Loader<Cursor> loader) {
        // Rows are detached values, not references to the cursor. Keep them while refreshing.
    }

    private static final class AgendaEntry {
        final long id, begin, end;
        final String title, location;
        final boolean allDay;
        final int color;
        AgendaEntry(Cursor cursor, Context context) {
            id = cursor.getLong(0);
            title = cursor.getString(1);
            begin = cursor.getLong(2);
            end = cursor.getLong(3);
            allDay = cursor.getInt(4) != 0;
            location = cursor.getString(5);
            color = cursor.isNull(6) ? ContextCompat.getColor(context, R.color.event_center)
                    : Utils.getDisplayColorFromColor(context, cursor.getInt(6));
        }
    }

    private static final class AgendaRow {
        final LocalDate day;
        final AgendaEntry event;
        AgendaRow(LocalDate day, AgendaEntry event) { this.day = day; this.event = event; }
    }

    private final class MonthAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {
        private List<AgendaRow> mRows = new ArrayList<>();
        void replace(List<AgendaRow> rows) { mRows = rows; notifyDataSetChanged(); }
        @Override public int getItemCount() { return mRows.size(); }
        @Override public int getItemViewType(int position) { return mRows.get(position).event == null ? 0 : 1; }

        @NonNull
        @Override public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int type) {
            View view = LayoutInflater.from(parent.getContext()).inflate(type == 0
                    ? R.layout.month_agenda_date : R.layout.month_agenda_event, parent, false);
            return new RecyclerView.ViewHolder(view) {};
        }

        @Override public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
            AgendaRow row = mRows.get(position);
            Context context = holder.itemView.getContext();
            int textColor = DynamicThemeKt.getColor(context, "agenda_item_standard_color");
            int secondary = DynamicThemeKt.getColor(context, "agenda_day_item_text_color");
            if (row.event == null) {
                TextView dateView = (TextView) holder.itemView;
                String label = row.day.format(DateTimeFormatter.ofPattern(
                        DateFormat.getBestDateTimePattern(Locale.getDefault(), "MMMEd")));
                if (row.day.equals(LocalDate.now(mZone))) label = getString(R.string.month_agenda_today, label);
                dateView.setText(label);
                dateView.setTextColor(secondary);
                return;
            }
            AgendaEntry event = row.event;
            TextView title = holder.itemView.findViewById(R.id.month_agenda_event_title);
            TextView details = holder.itemView.findViewById(R.id.month_agenda_event_details);
            title.setText(TextUtils.isEmpty(event.title) ? getString(R.string.no_title_label) : event.title);
            title.setTextColor(textColor);
            String when = event.allDay ? getString(R.string.edit_event_all_day_label)
                    : DateUtils.formatDateRange(context, new java.util.Formatter(new StringBuilder(),
                            Locale.getDefault()), event.begin, event.end,
                            DateUtils.FORMAT_SHOW_TIME | (DateFormat.is24HourFormat(context)
                                    ? DateUtils.FORMAT_24HOUR : DateUtils.FORMAT_12HOUR),
                            mZone.getId()).toString();
            details.setText(TextUtils.isEmpty(event.location) ? when : when + " · " + event.location);
            details.setTextColor(secondary);
            int background = DynamicThemeKt.getColor(context, "agenda_general_background_color");
            GradientDrawable card = new GradientDrawable();
            card.setColor(ColorUtils.blendARGB(background, textColor, 0.06f));
            card.setCornerRadius(10 * context.getResources().getDisplayMetrics().density);
            holder.itemView.findViewById(R.id.month_agenda_event_card).setBackground(card);
            holder.itemView.findViewById(R.id.month_agenda_event_color).setBackgroundColor(event.color);
            holder.itemView.setOnClickListener(v -> {
                Intent intent = new Intent(Intent.ACTION_VIEW,
                        ContentUris.withAppendedId(Events.CONTENT_URI, event.id), context, EventInfoActivity.class);
                intent.putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, event.begin);
                intent.putExtra(CalendarContract.EXTRA_EVENT_END_TIME, event.end);
                startActivity(intent);
            });
        }
    }
}
