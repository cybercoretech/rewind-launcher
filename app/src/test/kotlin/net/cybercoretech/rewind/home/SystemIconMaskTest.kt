package net.cybercoretech.rewind.home

import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class SystemIconMaskTest {
    @Test fun maskReadsOnRobolectric() {
        val mask = SystemIconMask.read()
        assertNotNull(mask)
        assertFalse(mask!!.isEmpty())
    }
}
