// SPDX-License-Identifier: Apache-2.0
package com.android.calendar.datetools;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

/** The last two distinct fields edited by the user determine the third field. */
public final class DateCalculation {
    public enum Field { FIRST, SECOND, DAYS }
    public static final LocalDate MIN_DATE = LocalDate.of(1900, 1, 1);
    public static final LocalDate MAX_DATE = LocalDate.of(2100, 12, 31);
    public static final long MAX_DAYS = ChronoUnit.DAYS.between(MIN_DATE, MAX_DATE);

    private LocalDate first;
    private LocalDate second;
    private boolean backward;
    private Field lastEdited;
    private Field previousEdited;
    private Field anchor;

    public DateCalculation(LocalDate date) {
        this(date, date, false, Field.FIRST, Field.DAYS);
    }

    public DateCalculation(LocalDate first, LocalDate second, boolean backward,
            Field lastEdited, Field previousEdited) {
        checkDate(first);
        checkDate(second);
        if (lastEdited == null || previousEdited == null || lastEdited == previousEdited) {
            throw new IllegalArgumentException("Two distinct edited fields are required");
        }
        this.first = first;
        this.second = second;
        this.backward = first.equals(second) ? backward : second.isBefore(first);
        this.lastEdited = lastEdited;
        this.previousEdited = previousEdited;
        this.anchor = lastEdited == Field.DAYS ? previousEdited : lastEdited;
    }

    public Field getAnchor() { return anchor; }
    public void setAnchor(Field field) {
        if (field == null || field == Field.DAYS) throw new IllegalArgumentException("Expected a date anchor");
        anchor = field;
        if (lastEdited == Field.DAYS) previousEdited = field;
    }

    public LocalDate getFirst() { return first; }
    public LocalDate getSecond() { return second; }
    public long getDays() { return Math.abs(ChronoUnit.DAYS.between(first, second)); }
    public boolean isBackward() { return backward; }
    public Field getLastEdited() { return lastEdited; }
    public Field getPreviousEdited() { return previousEdited; }

    public Field getCalculatedField() {
        for (Field field : Field.values()) {
            if (field != lastEdited && field != previousEdited) return field;
        }
        throw new IllegalStateException("No calculated field");
    }

    public void editDate(Field field, LocalDate date) {
        if (field == Field.DAYS) throw new IllegalArgumentException("Expected a date field");
        checkDate(date);
        Field other = field == lastEdited ? previousEdited : lastEdited;
        LocalDate newFirst = field == Field.FIRST ? date : first;
        LocalDate newSecond = field == Field.SECOND ? date : second;
        if (other == Field.DAYS) {
            long delta = backward ? -getDays() : getDays();
            if (field == Field.FIRST) newSecond = newFirst.plusDays(delta);
            else newFirst = newSecond.minusDays(delta);
        }
        // Validate both results before committing, leaving the previous state intact on failure.
        checkDate(newFirst);
        checkDate(newSecond);
        first = newFirst;
        second = newSecond;
        if (!first.equals(second)) backward = second.isBefore(first);
        anchor = field;
        remember(field);
    }

    public void editDays(long days, boolean backward) {
        if (days < 0 || days > MAX_DAYS) throw new IllegalArgumentException("Invalid day count");
        long delta = backward ? -days : days;
        LocalDate newFirst = anchor == Field.FIRST ? first : second.minusDays(delta);
        LocalDate newSecond = anchor == Field.FIRST ? first.plusDays(delta) : second;
        checkDate(newFirst);
        checkDate(newSecond);
        first = newFirst;
        second = newSecond;
        this.backward = backward;
        previousEdited = anchor;
        lastEdited = Field.DAYS;
    }

    private void remember(Field field) {
        if (lastEdited != field) {
            previousEdited = lastEdited;
            lastEdited = field;
        }
    }

    private static void checkDate(LocalDate date) {
        if (date.isBefore(MIN_DATE) || date.isAfter(MAX_DATE)) {
            throw new IllegalArgumentException("Date outside supported range");
        }
    }
}
