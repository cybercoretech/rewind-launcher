package net.cybercoretech.rewind.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
enum class FolderShape {
    @SerialName("rounded") ROUNDED,
    @SerialName("circle") CIRCLE,
    @SerialName("squircle") SQUIRCLE,
    @SerialName("square") SQUARE,
}

/** THEME takes the pack's colours; CUSTOM uses [FolderLook.customColor] for the fill, outline and glow. */
@Serializable
enum class FolderColor {
    @SerialName("theme") THEME,
    @SerialName("custom") CUSTOM,
}

@Serializable
enum class FolderOutline {
    @SerialName("none") NONE,
    @SerialName("thin") THIN,
    @SerialName("thick") THICK,
}

@Serializable
enum class FolderEffect {
    @SerialName("none") NONE,
    @SerialName("glow") GLOW,
    @SerialName("scanlines") SCANLINES,
    @SerialName("shadow") SHADOW,
    @SerialName("bevel") BEVEL,
}

/** How many of a folder's apps its icon previews: up to 4, 9, 3 or 1. */
@Serializable
enum class FolderPreview {
    @SerialName("grid2") GRID_2,
    @SerialName("grid3") GRID_3,
    @SerialName("stack") STACK,
    @SerialName("first") FIRST,
}

@Serializable
enum class FolderOpen {
    @SerialName("popup") POPUP,
    @SerialName("full_screen") FULL_SCREEN,
}

/** The fill opacities (percent) Settings offers, in settings order; the first is the default. */
val FOLDER_OPACITIES: List<Int> = listOf(12, 0, 30, 60, 100)

/** How every folder looks (Settings → Folders). The defaults are the look folders had before these settings. */
@Serializable
data class FolderLook(
    val shape: FolderShape = FolderShape.ROUNDED,
    val color: FolderColor = FolderColor.THEME,
    /** `#rrggbb`, used by [FolderColor.CUSTOM]. */
    val customColor: String = "#5ee0ff",
    /** Fill opacity in percent, one of [FOLDER_OPACITIES]. */
    val opacity: Int = 12,
    val outline: FolderOutline = FolderOutline.NONE,
    val effect: FolderEffect = FolderEffect.NONE,
    val preview: FolderPreview = FolderPreview.GRID_2,
    val open: FolderOpen = FolderOpen.POPUP,
    /** Blur behind an open folder; drawn only on Android 12+. */
    val blur: Boolean = false,
)

/** The first problem with this look, or null when it is valid. */
fun FolderLook.folderLookError(): String? = when {
    opacity !in FOLDER_OPACITIES -> "folders.opacity $opacity is not one of $FOLDER_OPACITIES"
    !isHexColor(customColor) -> "folders.customColor '$customColor' is not #rrggbb"
    else -> null
}
