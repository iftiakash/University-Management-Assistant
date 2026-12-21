package com.qubartech.campusly.core.ui.theme

import androidx.compose.ui.graphics.Color

// ── Stitch Digital Curator (University Student Assistant) ─────────────────────────
val StitchPrimary          = Color(0xFF003358)
val StitchPrimaryContainer = Color(0xFF004A7C)
val StitchSecondary        = Color(0xFF4D6172)
val StitchSecondaryContainer = Color(0xFFCDE2F6)
val StitchTertiary         = Color(0xFF003737)
val StitchTertiaryContainer = Color(0xFF005050)

val StitchBackground       = Color(0xFFF8F9FA)
val StitchSurface          = Color(0xFFF8F9FA)
val StitchSurfaceContainerLow = Color(0xFFF3F4F5)
val StitchSurfaceContainerLowest = Color(0xFFFFFFFF)
val StitchSurfaceContainerHigh = Color(0xFFE7E8E9)

val StitchOutline          = Color(0xFF727780)
val StitchOutlineVariant   = Color(0xFFC1C7D0)

val StitchOnPrimary        = Color(0xFFFFFFFF)
val StitchOnPrimaryContainer = Color(0xFFD0E4FF) // Approximation or contrasting color
val StitchOnSecondary      = Color(0xFFFFFFFF)
val StitchOnSecondaryContainer = Color(0xFF071D2C)
val StitchOnTertiary       = Color(0xFFFFFFFF)
val StitchOnTertiaryContainer = Color(0xFF93F2F2)
val StitchOnSurface        = Color(0xFF191C1D)
val StitchOnSurfaceVariant = Color(0xFF42474F)

// ── Semantic ───────────────────────────────────────────────────────────────
val ErrorRed    = Color(0xFFBA1A1A)
val ErrorRedContainer = Color(0xFFFFDAD6)
val OnErrorRed = Color(0xFFFFFFFF)
val OnErrorRedContainer = Color(0xFF93000A)
val SuccessGreen = Color(0xFF10B981)

// ── Dark Theme specific (if we need fallback for dark mode) ─────────────────
val DarkBase         = Color(0xFF0C0F1A)   // App background
val DarkSurface      = Color(0xFF141828)   // Card surface
val DarkSurfaceSoft  = Color(0xFF1D2236)   // Slightly elevated surface
val DarkSurfaceHigh  = Color(0xFF252B42)   // Higher elevation cards
val DarkText         = Color(0xFFEEF2FF)   // Primary text on dark
val DarkTextMuted    = Color(0xFF9CA3C8)   // Secondary/muted text on dark

// ── Legacy Aliases (backward compat for screens not yet migrated) ─────────
val BrandIndigo       = StitchPrimary
val BrandIndigoLight  = StitchSurfaceContainerLowest
val BrandIndigoDark   = Color(0xFF9CCAFF)
val BrandViolet       = StitchSecondary
val BrandVioletLight  = StitchSecondaryContainer
val BrandVioletDark   = Color(0xFFB4C9DD)
val AccentEmerald     = SuccessGreen
val AccentAmber       = Color(0xFFF59E0B)

val Neutral00 = Color(0xFFFFFFFF)
val Neutral05 = StitchBackground
val Neutral10 = StitchSurfaceContainerLow
val Neutral20 = StitchSurfaceContainerHigh
val Neutral40 = StitchOutlineVariant
val Neutral60 = StitchOnSurfaceVariant
val Neutral80 = Color(0xFF2E3A4E)
val Neutral90 = StitchOnSurface

// ── Legacy Stitch names ───────────────────────────────────────────────────
val StitchNavy       = StitchPrimary
val StitchTeal       = StitchTertiary
val StitchSurfaceLow = StitchSurfaceContainerLow
val StitchSurfaceLowest = StitchSurfaceContainerLowest
