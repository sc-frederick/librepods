/*
    LibrePods - AirPods liberated from Apple’s ecosystem
    Copyright (C) 2025 LibrePods contributors

    This program is free software: you can redistribute it and/or modify
    it under the terms of the GNU General Public License as published by
    the Free Software Foundation, either version 3 of the License, or
    any later version.

    This program is distributed in the hope that it will be useful,
    but WITHOUT ANY WARRANTY; without even the implied warranty of
    MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
    GNU General Public License for more details.

    You should have received a copy of the GNU General Public License
    along with this program.  If not, see <https://www.gnu.org/licenses/>.
*/

// Generated from glyphs.json (traced from the product renders in res-apple).
// Regenerate with gen_kotlin.py rather than editing by hand.

package me.kavishdevar.librepods.presentation.icons

import me.kavishdevar.librepods.core.devices.AirPodsModel

/** One filled silhouette, drawn in layers: tip (lighter), body, cut (background color), led. */
data class AirPodsGlyph(
    val width: Float,
    val height: Float,
    val body: String,
    val tip: String,
    val cut: String,
    val led: String,
)

/**
 * Glyph ids for one model. [pair] is both buds as one drawing for the combined
 * ring; the *Small ids are simplified variants for 20 to 28 dp. Any of them can
 * be missing: callers fall back to [left] and [right] side by side, or to the
 * full-size glyph.
 */
data class AirPodsGlyphSet(
    val left: String? = null,
    val right: String? = null,
    val case: String? = null,
    val headset: String? = null,
    val pair: String? = null,
    val leftSmall: String? = null,
    val rightSmall: String? = null,
    val caseSmall: String? = null,
    val headsetSmall: String? = null,
)

