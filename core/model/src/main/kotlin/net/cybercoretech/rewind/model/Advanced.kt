package net.cybercoretech.rewind.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** Advanced options → Icon size: a factor on every home icon (Grid pages, dock, drawer, folders, Modules page). */
@Serializable
enum class IconScale(val factor: Float) {
    @SerialName("s") S(0.85f),
    @SerialName("m") M(1f),
    @SerialName("l") L(1.15f),
    @SerialName("xl") XL(1.3f),
}

/** Advanced options → Label size: a factor on the labels under home icons. */
@Serializable
enum class LabelScale(val factor: Float) {
    @SerialName("s") S(0.9f),
    @SerialName("m") M(1f),
    @SerialName("l") L(1.15f),
}

/** What a swipe up or down on the home pages does (Advanced options → Gestures). */
@Serializable
enum class GestureAction {
    @SerialName("drawer") DRAWER,
    @SerialName("search") SEARCH,
    @SerialName("notifications") NOTIFICATIONS,
    @SerialName("nothing") NOTHING,
}

/** True when a swipe opens the drawer; otherwise This page offers App drawer so it stays reachable. */
val RewindConfig.drawerReachable: Boolean
    get() = swipeUp == GestureAction.DRAWER || swipeDown == GestureAction.DRAWER || swipeUp == GestureAction.SEARCH || swipeDown == GestureAction.SEARCH

/** Advanced options → Hidden apps: [keys] leave browsing (drawer, search, pickers), each once, in this order. */
fun RewindConfig.setHidden(keys: List<AppKey>): RewindConfig = copy(hiddenApps = keys.distinct())
