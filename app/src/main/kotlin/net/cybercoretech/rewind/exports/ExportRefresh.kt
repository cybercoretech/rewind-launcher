package net.cybercoretech.rewind.exports

/** Told when the saved My themes change, so widgets on other launchers are redrawn in their edited (or Plain) theme. */
fun interface ExportRefresher {
    fun themesChanged()
}
