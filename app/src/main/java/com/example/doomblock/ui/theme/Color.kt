package com.example.doomblock.ui.theme

import androidx.compose.ui.graphics.Color

// Deep space dark palette
val SpaceBlack      = Color(0xFF080B14)   // deepest background
val NavyDeep        = Color(0xFF0D1120)   // surface / card bg
val NavySurface     = Color(0xFF141827)   // elevated surface
val NavyVariant     = Color(0xFF1C2236)   // surfaceVariant

// Accent – soft indigo/violet
val IndigoPrimary   = Color(0xFF8B7FFF)   // primary actions, selected
val IndigoLight     = Color(0xFFB3AAFF)   // on-primary text, light accent
val IndigoContainer = Color(0xFF2A2650)   // primary container

// Accent – sky blue secondary
val SkyBlue         = Color(0xFF5EC4F0)   // secondary accent
val SkyContainer    = Color(0xFF183045)   // secondary container

// Status colors
val CoralRed        = Color(0xFFFF5C6B)   // error / Instagram danger
val CoralContainer  = Color(0xFF3D1520)   // error container
val AmberWarning    = Color(0xFFFFB347)   // warning / approaching limit
val EmeraldGreen    = Color(0xFF4CAF7D)   // safe / all-good

// Text
val OnDark          = Color(0xFFF0F2FF)   // onBackground, onSurface
val OnDarkVariant   = Color(0xFF9BA3C8)   // onSurfaceVariant
val OnPrimary       = Color(0xFF0D0B2A)   // text on primary button

// Legacy (kept so nothing breaks if accidentally referenced)
val Purple80        = IndigoLight
val PurpleGrey80    = OnDarkVariant
val Pink80          = SkyBlue
val Purple40        = IndigoPrimary
val PurpleGrey40    = NavyVariant
val Pink40          = SkyContainer
