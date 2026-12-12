package net.cybercoretech.rewind.home

import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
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

    @Test fun sameShapeComparesGeometryNotIdentity() {
        assertTrue(SystemIconMask.sameShape(SystemIconMask.read(), SystemIconMask.read()))
        val square = android.graphics.Path().apply { addRect(0f, 0f, 100f, 100f, android.graphics.Path.Direction.CW) }
        assertFalse(SystemIconMask.sameShape(SystemIconMask.read(), square))
        assertTrue(SystemIconMask.sameShape(null, null))
        assertFalse(SystemIconMask.sameShape(null, square))
    }
}
