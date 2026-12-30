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

package com.itsaky.androidide.javac.services.fs

import com.itsaky.androidide.utils.VMUtils
import openjdk.tools.javac.file.CacheFSInfo
import org.slf4j.LoggerFactory
import java.nio.file.Path

/**
 * Singleton class for [CacheFSInfo] to avoid reading attributes of same file multiple times.
 *
 * @author Akash Yadav
 */
object CacheFSInfoSingleton : CacheFSInfo() {

  const val TEST_PROP_ENABLED_ON_JVM = "ide.testing.javac.fsCache.isEnabledOnJVM"
  private val log = LoggerFactory.getLogger(CacheFSInfoSingleton::class.java)

  /**
   * Evicts cached filesystem entries for the given [file] (and its cached canonical path, if any).
   */
  fun invalidate(file: Path) {
    val normalized = file.normalize()
    val canonical = canonicalPathCache.remove(file) ?: canonicalPathCache.remove(normalized)
    attributeCache.remove(file)
    attributeCache.remove(normalized)
    synchronized(jarClassPathCache) {
      jarClassPathCache.remove(file)
      jarClassPathCache.remove(normalized)
    }
    if (canonical != null) {
      canonicalPathCache.remove(canonical)
      attributeCache.remove(canonical)
      synchronized(jarClassPathCache) {
        jarClassPathCache.remove(canonical)
      }
    }
  }

  /**
   * Evicts all negative-cached (non-existent) entries as well as any entries matching [predicate].
   * This ensures newly generated or updated build artifacts (such as `R.jar` or `classes.jar`)
   * are re-stat'd without discarding cached entries for immutable external library JARs.
   */
  @JvmOverloads
  fun clearMissingAnd(predicate: (Path) -> Boolean = { false }) {
    val toRemove = HashSet<Path>()

    for ((path, attrs) in attributeCache.entries) {
      if (!attrs.isPresent || predicate(path)) {
        toRemove.add(path)
      }
    }

    for ((key, canonical) in canonicalPathCache.entries) {
      if (predicate(key) || predicate(canonical) || key in toRemove || canonical in toRemove) {
        toRemove.add(key)
        toRemove.add(canonical)
      }
    }

    if (toRemove.isEmpty()) {
      return
    }

    for (path in toRemove) {
      canonicalPathCache.remove(path)
      attributeCache.remove(path)
    }

    synchronized(jarClassPathCache) {
      for (path in toRemove) {
        jarClassPathCache.remove(path)
      }
    }
  }

  /**
   * Caches information about the given [Path].
   */
  @JvmOverloads
  fun cache(file: Path, cacheJarClasspath: Boolean = true) {

    if (System.getProperty(TEST_PROP_ENABLED_ON_JVM, null) != "true") {
      if (VMUtils.isJvm()) {
        return
      }
    }

    try {
      if (attributeCache[file]?.isPresent == false) {
        invalidate(file)
      }

      // Cache canonical path
      val canonical = getCanonicalFile(file)
      if (attributeCache[canonical]?.isPresent == false) {
        invalidate(canonical)
      }

      // Cache attributes
      getAttributes(canonical)

      // Cache jar classpath if requested
      if (cacheJarClasspath) {
        getJarClassPath(canonical)
      }
    } catch (err: Throwable) {
      log.warn("Failed to cache jar file: {}", file, err)
    }
  }
}