// Vendored from Ghostdeck app/src/test/kotlin/net/cybercoretech/ghostdeck/testutil/WidgetFakes.kt @ 9f5b23f (branch feat/m2-widgets).
package net.cybercoretech.rewind.testutil

import net.cybercoretech.rewind.widgets.host.WidgetHostOps

/** Records every delete; [allocated] is what the host reports as its ids. */
class FakeHostOps(var allocated: MutableSet<Int> = mutableSetOf()) : WidgetHostOps {
    val deleted = mutableListOf<Int>()
    private var next = 100
    override fun allocate(): Int = next++.also { allocated += it }
    override fun delete(id: Int) { deleted += id; allocated -= id }
    override fun allocatedIds(): Set<Int> = allocated.toSet()
}
