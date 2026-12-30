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

package com.itsaky.androidide.plugins.tasks

import org.gradle.api.DefaultTask
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.provider.Property
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.OutputDirectory
import org.gradle.api.tasks.TaskAction

/**
 * Generates the Gradle init script for AndroidIDE.
 */
abstract class GenerateInitScriptTask : DefaultTask() {

  @get:Input
  abstract val downloadVersion: Property<String>

  @get:Input
  abstract val mavenGroupId: Property<String>

  @get:OutputDirectory
  abstract val outputDir: DirectoryProperty

  @TaskAction
  fun generate() {

    val outFile = this.outputDir.file("data/common/androidide.init.gradle")
      .also {
        it.get().asFile.parentFile.mkdirs()
      }

    outFile.get().asFile.bufferedWriter().use {

      it.write(
        """
      initscript {
          repositories {
              mavenCentral()
              google()
          }

          dependencies {
              classpath('${mavenGroupId.get()}:gradle-plugin:${downloadVersion.get()}') {
                  setChanging(false)
              }
          }
      }
      
      apply plugin: com.itsaky.androidide.gradle.AndroidIDEInitScriptPlugin

      // DexStudio: fall back to debug signingConfig for unsigned Android application build types
      // (e.g. release without a custom keystore) so built APKs can be installed directly on device.
      // Pass -Pdexstudio.autoSignUnsigned=false to disable this behavior.
      gradle.allprojects { proj ->
          proj.plugins.withId('com.android.application') {
              if (proj.findProperty('dexstudio.autoSignUnsigned')?.toString() == 'false') {
                  return
              }
              try {
                  def androidComponents = proj.extensions.findByName('androidComponents')
                  if (androidComponents == null) {
                      return
                  }
                  def configureSigning = { extension ->
                      try {
                          def debugSigning = extension.signingConfigs.findByName('debug')
                          if (debugSigning == null) {
                              return
                          }
                          def hasDefaultOrFlavorSigning = extension.defaultConfig.signingConfig != null ||
                              extension.productFlavors.any { it.signingConfig != null }
                          if (hasDefaultOrFlavorSigning) {
                              return
                          }
                          extension.buildTypes.each { buildType ->
                              if (buildType.signingConfig == null) {
                                  buildType.signingConfig = debugSigning
                              }
                          }
                      } catch (Throwable t) {
                          proj.logger.warn('DexStudio: failed to apply fallback signingConfig for ' + proj.path, t)
                      }
                  } as org.gradle.api.Action
                  try {
                      androidComponents.finalizeDsl(configureSigning)
                  } catch (MissingMethodException ignored) {
                      androidComponents.finalizeDSl(configureSigning)
                  }
              } catch (Throwable t) {
                  proj.logger.warn('DexStudio: failed to register fallback signingConfig hook for ' + proj.path, t)
              }
          }
      }
    """
          .trimIndent()
      )
    }
  }

}