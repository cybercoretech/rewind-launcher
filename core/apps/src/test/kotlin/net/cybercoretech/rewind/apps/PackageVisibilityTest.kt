package net.cybercoretech.rewind.apps

import java.io.File
import javax.xml.parsers.DocumentBuilderFactory
import org.junit.Assert.assertTrue
import org.junit.Test
import org.w3c.dom.Element

/**
 * Since Android 11 an app only sees the packages its manifest says it needs. A launcher must see every app with a
 * home-screen icon, or LauncherApps quietly leaves them out of the drawer and the pickers (on the owner's S25 Ultra,
 * 380 of 472 apps were missing).
 */
class PackageVisibilityTest {
    private fun queryIntents(): List<Element> {
        val manifest = File("src/main/AndroidManifest.xml")
        check(manifest.isFile) { "manifest not found at ${manifest.absolutePath} (run with :core:apps as the working directory)" }
        val doc = DocumentBuilderFactory.newInstance().apply { isNamespaceAware = true }.newDocumentBuilder().parse(manifest)
        val queries = doc.getElementsByTagName("queries")
        return (0 until queries.length).flatMap { q ->
            val intents = (queries.item(q) as Element).getElementsByTagName("intent")
            (0 until intents.length).map { intents.item(it) as Element }
        }
    }

    private fun Element.names(tag: String): Set<String> {
        val nodes = getElementsByTagName(tag)
        return (0 until nodes.length).map { (nodes.item(it) as Element).getAttributeNS(ANDROID_NS, "name") }.toSet()
    }

    @Test fun everyAppWithAHomeScreenIconIsVisible() {
        val launcher = queryIntents().any { intent ->
            intent.names("action") == setOf("android.intent.action.MAIN") &&
                intent.names("category") == setOf("android.intent.category.LAUNCHER") &&
                intent.getElementsByTagName("data").length == 0
        }
        assertTrue("core/apps manifest needs <queries><intent> MAIN + LAUNCHER </intent></queries>", launcher)
    }

    private companion object {
        const val ANDROID_NS = "http://schemas.android.com/apk/res/android"
    }
}
