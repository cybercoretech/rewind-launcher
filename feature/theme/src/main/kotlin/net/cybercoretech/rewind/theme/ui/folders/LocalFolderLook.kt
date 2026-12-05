package net.cybercoretech.rewind.theme.ui.folders

import androidx.compose.runtime.staticCompositionLocalOf
import net.cybercoretech.rewind.model.FolderLook

/** The folder look in force; HomeScreen provides the config's, everything else sees today's default look. */
val LocalFolderLook = staticCompositionLocalOf { FolderLook() }
