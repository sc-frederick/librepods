#!/usr/bin/env python3
"""Generate AirPodsGlyphs.kt from glyphs.json. Usage: gen_kotlin.py <glyphs.json> <out.kt>"""
import json, sys
src, out = sys.argv[1], sys.argv[2]
d = json.load(open(src))
models = d.pop("models")
def q(s): return '"' + s.replace('\\', '\\\\').replace('"', '\\"') + '"'
lines = []
for gid, g in d.items():
    vb = [float(x) for x in g["viewBox"].split()]
    L = g["layers"]
    lines.append(f'    "{gid}" to AirPodsGlyph({vb[2]}f, {vb[3]}f, body = {q(L.get("body",""))}, tip = {q(L.get("tip",""))}, cut = {q(L.get("cut",""))}, led = {q(L.get("led",""))}),')
mlines = []
for m, parts in models.items():
    args = ", ".join(f'{k} = "{v}"' for k, v in parts.items())
    mlines.append(f'    AirPodsModel.{m} to AirPodsGlyphSet({args}),')
kt = f'''/*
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

data class AirPodsGlyphSet(
    val left: String? = null,
    val right: String? = null,
    val case: String? = null,
    val headset: String? = null,
)

val AirPodsGlyphs: Map<String, AirPodsGlyph> = mapOf(
{chr(10).join(lines)}
)

private val AirPodsGlyphSets: Map<AirPodsModel, AirPodsGlyphSet> = mapOf(
{chr(10).join(mlines)}
)

/** The glyphs for a model; unknown models fall back to AirPods Pro 2. */
fun airPodsGlyphSet(model: AirPodsModel): AirPodsGlyphSet =
    AirPodsGlyphSets[model] ?: AirPodsGlyphSets.getValue(AirPodsModel.AIRPODS_PRO_2_USBC)
'''
open(out, "w").write(kt)
print("glyphs", len(d), "models", len(models))
