/*
 * Copyright (C) 2020 Dominik Schürmann <dominik@schuermann.eu>
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <http://www.gnu.org/licenses/>.
 */

package com.android.calendar

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.method.LinkMovementMethod
import android.text.style.URLSpan
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import androidx.fragment.app.Fragment
import ws.xsoh.etar.R
import java.util.Calendar

class AboutFragment : Fragment() {
    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View? {
        return inflater.inflate(R.layout.about, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        view.findViewById<TextView>(R.id.version).text = Utils.getVersionCode(context)

        val year = Calendar.getInstance().get(Calendar.YEAR).toString()
        view.findViewById<TextView>(R.id.copyright).text = getString(R.string.app_copyright, year)
        setHolidaySourceLinks(view)

        view.findViewById<LinearLayout>(R.id.authorsLayout).setOnClickListener {
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(getString(R.string.app_authors_url))))
        }

        view.findViewById<Button>(R.id.changelog).setOnClickListener {
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(getString(R.string.app_changelog))))
        }

        view.findViewById<Button>(R.id.issues).setOnClickListener {
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(getString(R.string.app_issues_url))))
        }

        view.findViewById<LinearLayout>(R.id.licenseLayout).setOnClickListener {
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(getString(R.string.app_license_url))))
        }

        view.findViewById<Button>(R.id.source).setOnClickListener {
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(getString(R.string.app_source_url))))
        }
    }

    private fun setHolidaySourceLinks(view: View) {
        val text = view.findViewById<TextView>(R.id.chinaHolidaySources)
        val links = listOf(
            R.string.china_holiday_blog to R.string.china_holiday_blog_url,
            R.string.china_holiday_apple to R.string.china_holiday_apple_url,
            R.string.china_holiday_miui to R.string.china_holiday_miui_url,
            R.string.china_holiday_dataset to R.string.china_holiday_dataset_url,
            R.string.china_holiday_source_repo to R.string.china_holiday_source_repo_url,
            R.string.china_holiday_upstream to R.string.china_holiday_upstream_url
        )
        val builder = SpannableStringBuilder(getString(R.string.china_holiday_sources_title))
        builder.append('\n')
        links.forEachIndexed { index, pair ->
            val start = builder.length
            builder.append(getString(pair.first))
            builder.setSpan(URLSpan(getString(pair.second)), start, builder.length,
                Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            if (index == 2) builder.append('\n')
            else if (index == 3) builder.append('\n')
            else if (index < links.lastIndex) builder.append(" · ")
        }
        text.text = builder
        text.movementMethod = LinkMovementMethod.getInstance()
        text.highlightColor = android.graphics.Color.TRANSPARENT
    }

}
