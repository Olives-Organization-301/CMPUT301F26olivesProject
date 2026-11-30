package com.example.code.classes

import androidx.compose.ui.graphics.Color

/** The admin screen's colours (one set for light mode, one for dark mode).
 *
 * The admin theme colours (light and dark) were implemented with the assistance of
 * Google Gemini, prompted on November 24th, 2026, in an attempt to bring it more in line
 * visually with the main log-in screen.
 * PROMPT: bring it visually into line with the "fancy" theming of the main login screen.
 * Only modify code in a way that changes the visual output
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
data class AdminThemeColors( // data class that stores the colors
    val gradient: List<Color>,
    val title: Color,
    val subtitle: Color,
    val footer: Color,
    val primaryButton: Color,
    val primaryText: Color,
    val secondaryButton: Color,
    val secondaryText: Color
)
