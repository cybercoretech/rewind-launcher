package net.cybercoretech.rewind.apps

import android.content.pm.ApplicationInfo
import net.cybercoretech.rewind.catalog.AppCategory
import org.junit.Assert.assertEquals
import org.junit.Test

class AppCategoryTest {
    @Test fun everyAndroidCategoryMaps() {
        val expected = mapOf(
            ApplicationInfo.CATEGORY_SOCIAL to AppCategory.SOCIAL,
            ApplicationInfo.CATEGORY_AUDIO to AppCategory.AUDIO,
            ApplicationInfo.CATEGORY_VIDEO to AppCategory.VIDEO,
            ApplicationInfo.CATEGORY_IMAGE to AppCategory.IMAGE,
            ApplicationInfo.CATEGORY_PRODUCTIVITY to AppCategory.PRODUCTIVITY,
            ApplicationInfo.CATEGORY_MAPS to AppCategory.MAPS,
            ApplicationInfo.CATEGORY_NEWS to AppCategory.NEWS,
            ApplicationInfo.CATEGORY_GAME to AppCategory.GAME,
            ApplicationInfo.CATEGORY_ACCESSIBILITY to AppCategory.ACCESSIBILITY,
            ApplicationInfo.CATEGORY_UNDEFINED to AppCategory.UNDEFINED,
            999 to AppCategory.UNDEFINED,
        )
        for ((android, ours) in expected) assertEquals("category $android", ours, appCategoryOf(android))
    }
}
