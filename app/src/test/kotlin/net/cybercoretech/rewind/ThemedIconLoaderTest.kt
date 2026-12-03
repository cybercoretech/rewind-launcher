package net.cybercoretech.rewind

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import net.cybercoretech.rewind.model.IconChoice
import net.cybercoretech.rewind.theme.BuiltInPacks
import net.cybercoretech.rewind.theme.ui.icons.ThemedIcons
import org.junit.Assert.assertEquals
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ThemedIconLoaderTest {
    private fun loader() = ThemedIconLoader(ThemedIcons({ _, _ -> null }, { null }, emptyMap(), { emptyMap() }, null))

    @Test fun drawsOwnTileForEveryChoiceButSystem() {
        val l = loader()
        l.select(BuiltInPacks.PLAIN, IconChoice.Rewind)
        assertEquals(true, l.drawsOwnTile)
        l.select(BuiltInPacks.PLAIN, IconChoice.System)
        assertEquals(false, l.drawsOwnTile)
        l.select(BuiltInPacks.PLAIN, IconChoice.External("com.x.pack"))
        assertEquals(true, l.drawsOwnTile)
    }

    @Test fun choiceIsVisibleToACollectorOfGenerationWhenItBumps() = runTest(UnconfinedTestDispatcher()) {
        val l = loader()
        l.select(BuiltInPacks.PLAIN, IconChoice.Rewind)
        val seen = mutableListOf<Boolean>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { l.generation.collect { seen += l.drawsOwnTile } }
        l.select(BuiltInPacks.PLAIN, IconChoice.System)
        // [initial value, bump]: the bump must already see System (no own tile).
        assertEquals(listOf(true, false), seen)
    }
}
