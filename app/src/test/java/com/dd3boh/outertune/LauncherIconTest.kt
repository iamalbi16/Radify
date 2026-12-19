/*
 * Copyright (C) 2026 InterTune
 *
 * SPDX-License-Identifier: GPL-3.0
 */

package com.dd3boh.outertune

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class LauncherIconTest {
    @Test fun allVariantsUseRadify() {
        for (variant in listOf("main", "debug", "preview")) {
            val res = File("src/$variant/res")
            assertTrue(File(res, "values/app_name.xml").readText().contains(">Radify"))
            for (icon in listOf("ic_launcher", "ic_launcher_round")) {
                val f = File(res, "mipmap-anydpi-v26/$icon.xml")
                if (variant != "main") assertFalse(f.exists()) else {
                    val xml = f.readText()
                    assertTrue("@color/ic_launcher_background" in xml)
                    assertTrue("@drawable/launcher_foreground" in xml)
                    assertTrue("@drawable/launcher_monochrome" in xml)
                }
            }
        }
    }

    @Test fun sizesMatchAndroidDensities() {
        val res = File("src/main/res")
        for ((dpi,size) in mapOf("mdpi" to 48,"hdpi" to 72,"xhdpi" to 96,"xxhdpi" to 144,"xxxhdpi" to 192)) {
            for (name in listOf("ic_launcher", "ic_launcher_round")) {
                square(File(res, "mipmap-$dpi/$name.png"), size)
            }
        }
        for (layer in listOf("foreground", "monochrome")) {
            square(File(res, "drawable-xxxhdpi/launcher_$layer.png"),432)
        }
    }

    private fun square(file: File, size: Int) {
        val img = javax.imageio.ImageIO.read(file)
        assertEquals(size,img.width)
        assertEquals(size,img.height)
    }
}
