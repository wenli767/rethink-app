/* Licensed under Apache-2.0. */
package com.celzero.bravedns.ui.compose.home

import android.app.Application
import android.graphics.Bitmap
import android.view.View
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.unit.dp
import androidx.room.Room
import com.celzero.bravedns.R
import com.celzero.bravedns.VariantPolicy
import com.celzero.bravedns.database.LogDatabase
import com.celzero.bravedns.ui.compose.RethinkTheme
import com.celzero.bravedns.ui.compose.chrome.VariantNavigation
import com.celzero.bravedns.ui.compose.chrome.rootNavigationItems
import java.io.File
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], application = Application::class, qualifiers = "en-rUS-w390dp-h880dp-night-mdpi")
class HomeRenderTest {
    @get:Rule val compose = createEmptyComposeRule()

    @Test fun nativeHome() {
        assertFalse(VariantPolicy.rpnAvailable)
        assertEquals(listOf(R.id.homeScreenFragment, R.id.summaryStatisticsFragment,
            R.id.configureFragment, R.id.aboutFragment), rootNavigationItems.map { it.id })
        val host = Robolectric.buildActivity(ComponentActivity::class.java)
        val ctx = host.get()
        ctx.setTheme(R.style.AppTheme)
        host.setup()
        try {
            val b = HomePresentation(ctx).apply {
                fhsProtectionLevelTxt.text = "Protected"
                fhsActiveSinceTxt.text = "2h 1m"
                fhsCardDnsConnectedDns.text = "RDNS Default"
                fhsCardDnsLatency.text = "Connected · 29 ms"
                fhsCardAllowedApps.text = "6"
                fhsCardAppsAllApps.text = "/10"
                fhsCardAppsBlockedCount.text = "1 Blocked"
                fhsCardAppsIsolatedCount.text = "1 Isolated"
                fhsCardAppsBypassedCount.text = "1 Bypassed"
                fhsCardAppsExcludedCount.text = "1 Excluded"
                fhsFirewallRulesPager.adapter = HomeRulesPages(listOf("Firewall","IP","Domain")).apply {
                    repeat(3) { updateCount(it, "1") }
                }
                fhsCardOtherProxyCount.text = "WireGuard"
                fhsProxyLiveCount.text = "1"
                fhsProxyIdleCount.text = "1"
                fhsProxyFailingCount.text = "0"
                fhsProxyStoppedColumn.isVisible = false
                fhsDnsOnOffBtn.text = "STOP"
            }
            val snapshot = ActivitySnapshot(listOf(listOf(5,31,38,5), listOf(9,28,22,11)),
                listOf(listOf(3,1,3,2,1,2,1,2,1,2,4,4), listOf(0,2,1,1,2,1,1,1,2,1,4,7)),
                listOf("Weather","Journal","Reader","Maps","Chat","Music","Scanner","Notes","Mail").mapIndexed { i, name ->
                    ActivityItem(name, "${if (i < 2) 2 else 1} blocked · Network", name,
                        3600000L - (i*i / 7) * 60000L, 10000+i, "invalid.fixture.$i")
                }, 3600000L)
            val anchors = HomeTourAnchors()
            var pressed = 0
            b.fhsDnsOnOffBtn.setOnClickListener { pressed++ }
            ctx.setContentView(ComposeView(ctx).apply {
                setContent {
                    RethinkTheme {
                        var graph by remember { mutableStateOf(false) }
                        Column(Modifier.requiredSize(390.dp,780.dp).testTag("dashboard")) {
                            Box(Modifier.weight(1f)) {
                                Dashboard(b, {}) {
                                    ActivityPanel(b, true, snapshot, Kind.Apps, 1, true, graph, {}, {}, {}, { graph = it })
                                }
                            }
                            VariantNavigation(R.id.homeScreenFragment, anchors, WindowInsets(0,0,0,0)) {}
                        }
                    }
                }
            })
            fun capture(name: String) {
                compose.waitForIdle()
                val image = compose.onNodeWithTag("dashboard").captureToImage().asAndroidBitmap()
                assertEquals(390, image.width)
                assertEquals(780, image.height)
                val dir = File("build/reports/redesign").apply { mkdirs() }
                File(dir, "$name.png").outputStream().use { image.compress(Bitmap.CompressFormat.PNG, 100, it) }
            }
            compose.onNodeWithText("Weather").assertIsDisplayed()
            capture("list")
            compose.onNodeWithContentDescription("Graph view").performClick()
            compose.onNodeWithText("Now").assertIsDisplayed()
            capture("graph")
            compose.onNodeWithContentDescription("List view").performClick()
            compose.onNodeWithText("Stop").performClick()
            assertEquals(1, pressed)
        } finally {
            host.pause().stop().destroy()
        }
    }

    @Test fun realRoomRowsAndWindowBoundaries() {
        val db = Room.inMemoryDatabaseBuilder(RuntimeEnvironment.getApplication(), LogDatabase::class.java)
            .allowMainThreadQueries().build()
        try {
            val sql = db.openHelper.writableDatabase
            fun insert(table: String, values: Map<String,Any>) {
                val row = android.content.ContentValues()
                sql.query("pragma table_info($table)").use { c ->
                    while (c.moveToNext()) {
                        val field = c.getString(1)
                        if (field == "id") continue
                        if (c.getString(2) == "TEXT") row.put(field, values[field]?.toString().orEmpty())
                        else row.put(field, (values[field] as? Number)?.toLong() ?: 0L)
                    }
                }
                assertTrue(sql.insert(table, 0, row) > 0)
            }
            for (time in listOf(999L,1000L, 301000L,600999L,601000L)) {
                insert("ConnectionTracker",mapOf("uid" to 10103, "appName" to "Test", "isBlocked" to 1, "timeStamp" to time))
                insert("DnsLogs",mapOf("queryStr" to "example.org.", "isBlocked" to 0, "time" to time))
            }
            val graph = readActivity(db, Kind.Apps, 0, true, true, 601000)
            assertEquals(listOf(1,0,3,0), graph.counts[1])
            assertEquals(listOf(0,1,0,3), graph.counts[0])
            assertEquals(3, graph.series[1].sum())
            for (kind in Kind.entries) {
                val list = readActivity(db,kind,0,!kind.dns,false,601000)
                assertEquals(if (kind.ordinal < 2) 1 else 3, list.rows.size)
                assertEquals(600999L,list.rows.first().time)
            }
        } finally { db.close() }
    }
}
