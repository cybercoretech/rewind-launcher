package net.cybercoretech.rewind.pages

import androidx.compose.runtime.staticCompositionLocalOf

/**
 * Advanced options → Icon size and Label size, as factors on today's sizes (1 = today). Home icons (Grid pages,
 * dock, drawer, folders, Modules page) and their labels read it; the List page doesn't.
 */
data class HomeScale(val icon: Float = 1f, val label: Float = 1f)

val LocalHomeScale = staticCompositionLocalOf { HomeScale() }
