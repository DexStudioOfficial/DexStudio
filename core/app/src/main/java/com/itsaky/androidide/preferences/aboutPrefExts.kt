/*
 *  This file is part of AndroidIDE.
 *
 *  AndroidIDE is free software: you can redistribute it and/or modify
 *  it under the terms of the GNU General Public License as published by
 *  the Free Software Foundation, either version 3 of the License, or
 *  (at your option) any later version.
 *
 *  AndroidIDE is distributed in the hope that it will be useful,
 *  but WITHOUT ANY WARRANTY; without even the implied warranty of
 *  MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 *  GNU General Public License for more details.
 *
 *  You should have received a copy of the GNU General Public License
 *   along with AndroidIDE.  If not, see <https://www.gnu.org/licenses/>.
 */

package com.itsaky.androidide.preferences

import android.content.Intent
import androidx.preference.Preference
import com.itsaky.androidide.activities.AboutActivity
import com.itsaky.androidide.app.IDEApplication
import com.itsaky.androidide.resources.R
import kotlinx.parcelize.Parcelize

private const val KEY_CHANGELOG = "idepref_changelog"
private const val KEY_ABOUT = "idepref_about"

@Parcelize
class ChangelogPreference(
  override val key: String = KEY_CHANGELOG,
  override val title: Int = R.string.pref_changelog,
  override val summary: Int? = R.string.idepref_changelog_summary,
  override val icon: Int? = null
) : SimplePreference() {

  override fun onPreferenceClick(preference: Preference): Boolean {
    IDEApplication.instance.showChangelog()
    return true
  }
}

@Parcelize
class AboutPreference(
  override val key: String = KEY_ABOUT,
  override val title: Int = R.string.idepref_about_title,
  override val summary: Int? = R.string.idepref_about_summary,
  override val icon: Int? = null
) : SimplePreference() {

  override fun onPreferenceClick(preference: Preference): Boolean {
    preference.context.startActivity(Intent(preference.context, AboutActivity::class.java))
    return true
  }
}

val changelog: IPreference
  get() = ChangelogPreference()

val about: IPreference
  get() = AboutPreference()