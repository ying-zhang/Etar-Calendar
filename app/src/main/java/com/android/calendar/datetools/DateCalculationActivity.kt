// SPDX-License-Identifier: Apache-2.0
package com.android.calendar.datetools

import android.os.Bundle
import android.content.res.ColorStateList
import android.text.Editable
import android.text.TextWatcher
import android.widget.RadioButton
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.Toolbar
import androidx.core.content.ContextCompat
import com.android.calendar.Utils
import com.android.calendar.datetools.DateCalculation.Field
import com.android.calendar.theme.applyTheme
import com.google.android.material.button.MaterialButton
import com.google.android.material.button.MaterialButtonToggleGroup
import com.google.android.material.textfield.TextInputEditText
import com.google.android.material.textfield.TextInputLayout
import java.time.LocalDate
import java.time.ZoneId
import ws.xsoh.etar.R

class DateCalculationActivity : AppCompatActivity() {
    private lateinit var calculation: DateCalculation
    private lateinit var first: MaterialButton
    private lateinit var second: MaterialButton
    private lateinit var firstAnchor: RadioButton
    private lateinit var secondAnchor: RadioButton
    private lateinit var direction: MaterialButtonToggleGroup
    private lateinit var days: TextInputEditText
    private lateinit var daysLayout: TextInputLayout
    private lateinit var summary: TextView
    private lateinit var linkHint: TextView
    private var rendering = false