val AirPodsGlyphs: Map<String, AirPodsGlyph> = mapOf(
    "AIRPODS_1_LEFT" to AirPodsGlyph(48.0f, 64.0f, body = "M 23 3 C 18.8 3 15.1 5.5 12.2 8.1 C 11.1 9.1 10.8 10.4 10.8 12 V 17.7 C 10.8 19.1 11.4 20.2 12.6 21.2 C 16 24.2 19.3 25.9 23.1 25.9 C 25.2 25.9 27 25.2 28 23.6 V 57.8 C 28 60 29.5 61.1 32.8 61.1 C 36 61.1 37.3 60 37.3 57.8 V 28.8 C 37.3 20.3 35.5 11.2 30.1 6 C 28.1 4.1 25.8 3 23 3 Z", tip = "", cut = "M 16.150000000000002 14.7 A 1.65 1.65 0 1 0 19.45 14.7 A 1.65 1.65 0 1 0 16.150000000000002 14.7 Z M 27 6.3 C 27.7 5.9 28.7 6.2 29.4 6.9 L 31.1 8.9 C 31.8 9.8 31.5 10.6 30.8 10.5 C 29.5 10.4 28.3 9.1 27.5 8.2 C 26.7 7.3 26.5 6.6 27 6.3 Z", led = ""),
    "AIRPODS_1_RIGHT" to AirPodsGlyph(48.0f, 64.0f, body = "M 25 3 C 29.2 3 32.9 5.5 35.8 8.1 C 36.9 9.1 37.2 10.4 37.2 12 V 17.7 C 37.2 19.1 36.6 20.2 35.4 21.2 C 32 24.2 28.7 25.9 24.9 25.9 C 22.8 25.9 21 25.2 20 23.6 V 57.8 C 20 60 18.5 61.1 15.2 61.1 C 12 61.1 10.7 60 10.7 57.8 V 28.8 C 10.7 20.3 12.5 11.2 17.9 6 C 19.9 4.1 22.2 3 25 3 Z", tip = "", cut = "M 31.85 14.7 A 1.65 1.65 0 1 1 28.55 14.7 A 1.65 1.65 0 1 1 31.85 14.7 Z M 21 6.3 C 20.3 5.9 19.3 6.2 18.6 6.9 L 16.9 8.9 C 16.2 9.8 16.5 10.6 17.2 10.5 C 18.5 10.4 19.7 9.1 20.5 8.2 C 21.3 7.3 21.5 6.6 21 6.3 Z", led = ""),
    "AIRPODS_3_LEFT" to AirPodsGlyph(48.0f, 64.0f, body = "M 20.4 3 C 28 3 36.7 9.4 40.2 15.6 C 44.2 22.7 40.6 30.6 34.8 34.2 C 31.2 36.5 26.6 36.9 22.1 35.9 V 57.9 C 22.1 60 20.1 61 16.5 61 C 12.8 61 10.9 59.8 10.9 57.7 V 27.1 C 8.4 23.8 6.5 19.9 6.5 16 C 6.5 8.5 12.1 3 20.4 3 Z", tip = "", cut = "M 13 9.9 C 14.4 8 16.7 7.7 18.5 9 L 22 11.7 C 24.1 13.2 24.4 15.5 23 17.2 C 21.6 18.9 19.5 19 17.6 17.6 L 14.1 15 C 12.1 13.6 11.8 11.6 13 9.9 Z M 38.8 20 C 40.6 20.8 40 24.4 38.1 27.7 C 36.2 31.1 33.6 33 32 32 C 30.4 31 31.2 27.6 33 24.4 C 35 21.1 37.3 19.2 38.8 20 Z", led = ""),
    "AIRPODS_3_RIGHT" to AirPodsGlyph(48.0f, 64.0f, body = "M 27.6 3 C 20 3 11.3 9.4 7.8 15.6 C 3.8 22.7 7.4 30.6 13.2 34.2 C 16.8 36.5 21.4 36.9 25.9 35.9 V 57.9 C 25.9 60 27.9 61 31.5 61 C 35.2 61 37.1 59.8 37.1 57.7 V 27.1 C 39.6 23.8 41.5 19.9 41.5 16 C 41.5 8.5 35.9 3 27.6 3 Z", tip = "", cut = "M 35 9.9 C 33.6 8 31.3 7.7 29.5 9 L 26 11.7 C 23.9 13.2 23.6 15.5 25 17.2 C 26.4 18.9 28.5 19 30.4 17.6 L 33.9 15 C 35.9 13.6 36.2 11.6 35 9.9 Z M 9.2 20 C 7.4 20.8 8 24.4 9.9 27.7 C 11.8 31.1 14.4 33 16 32 C 17.6 31 16.8 27.6 15 24.4 C 13 21.1 10.7 19.2 9.2 20 Z", led = ""),
    "AIRPODS_4_LEFT" to AirPodsGlyph(48.0f, 64.0f, body = "M 21 3 C 26.7 3 32.2 6.8 36.6 10.7 C 41.1 14.7 42.8 19.2 41.3 24.8 C 39.8 31.4 34.8 36.3 28.3 36.6 C 27.5 36.7 26.5 36.6 25.8 36.5 V 56.4 C 25.8 59.3 23.1 61 19.4 61 C 15.6 61 12.8 59.4 12.8 56.5 V 29.1 C 8.8 26 6.4 21.9 6.4 17.4 C 6.4 9.5 12.4 3 21 3 Z", tip = "", cut = "M 10.9 11 C 11.5 7.9 16.5 4.1 20.5 3.7 C 21.7 3.6 22.4 3.9 22.4 4.5 C 22.4 5.1 21.6 5.6 20.5 5.9 C 17 6.7 14.6 8.4 12.3 10.8 C 11.6 11.5 11 11.6 10.9 11 Z M 20.6 16.8 C 21.3 15.8 22.6 15.7 23.6 16.4 L 25.4 17.8 C 26.5 18.7 26.6 19.9 25.8 20.9 C 25.1 21.8 23.9 21.8 22.9 21.1 L 21.1 19.7 C 20.1 18.9 19.9 17.7 20.6 16.8 Z M 38.4 18.1 C 40.3 18.6 39.5 22.6 38.3 26.3 C 37.1 29.6 35.2 32.3 33.6 31.7 C 32.1 31.2 32.7 27.6 33.9 24 C 35.2 20.3 37 17.7 38.4 18.1 Z", led = ""),
    "AIRPODS_4_RIGHT" to AirPodsGlyph(48.0f, 64.0f, body = "M 27 3 C 21.3 3 15.8 6.8 11.4 10.7 C 6.9 14.7 5.2 19.2 6.7 24.8 C 8.2 31.4 13.2 36.3 19.7 36.6 C 20.5 36.7 21.5 36.6 22.2 36.5 V 56.4 C 22.2 59.3 24.9 61 28.6 61 C 32.4 61 35.2 59.4 35.2 56.5 V 29.1 C 39.2 26 41.6 21.9 41.6 17.4 C 41.6 9.5 35.6 3 27 3 Z", tip = "", cut = "M 37.1 11 C 36.5 7.9 31.5 4.1 27.5 3.7 C 26.3 3.6 25.6 3.9 25.6 4.5 C 25.6 5.1 26.4 5.6 27.5 5.9 C 31 6.7 33.4 8.4 35.7 10.8 C 36.4 11.5 37 11.6 37.1 11 Z M 27.4 16.8 C 26.7 15.8 25.4 15.7 24.4 16.4 L 22.6 17.8 C 21.5 18.7 21.4 19.9 22.2 20.9 C 22.9 21.8 24.1 21.8 25.1 21.1 L 26.9 19.7 C 27.9 18.9 28.1 17.7 27.4 16.8 Z M 9.6 18.1 C 7.7 18.6 8.5 22.6 9.7 26.3 C 10.9 29.6 12.8 32.3 14.4 31.7 C 15.9 31.2 15.3 27.6 14.1 24 C 12.8 20.3 11 17.7 9.6 18.1 Z", led = ""),
    "AIRPODS_PRO_1_LEFT" to AirPodsGlyph(48.0f, 64.0f, body = "M 31.8 3 C 39.8 3 45.2 9.5 45 17.9 C 44.9 24.2 40.8 28.8 35.1 32.1 V 57.8 C 35.1 60 33.1 61 29.6 61 C 26.1 61 24.1 60 24.1 57.8 V 35.7 C 19.8 35.8 15.4 33.2 12.5 28.2 C 9.4 23 9.9 18.8 12.5 15.6 C 16.6 9.1 23.7 3 31.8 3 Z", tip = "M 14 15.5 C 9.4 15.4 5 18.6 3.8 23.3 C 2 29.3 5.4 35.5 10.8 37.5 C 15.5 39.2 20.8 37.4 23.7 34.5 L 20.2 19.8 Z", cut = "M 29.6 14.2 C 31.4 14 33 15.2 33.2 17 L 33.8 24.5 C 34 26.5 32.8 28 31 28.1 C 29.2 28.3 27.8 27 27.6 25.1 L 27 17.7 C 26.8 15.9 27.8 14.5 29.6 14.2 Z M 32.0 39 H 32.0 A 0.9 0.9 0 0 1 32.9 39.9 V 50.1 A 0.9 0.9 0 0 1 32.0 51 H 32.0 A 0.9 0.9 0 0 1 31.1 50.1 V 39.9 A 0.9 0.9 0 0 1 32.0 39 Z", led = ""),
    "AIRPODS_PRO_1_RIGHT" to AirPodsGlyph(48.0f, 64.0f, body = "M 16.2 3 C 8.2 3 2.8 9.5 3 17.9 C 3.1 24.2 7.2 28.8 12.9 32.1 V 57.8 C 12.9 60 14.9 61 18.4 61 C 21.9 61 23.9 60 23.9 57.8 V 35.7 C 28.2 35.8 32.6 33.2 35.5 28.2 C 38.6 23 38.1 18.8 35.5 15.6 C 31.4 9.1 24.3 3 16.2 3 Z", tip = "M 34 15.5 C 38.6 15.4 43 18.6 44.2 23.3 C 46 29.3 42.6 35.5 37.2 37.5 C 32.5 39.2 27.2 37.4 24.3 34.5 L 27.8 19.8 Z", cut = "M 18.4 14.2 C 16.6 14 15 15.2 14.8 17 L 14.2 24.5 C 14 26.5 15.2 28 17 28.1 C 18.8 28.3 20.2 27 20.4 25.1 L 21 17.7 C 21.2 15.9 20.2 14.5 18.4 14.2 Z M 16 39 H 16 A 0.9 0.9 0 0 0 15.1 39.9 V 50.1 A 0.9 0.9 0 0 0 16 51 H 16 A 0.9 0.9 0 0 0 16.9 50.1 V 39.9 A 0.9 0.9 0 0 0 16 39 Z", led = ""),
    "AIRPODS_PRO_2_LEFT" to AirPodsGlyph(48.0f, 64.0f, body = "M 28 4 C 37.4 4 43 10.6 43 18.5 c 0 3.7 -1.3 6.8 -3.3 9.2 V 55.5 a 5.75 5.75 0 0 1 -11.5 0 V 34.8 c -1 0.15 -2 0.2 -3 0.2 -8.8 0 -15.2 -6.2 -15.2 -15.2 C 10 10.5 17.5 4 28 4 Z", tip = "M 17 15.5 c -5.5 -2.6 -11.6 1 -13 7.6 -1.3 6.3 1.6 12.6 6.4 13.6 4.6 1 8.8 -2.2 11 -6.7 z", cut = "M 36.7 11.9 c -1.7 -2.7 -4.5 -4.5 -7.9 -5.1 -0.9 -0.16 -1.7 0.45 -1.8 1.3 -0.1 0.8 0.4 1.5 1.2 1.7 2.5 0.55 4.5 1.9 5.8 3.9 0.45 0.7 1.4 0.9 2.1 0.5 0.8 -0.5 1.05 -1.5 0.6 -2.3 Z M 36.45 37 H 36.45 A 0.85 0.85 0 0 0 35.6 37.85 V 49.15 A 0.85 0.85 0 0 0 36.45 50 H 36.45 A 0.85 0.85 0 0 0 37.3 49.15 V 37.85 A 0.85 0.85 0 0 0 36.45 37 Z", led = ""),
    "AIRPODS_PRO_2_RIGHT" to AirPodsGlyph(48.0f, 64.0f, body = "M20 4C10.6 4 5 10.6 5 18.5c0 3.7 1.3 6.8 3.3 9.2V55.5a5.75 5.75 0 0 0 11.5 0V34.8c1 .15 2 .2 3 .2 8.8 0 15.2-6.2 15.2-15.2C38 10.5 30.5 4 20 4Z", tip = "M31 15.5c5.5-2.6 11.6 1 13 7.6 1.3 6.3-1.6 12.6-6.4 13.6-4.6 1-8.8-2.2-11-6.7z", cut = "M11.3 11.9c1.7-2.7 4.5-4.5 7.9-5.1.9-.16 1.7.45 1.8 1.3.1.8-.4 1.5-1.2 1.7-2.5.55-4.5 1.9-5.8 3.9-.45.7-1.4.9-2.1.5-.8-.5-1.05-1.5-.6-2.3Z M 11.549999999999999 37 H 11.549999999999999 A 0.85 0.85 0 0 1 12.399999999999999 37.85 V 49.15 A 0.85 0.85 0 0 1 11.549999999999999 50 H 11.549999999999999 A 0.85 0.85 0 0 1 10.7 49.15 V 37.85 A 0.85 0.85 0 0 1 11.549999999999999 37 Z", led = ""),
    "AIRPODS_PRO_3_LEFT" to AirPodsGlyph(48.0f, 64.0f, body = "M 18.8 3 C 24.4 3 29.9 6.1 34.9 12.3 C 30.2 10.8 25.4 13.1 22.6 17.6 C 19 23.3 19.2 30.6 25.1 34.3 L 26.9 35 V 57 C 26.9 59.8 25 61 20.9 61 C 16.9 61 14.8 59.6 14.8 57 V 30.9 C 9.3 27.3 5.5 22 5.5 16.3 C 5.5 8.3 11.1 3 18.8 3 Z", tip = "M 34.6 11.8 C 39.6 12.8 42.8 16.6 42.6 22 C 42.4 28.8 37.7 35.2 31 35.6 C 25.5 36 20.8 32.9 20.1 27.3 C 19.5 22.3 21.6 17.1 25.6 13.8 C 28.1 11.8 31.3 11.1 34.6 11.8 Z", cut = "M 11.8 9.8 C 12.6 8.6 13.9 8.6 15.1 9.3 L 17 10.5 C 18.2 11.3 18.4 12.7 17.6 13.8 C 16.9 14.9 15.5 15.1 14.3 14.4 L 12.5 13.2 C 11.2 12.4 11 11 11.8 9.8 Z M 35.4 20.2 C 37.1 21.1 36.6 23.4 35.5 25.4 C 34.3 27.4 32.5 28.8 31 28 C 29.5 27.1 29.9 24.9 31 22.8 C 32.2 20.6 34.1 19.4 35.4 20.2 Z M 18.099999999999998 39.3 H 18.1 A 0.9 0.9 0 0 1 19.0 40.199999999999996 V 50.4 A 0.9 0.9 0 0 1 18.1 51.3 H 18.099999999999998 A 0.9 0.9 0 0 1 17.2 50.4 V 40.199999999999996 A 0.9 0.9 0 0 1 18.099999999999998 39.3 Z", led = ""),
    "AIRPODS_PRO_3_RIGHT" to AirPodsGlyph(48.0f, 64.0f, body = "M 29.2 3 C 23.6 3 18.1 6.1 13.1 12.3 C 17.8 10.8 22.6 13.1 25.4 17.6 C 29 23.3 28.8 30.6 22.9 34.3 L 21.1 35 V 57 C 21.1 59.8 23 61 27.1 61 C 31.1 61 33.2 59.6 33.2 57 V 30.9 C 38.7 27.3 42.5 22 42.5 16.3 C 42.5 8.3 36.9 3 29.2 3 Z", tip = "M 13.4 11.8 C 8.4 12.8 5.2 16.6 5.4 22 C 5.6 28.8 10.3 35.2 17 35.6 C 22.5 36 27.2 32.9 27.9 27.3 C 28.5 22.3 26.4 17.1 22.4 13.8 C 19.9 11.8 16.7 11.1 13.4 11.8 Z", cut = "M 36.2 9.8 C 35.4 8.6 34.1 8.6 32.9 9.3 L 31 10.5 C 29.8 11.3 29.6 12.7 30.4 13.8 C 31.1 14.9 32.5 15.1 33.7 14.4 L 35.5 13.2 C 36.8 12.4 37 11 36.2 9.8 Z M 12.6 20.2 C 10.9 21.1 11.4 23.4 12.5 25.4 C 13.7 27.4 15.5 28.8 17 28 C 18.5 27.1 18.1 24.9 17 22.8 C 15.8 20.6 13.9 19.4 12.6 20.2 Z M 29.9 39.3 H 29.9 A 0.9 0.9 0 0 0 29 40.2 V 50.4 A 0.9 0.9 0 0 0 29.9 51.3 H 29.9 A 0.9 0.9 0 0 0 30.8 50.4 V 40.2 A 0.9 0.9 0 0 0 29.9 39.3 Z", led = ""),
    "AIRPODS_1_CASE" to AirPodsGlyph(64.0f, 50.0f, body = "M 24.8 4 H 39.2 C 46.7 4 49.25 8.5 49.25 15.2 V 34.8 C 49.25 42.8 46.3 46 39.4 46 H 24.6 C 17.7 46 14.75 42.8 14.75 34.8 V 15.2 C 14.75 8.5 17.3 4 24.8 4 Z", tip = "", cut = "M 14.75 13.8 H 49.25 V 15.4 H 14.75 Z", led = ""),
    "AIRPODS_2_CASE" to AirPodsGlyph(64.0f, 50.0f, body = "M 24.8 4 H 39.2 C 46.7 4 49.25 8.5 49.25 15.2 V 34.8 C 49.25 42.8 46.3 46 39.4 46 H 24.6 C 17.7 46 14.75 42.8 14.75 34.8 V 15.2 C 14.75 8.5 17.3 4 24.8 4 Z", tip = "", cut = "M 14.75 13.8 H 49.25 V 15.4 H 14.75 Z", led = "M 30.35 20.1 A 1.65 1.65 0 1 0 33.65 20.1 A 1.65 1.65 0 1 0 30.35 20.1 Z"),
    "AIRPODS_3_CASE" to AirPodsGlyph(64.0f, 50.0f, body = "M 22.2 4 H 41.8 C 51.5 4 56.5 9 56.5 18.2 V 31.7 C 56.5 41 51.5 46 41.8 46 H 22.2 C 12.5 46 7.5 41 7.5 31.7 V 18.2 C 7.5 9 12.5 4 22.2 4 Z", tip = "", cut = "M 7.55 16.3 H 56.45 V 17.9 H 7.55 Z", led = "M 30.1 25 A 1.9 1.9 0 1 0 33.9 25 A 1.9 1.9 0 1 0 30.1 25 Z"),
    "AIRPODS_4_CASE" to AirPodsGlyph(64.0f, 50.0f, body = "M 24.3 4 H 39.7 C 49.6 4 54.6 9.1 54.6 18.5 V 31.5 C 54.6 41.2 49.5 46 39.7 46 H 24.3 C 14.5 46 9.4 41.2 9.4 31.5 V 18.5 C 9.4 9.1 14.4 4 24.3 4 Z", tip = "", cut = "M 9.45 16 H 54.55 V 17.6 H 9.45 Z", led = "M 30.35 21.9 A 1.65 1.65 0 1 0 33.65 21.9 A 1.65 1.65 0 1 0 30.35 21.9 Z"),
    "AIRPODS_PRO_2_CASE" to AirPodsGlyph(64.0f, 50.0f, body = "M 18 4 H 46 A 15 15 0 0 1 61 19 V 31 A 15 15 0 0 1 46 46 H 18 A 15 15 0 0 1 3 31 V 19 A 15 15 0 0 1 18 4 Z", tip = "", cut = "M 3 16.7 H 61 V 18.3 H 3 Z", led = "M 29.8 25 A 2.2 2.2 0 1 0 34.2 25 A 2.2 2.2 0 1 0 29.8 25 Z"),
    "AIRPODS_PRO_3_CASE" to AirPodsGlyph(64.0f, 50.0f, body = "M 19.3 4 H 44.7 C 54.1 4 59.7 8.6 59.7 18.5 V 31.4 C 59.7 41.1 54.6 46 45 46 H 19 C 9.4 46 4.3 41.1 4.3 31.4 V 18.5 C 4.3 8.6 9.9 4 19.3 4 Z", tip = "", cut = "M 4.4 16.35 H 19.3 Q 20.2 16.35 20.9 15.75 Q 21.5 15.2 22.8 15.2 H 41.2 Q 42.5 15.2 43.1 15.75 Q 43.8 16.35 44.7 16.35 H 59.6 V 17.95 H 4.4 Z", led = "M 30.15 23 A 1.85 1.85 0 1 0 33.85 23 A 1.85 1.85 0 1 0 30.15 23 Z"),
    "AIRPODS_MAX_HEADSET" to AirPodsGlyph(64.0f, 64.0f, body = "M 32 3 C 17.8 3 6 15 6.3 30.6 L 7.5 30.6 V 35.5 H 9.6 V 30.6 H 10.3 C 10.5 24.2 11.9 19 14.7 15.4 C 18.5 9.3 24.7 5.5 32 5.5 C 39.3 5.5 45.5 9.3 49.3 15.4 C 52.1 19 53.5 24.2 53.7 30.6 H 54.4 V 35.5 H 56.5 V 30.6 H 57.7 C 58 15 46.2 3 32 3 Z M 8.1 34.2 C 9.6 33.1 11.6 33.6 12.7 35.7 L 23.9 57.2 C 24.7 58.9 23.2 60.8 21.3 61 C 19.5 61.2 17.9 59.7 16.7 57.9 C 13.5 53.4 8.6 43.5 7.5 39.7 C 6.8 37.1 6.9 35.2 8.1 34.2 Z M 55.9 34.2 C 54.4 33.1 52.4 33.6 51.3 35.7 L 40.1 57.2 C 39.3 58.9 40.8 60.8 42.7 61 C 44.5 61.2 46.1 59.7 47.3 57.9 C 50.5 53.4 55.4 43.5 56.5 39.7 C 57.2 37.1 57.1 35.2 55.9 34.2 Z", tip = "M 12.8 17.2 C 16.1 9.5 23.7 4.6 32 4.6 C 40.3 4.6 47.9 9.5 51.2 17.2 C 45.5 12.4 39.3 9.5 32 9.5 C 24.7 9.5 18.5 12.4 12.8 17.2 Z M 13.7 31.9 C 16.1 30.5 18 31.7 19.1 33.7 L 28.8 52.2 C 30.2 55 29.6 56.9 27.4 58 C 25 59.3 23.2 58.5 21.8 56 L 12.3 37.3 C 11.1 35.1 11.7 33.1 13.7 31.9 Z M 50.3 31.9 C 47.9 30.5 46 31.7 44.9 33.7 L 35.2 52.2 C 33.8 55 34.4 56.9 36.6 58 C 39 59.3 40.8 58.5 42.2 56 L 51.7 37.3 C 52.9 35.1 52.3 33.1 50.3 31.9 Z", cut = "", led = ""),
)

