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

import android.os.Parcel
import androidx.preference.Preference
import kotlinx.parcelize.Parceler
import kotlinx.parcelize.Parcelize
import java.io.Serializable

/**
 * A simple preference which is expected to be clickable only.
 *
 * @author Akash Yadav
 */
@Parcelize
class SimpleClickablePreference
@JvmOverloads
constructor(
  override val key: String,
  override val title: Int,
  override val summary: Int? = null,
  override val icon: Int? = null,
  private val onClick: ((Preference) -> Boolean)? = { false }
) : SimplePreference() {

  override fun onPreferenceClick(preference: Preference): Boolean {
    return onClick?.let { it(preference) } ?: false
  }

  companion object : Parceler<SimpleClickablePreference> {

    override fun create(parcel: Parcel): SimpleClickablePreference {
      val key = parcel.readString().orEmpty()
      val title = parcel.readInt()
      val summary = if (parcel.readInt() != 0) parcel.readInt() else null
      val icon = if (parcel.readInt() != 0) parcel.readInt() else null
      @Suppress("DEPRECATION", "UNCHECKED_CAST")
      val onClick = parcel.readSerializable() as? ((Preference) -> Boolean)
      return SimpleClickablePreference(key, title, summary, icon, onClick)
    }

    override fun SimpleClickablePreference.write(parcel: Parcel, flags: Int) {
      parcel.writeString(key)
      parcel.writeInt(title)
      if (summary != null) {
        parcel.writeInt(1)
        parcel.writeInt(summary)
      } else {
        parcel.writeInt(0)
      }
      if (icon != null) {
        parcel.writeInt(1)
        parcel.writeInt(icon)
      } else {
        parcel.writeInt(0)
      }
      parcel.writeSerializable(onClick as? Serializable)
    }
  }
}