    override fun onCreate(state: Bundle?) {
        applyTheme()
        super.onCreate(state)
        setContentView(R.layout.date_calculation)
        setSupportActionBar(findViewById<Toolbar>(R.id.calculation_toolbar))
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        setTitle(R.string.date_calc_title)
        calculation = if (state == null) {
            val today = LocalDate.now(ZoneId.of(Utils.getTimeZone(this, null)))
            val date = LocalDate.ofEpochDay(intent.getLongExtra(INITIAL_DATE, today.toEpochDay()))
            DateCalculation(date.coerceIn(DateCalculation.MIN_DATE, DateCalculation.MAX_DATE))
        } else {
            DateCalculation(LocalDate.ofEpochDay(state.getLong("first")),
                LocalDate.ofEpochDay(state.getLong("second")), state.getBoolean("backward"),
                Field.valueOf(state.getString("last")!!), Field.valueOf(state.getString("previous")!!))
                .apply { setAnchor(Field.valueOf(state.getString("anchor")!!)) }
        }
        first = findViewById(R.id.calculation_first)
        second = findViewById(R.id.calculation_second)
        firstAnchor = findViewById(R.id.calculation_first_anchor)
        secondAnchor = findViewById(R.id.calculation_second_anchor)
        direction = findViewById(R.id.calculation_direction)
        days = findViewById(R.id.calculation_days)
        daysLayout = findViewById(R.id.calculation_days_layout)
        summary = findViewById(R.id.calculation_summary)
        linkHint = findViewById(R.id.calculation_link_hint)
        for (field in listOf(Field.FIRST, Field.SECOND)) {
            supportFragmentManager.setFragmentResultListener(field.name, this) { _, result ->
                try {
                    calculation.editDate(field, LocalDate.ofEpochDay(result.getLong(WheelDatePicker.DATE)))
                    daysLayout.error = null
                    render(true)
                } catch (_: IllegalArgumentException) {
                    showError(R.string.date_calc_range_error)
                }
            }
        }
        first.setOnClickListener { pickDate(Field.FIRST) }
        second.setOnClickListener { pickDate(Field.SECOND) }
        firstAnchor.setOnClickListener { setAnchor(Field.FIRST) }
        secondAnchor.setOnClickListener { setAnchor(Field.SECOND) }
        days.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                if (!rendering) updateDays()
            }
            override fun afterTextChanged(s: Editable?) {}
        })
        direction.addOnButtonCheckedListener { _, _, checked ->
            if (checked && !rendering) {
                updateDirectionStyles()
                updateDays()
            }
        }
        render(true)
        if (state != null) {
            rendering = true
            days.setText(state.getString("raw_days"))
            direction.check(if (state.getBoolean("raw_backward")) R.id.calculation_backward else R.id.calculation_forward)
            rendering = false
            updateDirectionStyles()
            daysLayout.error = state.getString("error")
            if (daysLayout.error != null) summary.setText(R.string.date_calc_invalid_summary)
        }
    }

    private fun setAnchor(field: Field) {
        calculation.setAnchor(field)
        render(false)
        if (daysLayout.error != null) summary.setText(R.string.date_calc_invalid_summary)
    }

    private fun pickDate(field: Field) {
        days.clearFocus()
        val input = getSystemService(INPUT_METHOD_SERVICE) as android.view.inputmethod.InputMethodManager
        input.hideSoftInputFromWindow(days.windowToken, 0)
        WheelDatePicker.show(supportFragmentManager, field.name,
            if (field == Field.FIRST) calculation.first else calculation.second,
            if (field == Field.FIRST) R.string.date_calc_first else R.string.date_calc_second)
    }

    private fun showError(message: Int) {
        daysLayout.error = getString(message)
        summary.setText(R.string.date_calc_invalid_summary)
    }

    private fun updateDays() {
        val value = days.text?.toString()?.toLongOrNull()
        if (value == null) {
            showError(R.string.date_calc_enter_days)
            return
        }
        try {
            calculation.editDays(value, direction.checkedButtonId == R.id.calculation_backward)
            daysLayout.error = null
            render(false)
        } catch (_: IllegalArgumentException) {
            showError(R.string.date_calc_range_error)
        }
    }

    private fun render(updateInput: Boolean) {
        rendering = true
        first.text = WheelDatePicker.formatDate(calculation.first)
        second.text = WheelDatePicker.formatDate(calculation.second)
        firstAnchor.isChecked = calculation.anchor == Field.FIRST
        secondAnchor.isChecked = calculation.anchor == Field.SECOND
        if (updateInput) days.setText(calculation.days.toString())
        direction.check(if (calculation.isBackward) R.id.calculation_backward else R.id.calculation_forward)
        updateDirectionStyles()
        summary.text = getString(R.string.date_calc_summary, calculation.days)
        val anchorHint = getString(if (calculation.anchor == Field.FIRST)
            R.string.date_calc_anchor_first_hint else R.string.date_calc_anchor_second_hint)
        linkHint.text = if (calculation.calculatedField == Field.DAYS) {
            getString(R.string.date_calc_days_derived) + " " + anchorHint
        } else {
            getString(if (calculation.anchor == Field.FIRST)
                R.string.date_calc_second_derived else R.string.date_calc_first_derived)
        }
        rendering = false
    }

    private fun updateDirectionStyles() {
        fun tint(button: MaterialButton, backward: Boolean, selected: Boolean = false) {
            val background = ContextCompat.getColor(this, if (backward)
                R.color.date_past_background else R.color.date_future_background)
            val foreground = ContextCompat.getColor(this, if (backward)
                R.color.date_past_foreground else R.color.date_future_foreground)
            button.backgroundTintList = ColorStateList.valueOf(if (selected) foreground else background)
            button.setTextColor(if (selected) background else foreground)
            button.iconTint = ColorStateList.valueOf(foreground)
            button.strokeColor = ColorStateList.valueOf(foreground)
        }
        val backward = direction.checkedButtonId == R.id.calculation_backward
        tint(findViewById(R.id.calculation_backward), true, backward)
        tint(findViewById(R.id.calculation_forward), false, !backward)
        // Color denotes chronological position even when the second date is the fixed anchor.
        tint(first, !calculation.isBackward)
        tint(second, calculation.isBackward)
    }

    override fun onSaveInstanceState(out: Bundle) {
        super.onSaveInstanceState(out)
        out.putLong("first", calculation.first.toEpochDay())
        out.putLong("second", calculation.second.toEpochDay())
        out.putBoolean("backward", calculation.isBackward)
        out.putString("last", calculation.lastEdited.name)
        out.putString("previous", calculation.previousEdited.name)
        out.putString("anchor", calculation.anchor.name)
        out.putString("raw_days", days.text?.toString())
        out.putBoolean("raw_backward", direction.checkedButtonId == R.id.calculation_backward)
        out.putString("error", daysLayout.error?.toString())
    }

    override fun onSupportNavigateUp(): Boolean {
        finish()
        return true
    }

    companion object {
        const val INITIAL_DATE = "initial_civil_date"
    }
}
