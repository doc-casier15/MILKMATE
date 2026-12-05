package com.milkmate.app.ui.theme

import androidx.compose.ui.graphics.Color

/**
 * MilkMate premium fintech palette.
 *
 * The palette deliberately separates *brand* tokens (used for surfaces and
 * gradients) from *semantic* tokens (success / warning / danger) so that the
 * dark and light themes stay consistent while the semantic meaning never
 * changes.
 */

// ---- Dark theme (primary design target) ----
val Background = Color(0xFF080B12)
val PrimarySurface = Color(0xFF121824)
val ElevatedSurface = Color(0xFF1A2230)
val PrimaryText = Color(0xFFFFFFFF)
val SecondaryText = Color(0xFF94A3B8)

// ---- Semantic ----
val Success = Color(0xFF22C55E)
val Warning = Color(0xFFF59E0B)
val Danger = Color(0xFFEF4444)

// ---- Accents ----
val AccentBlue = Color(0xFF3B82F6)
val AccentIndigo = Color(0xFF6366F1)
val AccentViolet = Color(0xFF8B5CF6)
val AccentCyan = Color(0xFF22D3EE)
val AccentTeal = Color(0xFF14B8A6)

// ---- Support ----
val OutlineDark = Color(0xFF232E42)
val OutlineLight = Color(0xFFDCE3ED)

// ---- Light theme ----
val LightBackground = Color(0xFFF4F6FB)
val LightPrimarySurface = Color(0xFFFFFFFF)
val LightElevatedSurface = Color(0xFFEDF1F8)
val LightPrimaryText = Color(0xFF0F172A)
val LightSecondaryText = Color(0xFF64748B)
