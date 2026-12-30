package org.netswitch.app.discovery

import java.text.Collator
import kotlinx.coroutines.flow.Flow

data class InstalledApp(
    val packageName: String,
    val label: String,
    val system: Boolean,
    val sharedUid: Boolean = false,
    val revision: Long = 0,
)

interface AppCatalog {
    val apps: Flow<List<InstalledApp>>
}

fun List<InstalledApp>.alphabetical(): List<InstalledApp> {
    val order = Collator.getInstance().apply { strength = Collator.SECONDARY }
    return sortedWith(compareBy(order, InstalledApp::label).thenBy(InstalledApp::packageName))
}
