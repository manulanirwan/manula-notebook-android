package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// =========================================================================
// Manula Notebook - Premium Research Design System Palette
// Optimized for OLED Dark & Clean Crisp Light mode (Vivo Y93 / Android 8.1 API 27)
// =========================================================================

// Primary Accents (Refined Indigo & Electric Cyan)
val IndigoPrimary = Color(0xFF4F6BFF)
val IndigoPrimaryVariant = Color(0xFF3851E0)
val IndigoPrimaryLight = Color(0xFFE8ECFF)
val IndigoPrimaryDark = Color(0xFF2C3E9E)

val CyanAccent = Color(0xFF0EA5E9)
val CyanAccentVariant = Color(0xFF0284C7)
val CyanAccentLight = Color(0xFFE0F2FE)
val CyanAccentDark = Color(0xFF0369A1)

val VioletSecondary = Color(0xFF8B5CF6)
val VioletSecondaryLight = Color(0xFFEDE9FE)
val VioletSecondaryDark = Color(0xFF5B21B6)

// Dark Theme Surfaces (Deep Obsidian & Slate Layers)
val DarkBackground = Color(0xFF0B0F17)       // Deepest canvas
val DarkSurface = Color(0xFF131B26)          // Primary card surface
val DarkSurfaceElevated = Color(0xFF1B2433)  // Modal & elevated surface
val DarkSurfaceHighlight = Color(0xFF243044) // Active / hover / item select
val DarkBorder = Color(0xFF222F42)           // Subtle card border
val DarkBorderSubtle = Color(0xFF192230)     // Hairline divider

val DarkTextPrimary = Color(0xFFF1F5F9)      // High-contrast readable white
val DarkTextSecondary = Color(0xFF94A3B8)    // Readable body & caption
val DarkTextMuted = Color(0xFF64748B)        // Footnotes, timestamps

// Light Theme Surfaces (Soft Pure Ivory & Crisp Slate)
val LightBackground = Color(0xFFF8FAFC)      // Soft clean canvas
val LightSurface = Color(0xFFFFFFFF)         // Pure crisp card surface
val LightSurfaceElevated = Color(0xFFF1F5F9) // Modal & elevated surface
val LightSurfaceHighlight = Color(0xFFE2E8F0)// Active / select surface
val LightBorder = Color(0xFFE2E8F0)          // Subtle card border
val LightBorderSubtle = Color(0xFFF1F5F9)    // Hairline divider

val LightTextPrimary = Color(0xFF0F172A)     // Deep slate display text
val LightTextSecondary = Color(0xFF475569)   // High-readability body text
val LightTextMuted = Color(0xFF94A3B8)       // Timestamps & subtle captions

// Status & Semantic Colors (Restrained, Research-Appropriate)
val StatusReady = Color(0xFF10B981)          // Emerald Green
val StatusReadyContainerDark = Color(0xFF064E3B)
val StatusReadyContainerLight = Color(0xFFD1FAE5)

val StatusProcessing = Color(0xFFF59E0B)     // Amber
val StatusProcessingContainerDark = Color(0xFF78350F)
val StatusProcessingContainerLight = Color(0xFFFEF3C7)

val StatusFailed = Color(0xFFEF4444)         // Crimson Red
val StatusFailedContainerDark = Color(0xFF7F1D1D)
val StatusFailedContainerLight = Color(0xFFFEE2E2)

val StatusInfo = Color(0xFF3B82F6)           // Blue
val StatusInfoContainerDark = Color(0xFF1E3A8A)
val StatusInfoContainerLight = Color(0xFFDBEAFE)

// Backward compatibility aliases
val SuccessGreen = StatusReady
val WarningAmber = StatusProcessing
val ErrorRed = StatusFailed
val SapphirePrimary = IndigoPrimary
val NavySurface = DarkSurface
val SlateBackground = DarkBackground
