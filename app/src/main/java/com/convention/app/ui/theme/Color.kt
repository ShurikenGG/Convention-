package com.convention.app.ui.theme

import androidx.compose.ui.graphics.Color

// ArtCraft-Launcher-inspired palette: near-black navy, hairline borders,
// monochrome surfaces — colour lives only in icons, chips and status tags.
val ConvBlack = Color(0xFF05070D)
val ConvSurface = Color(0xFF0A0E18)
val ConvSurfaceRaised = Color(0xFF0D121F)
val ConvSurfaceCard = Color(0xFF0B101C)
val ConvStroke = Color(0xFF232B40)
val ConvStrokeSoft = Color(0xFF1A2133)

val ConvOnSurface = Color(0xFFFFFFFF)
val ConvMuted = Color(0xFF8A94A9)
val ConvMutedDim = Color(0xFF5C667D)

val ConvBlue = Color(0xFF5B8CFF)
val ConvOrange = Color(0xFFFF8A3D)
val ConvPurple = Color(0xFF9B7BFF)
val ConvGreen = Color(0xFF2ECC8F)
val ConvAmber = Color(0xFFFFC24B)
val ConvPink = Color(0xFFFF6B9D)
val ConvTeal = Color(0xFF2DD4BF)
val ConvRed = Color(0xFFFF5C6C)

/** Accent colour cycled per list index, like the numbered ArtCraft cards. */
val ConvAccents = listOf(
    ConvBlue, ConvOrange, ConvPurple, ConvGreen,
    ConvAmber, ConvPink, ConvTeal, ConvRed
)

fun accentForIndex(index: Int): Color = ConvAccents[((index % ConvAccents.size) + ConvAccents.size) % ConvAccents.size]
