package com.example.code.classes

import androidx.compose.ui.graphics.Color

/**
 * The owner dashboard's colours (one set for light mode, one for dark mode).
 *
 * I Used Opus 5.5 to document and Move this function
 * Prompt: "Can you document and Move this function?"
 * Conversation: https://claude.ai/share/c834d783-5930-4800-8f67-da339fafedfd
 * Date: Nov, 29, 2026
 *
 * @property gradient        Background gradient, left to right
 * @property title           Title text colour
 * @property subtitle        Secondary text colour
 * @property footer          Footer text colour
 * @property primaryButton   Main button colour
 * @property primaryText     Text colour on main buttons
 * @property secondaryButton Secondary button colour
 * @property secondaryText   Text colour on secondary buttons
 */
data class OwnerThemeColors(
    val gradient: List<Color>,
    val title: Color,
    val subtitle: Color,
    val footer: Color,
    val primaryButton: Color,
    val primaryText: Color,
    val secondaryButton: Color,
    val secondaryText: Color
)
