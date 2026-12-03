// Vendored from Ghostdeck 34bb178:core/model/src/test/kotlin/net/cybercoretech/ghostdeck/catalog/CatalogStateTest.kt
package net.cybercoretech.rewind.catalog

import net.cybercoretech.rewind.model.AppKey
import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.Locale

class CatalogStateTest {
    private fun entry(pkg: String, cls: String, label: String, user: Long = 0, kind: ProfileKind = ProfileKind.PERSONAL) =
        AppEntry(AppKey(pkg, cls, user), label, kind)

    private fun snapshot(user: Long, kind: ProfileKind, vararg e: AppEntry) =
        CatalogEvent.Snapshot(user, kind, e.toList())

    @Test fun snapshotPopulates() {
        val s = CatalogState().reduce(snapshot(0, ProfileKind.PERSONAL, entry("a", "A", "Alpha"), entry("b", "B", "Beta")))
        assertEquals(2, s.entries.size)
        assertEquals(ProfileKind.PERSONAL, s.profiles[0])
    }

    @Test fun snapshotReplacesOnlyThatUsersEntries() {
        val s = CatalogState()
            .reduce(snapshot(0, ProfileKind.PERSONAL, entry("a", "A", "Alpha")))
            .reduce(snapshot(10, ProfileKind.WORK, entry("w", "W", "Work", 10, ProfileKind.WORK)))
            .reduce(snapshot(0, ProfileKind.PERSONAL, entry("b", "B", "Beta")))
        assertEquals(setOf(AppKey("b", "B", 0), AppKey("w", "W", 10)), s.entries.keys)
    }

    @Test fun upsertReplacesPackageEntries() {
        val s = CatalogState()
            .reduce(snapshot(0, ProfileKind.PERSONAL, entry("p", "Old", "Old"), entry("q", "Q", "Q")))
            .reduce(CatalogEvent.PackageUpserted(0, "p", listOf(entry("p", "New", "New"))))
        assertEquals(setOf(AppKey("p", "New", 0), AppKey("q", "Q", 0)), s.entries.keys)
    }

    @Test fun removeDropsEntries() {
        val s = CatalogState()
            .reduce(snapshot(0, ProfileKind.PERSONAL, entry("p", "A", "A"), entry("p", "B", "B"), entry("q", "Q", "Q")))
            .reduce(CatalogEvent.PackageRemoved(0, "p"))
        assertEquals(setOf(AppKey("q", "Q", 0)), s.entries.keys)
    }

    @Test fun profileUnavailableHidesButKeepsEntries() {
        val s = CatalogState()
            .reduce(snapshot(0, ProfileKind.PERSONAL, entry("a", "A", "Alpha")))
            .reduce(snapshot(10, ProfileKind.PRIVATE, entry("s", "S", "Secret", 10, ProfileKind.PRIVATE)))
            .reduce(CatalogEvent.ProfileAvailability(10, false))
        assertEquals(listOf("Alpha"), s.visibleApps().map { it.label })
        assertEquals(2, s.entries.size)
        val back = s.reduce(CatalogEvent.ProfileAvailability(10, true))
        assertEquals(2, back.visibleApps().size)
    }

    @Test fun visibleAppsSortedCaseInsensitively() {
        val s = CatalogState().reduce(
            snapshot(0, ProfileKind.PERSONAL, entry("c", "C", "charlie"), entry("a", "A", "Alpha"), entry("b", "B", "bravo")),
        )
        assertEquals(listOf("Alpha", "bravo", "charlie"), s.visibleApps().map { it.label })
    }

    @Test fun visibleAppsSortUsesGivenLocale() {
        val s = CatalogState().reduce(
            snapshot(0, ProfileKind.PERSONAL, entry("a", "A", "Ärlig"), entry("z", "Z", "Zebra")),
        )
        assertEquals(listOf("Ärlig", "Zebra"), s.visibleApps(Locale.ENGLISH).map { it.label })
        assertEquals(listOf("Zebra", "Ärlig"), s.visibleApps(Locale("sv")).map { it.label })
    }
}
