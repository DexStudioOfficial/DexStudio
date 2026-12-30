<p align="center">
  <img src="./images/icon.png" alt="DexStudio" width="80" height="80"/>
</p>

<h2 align="center"><b>DexStudio</b></h2>
<p align="center">
  An on-device IDE to develop real, Gradle-based Android applications directly on Android devices.
</p>

<p align="center">
  <img src="https://img.shields.io/badge/License-GPLv3-blue.svg" alt="License: GPLv3">
</p>

> [!NOTE]
> **Modification Notice (GNU GPLv3 Section 5a):**
> **DexStudio** is a community-maintained modified fork of [AndroidIDE](https://github.com/AndroidIDEOfficial/AndroidIDE) (originally created by Akash Yadav and contributors).
> Modifications for DexStudio began on **December 30, 2026**, including build compatibility fixes, Windows CRLF script fixes, emulator bootstrap resilience, expired APT key workarounds, Maven Central init-script alignment, and rebranding to DexStudio.

## Features

- [x] Gradle support.
- [x] `JDK 17` (and experimental `JDK 21`) available for use.
- [x] Built-in Terminal with necessary packages.
- [x] Custom environment variables (for Build & Terminal).
- [x] SDK Manager (available via terminal).
- [x] API information for classes and their members (since, removed, deprecated).
- [x] Log reader (shows your app's logs in real-time).
- [x] Language servers for Java & XML.
- [x] UI Designer (layout inflater, drag & drop, attribute editor, Android widgets).
- [x] Git support.

## Limitations

- Projects opened in DexStudio must use Android Gradle Plugin v7.2.0 or newer.
- SDK Manager is included in the Android SDK via Terminal, though host-only tools such as NDK are not built for Android.
- Runtime package ID currently remains `com.itsaky.androidide` for compatibility with the bundled terminal bootstrap prefix until custom bootstrap packages are compiled.

## Credits & Acknowledgements

DexStudio is built upon the work of:

- **[Akash Yadav / AndroidIDEOfficial](https://github.com/AndroidIDEOfficial/AndroidIDE)** for creating AndroidIDE.
- **[Rosemoe](https://github.com/Rosemoe)** for [sora-editor](https://github.com/Rosemoe/sora-editor).
- **[Termux](https://github.com/termux)** for [Termux App](https://github.com/termux/termux-app).
- **[Bogdan Melnychuk](https://github.com/bmelnychuk)** for [AndroidTreeView](https://github.com/bmelnychuk/AndroidTreeView).
- **[George Fraser](https://github.com/georgewfraser)** for [java-language-server](https://github.com/georgewfraser/java-language-server).

Thanks to all original AndroidIDE contributors and translators.

## License

This project retains the original **GNU General Public License v3.0 (or later)** license. See the untouched [LICENSE](./LICENSE) file for full details.

```
DexStudio (modified fork of AndroidIDE) is free software: you can redistribute
it and/or modify it under the terms of the GNU General Public License as
published by the Free Software Foundation, either version 3 of the License, or
(at your option) any later version.

This program is distributed in the hope that it will be useful,
but WITHOUT ANY WARRANTY; without even the implied warranty of
MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
GNU General Public License for more details.

You should have received a copy of the GNU General Public License
along with this program.  If not, see <https://www.gnu.org/licenses/>.
```