private val AirPodsGlyphSets: Map<AirPodsModel, AirPodsGlyphSet> = mapOf(
    AirPodsModel.AIRPODS_1 to AirPodsGlyphSet(left = "AIRPODS_1_LEFT", right = "AIRPODS_1_RIGHT", case = "AIRPODS_1_CASE"),
    AirPodsModel.AIRPODS_2 to AirPodsGlyphSet(left = "AIRPODS_1_LEFT", right = "AIRPODS_1_RIGHT", case = "AIRPODS_2_CASE"),
    AirPodsModel.AIRPODS_3 to AirPodsGlyphSet(left = "AIRPODS_3_LEFT", right = "AIRPODS_3_RIGHT", case = "AIRPODS_3_CASE"),
    AirPodsModel.AIRPODS_4 to AirPodsGlyphSet(left = "AIRPODS_4_LEFT", right = "AIRPODS_4_RIGHT", case = "AIRPODS_4_CASE"),
    AirPodsModel.AIRPODS_4_ANC to AirPodsGlyphSet(left = "AIRPODS_4_LEFT", right = "AIRPODS_4_RIGHT", case = "AIRPODS_4_CASE"),
    AirPodsModel.AIRPODS_5 to AirPodsGlyphSet(left = "AIRPODS_4_LEFT", right = "AIRPODS_4_RIGHT", case = "AIRPODS_4_CASE"),
    AirPodsModel.AIRPODS_5_WCC to AirPodsGlyphSet(left = "AIRPODS_4_LEFT", right = "AIRPODS_4_RIGHT", case = "AIRPODS_4_CASE"),
    AirPodsModel.AIRPODS_PRO_1 to AirPodsGlyphSet(left = "AIRPODS_PRO_1_LEFT", right = "AIRPODS_PRO_1_RIGHT", case = "AIRPODS_PRO_2_CASE"),
    AirPodsModel.AIRPODS_PRO_2_LIGHTNING to AirPodsGlyphSet(left = "AIRPODS_PRO_2_LEFT", right = "AIRPODS_PRO_2_RIGHT", case = "AIRPODS_PRO_2_CASE"),
    AirPodsModel.AIRPODS_PRO_2_USBC to AirPodsGlyphSet(left = "AIRPODS_PRO_2_LEFT", right = "AIRPODS_PRO_2_RIGHT", case = "AIRPODS_PRO_2_CASE"),
    AirPodsModel.AIRPODS_PRO_3 to AirPodsGlyphSet(left = "AIRPODS_PRO_3_LEFT", right = "AIRPODS_PRO_3_RIGHT", case = "AIRPODS_PRO_3_CASE"),
    AirPodsModel.AIRPODS_MAX_LIGHTNING to AirPodsGlyphSet(headset = "AIRPODS_MAX_HEADSET"),
    AirPodsModel.AIRPODS_MAX_USBC to AirPodsGlyphSet(headset = "AIRPODS_MAX_HEADSET"),
    AirPodsModel.AIRPODS_MAX_2 to AirPodsGlyphSet(headset = "AIRPODS_MAX_HEADSET"),
)

/** The glyphs for a model; unknown models fall back to AirPods Pro 2. */
fun airPodsGlyphSet(model: AirPodsModel): AirPodsGlyphSet =
    AirPodsGlyphSets[model] ?: AirPodsGlyphSets.getValue(AirPodsModel.AIRPODS_PRO_2_USBC)
