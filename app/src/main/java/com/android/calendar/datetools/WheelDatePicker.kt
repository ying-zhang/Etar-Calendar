// SPDX-License-Identifier: Apache-2.0
package com.android.calendar.datetools

import android.content.res.ColorStateList
import android.graphics.Color
import androidx.core.graphics.ColorUtils
import com.google.android.material.button.MaterialButton
import com.google.android.material.color.MaterialColors
import android.os.Bundle
import android.text.format.DateFormat
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.NumberPicker
import android.widget.TextView
import androidx.fragment.app.FragmentManager
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale
import ws.xsoh.etar.R

/** A civil-date picker: no UTC midnight conversions and no embedded month grid. */
class WheelDatePicker : BottomSheetDialogFragment() {
    private var date = LocalDate.now()
    private var adjusting = false
    private lateinit var year: NumberPicker
    private lateinit var month: NumberPicker
    private lateinit var day: NumberPicker
    private lateinit var preview: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        date = LocalDate.ofEpochDay((savedInstanceState ?: requireArguments()).getLong(DATE))
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, state: Bundle?): View {
        return inflater.inflate(R.layout.date_wheel_picker, container, false)
    }

    override fun onViewCreated(view: View, state: Bundle?) {
        view.findViewById<TextView>(R.id.date_picker_title).setText(requireArguments().getInt(TITLE))
        preview = view.findViewById(R.id.date_picker_preview)
        year = view.findViewById(R.id.date_picker_year)
        month = view.findViewById(R.id.date_picker_month)
        day = view.findViewById(R.id.date_picker_day)
        year.minValue = DateCalculation.MIN_DATE.year
        year.maxValue = DateCalculation.MAX_DATE.year
        year.wrapSelectorWheel = false
        month.minValue = 1
        month.maxValue = 12
        day.minValue = 1
        day.maxValue = date.lengthOfMonth()
        year.value = date.year
        month.value = date.monthValue
        day.value = date.dayOfMonth
        val changed = NumberPicker.OnValueChangeListener { _, _, _ ->
            if (!adjusting) {
                adjusting = true
                val limit = YearMonth.of(year.value, month.value).lengthOfMonth()
                val selectedDay = day.value.coerceAtMost(limit)
                day.maxValue = limit
                day.value = selectedDay
                date = LocalDate.of(year.value, month.value, day.value)
                adjusting = false
                updatePreview()
            }
        }
        year.setOnValueChangedListener(changed)
        month.setOnValueChangedListener(changed)
        day.setOnValueChangedListener(changed)
        view.findViewById<View>(R.id.date_picker_cancel).setOnClickListener { dismiss() }
        view.findViewById<View>(R.id.date_picker_confirm).setOnClickListener {
            year.clearFocus()
            month.clearFocus()
            day.clearFocus()
            val result = Bundle().apply { putLong(DATE, date.toEpochDay()) }
            parentFragmentManager.setFragmentResult(requireArguments().getString(REQUEST)!!, result)
            dismiss()
        }
        val cancel = view.findViewById<MaterialButton>(R.id.date_picker_cancel)
        val confirm = view.findViewById<MaterialButton>(R.id.date_picker_confirm)
        val primary = MaterialColors.getColor(view, androidx.appcompat.R.attr.colorPrimary)
        cancel.backgroundTintList = ColorStateList.valueOf(Color.TRANSPARENT)
        cancel.setTextColor(MaterialColors.getColor(view, android.R.attr.textColorPrimary))
        confirm.backgroundTintList = ColorStateList.valueOf(primary)
        confirm.setTextColor(if (ColorUtils.calculateContrast(Color.WHITE, primary) >= 4.5) Color.WHITE else Color.BLACK)
        updatePreview()
    }

    override fun onStart() {
        super.onStart()
        (dialog as BottomSheetDialog).behavior.apply {
            skipCollapsed = true
            state = BottomSheetBehavior.STATE_EXPANDED
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putLong(DATE, date.toEpochDay())
    }

    private fun updatePreview() {
        preview.text = formatDate(date)
    }

    companion object {
        const val DATE = "civil_date"
        private const val REQUEST = "request_key"
        private const val TITLE = "title"

        @JvmStatic
        fun show(manager: FragmentManager, key: String, initial: LocalDate, title: Int) {
            val tag = "date-wheel:$key"
            if (manager.isStateSaved || manager.findFragmentByTag(tag) != null) return
            WheelDatePicker().apply {
                arguments = Bundle().apply {
                    putString(REQUEST, key)
                    putLong(DATE, initial.coerceIn(DateCalculation.MIN_DATE, DateCalculation.MAX_DATE).toEpochDay())
                    putInt(TITLE, title)
                }
            }.show(manager, tag)
        }

        @JvmStatic
        fun formatDate(date: LocalDate): String = date.format(DateTimeFormatter.ofPattern(
            DateFormat.getBestDateTimePattern(Locale.getDefault(), "yMMMEd"), Locale.getDefault()))
    }
}
