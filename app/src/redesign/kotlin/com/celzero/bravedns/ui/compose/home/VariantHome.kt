/* Licensed under Apache-2.0. */
package com.celzero.bravedns.ui.compose.home

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.celzero.bravedns.R
import com.celzero.bravedns.database.LogDatabase
import com.celzero.bravedns.service.PersistentState
import com.celzero.bravedns.service.FirewallManager
import kotlinx.coroutines.*
import org.koin.core.context.GlobalContext

internal class DashboardColors(dark: Boolean) {
    val background = if (dark) Color(0xff0d0d10) else Color(0xfff7f8fb)
    val card = if (dark) Color(0xff18191d) else Color.White
    val selected = if (dark) Color(0xff272b30) else Color(0xffe7edf4)
    val text = if (dark) Color(0xffe9edf1) else Color(0xff18202b)
    val dim = if (dark) Color(0xffa2acb8) else Color(0xff525e71)
    val allowed = if (dark) Color(0xff53caff) else Color(0xff006b9c)
    val blocked = if (dark) Color(0xffff7894) else Color(0xffb12146)
    val accent = if (dark) Color(0xffffbb27) else Color(0xff8a5400)
}
internal val palette = staticCompositionLocalOf { DashboardColors(true) }

@Composable
internal fun Label(value: String, modifier: Modifier = Modifier, size: Int = 13,
                   color: Color = palette.current.text, bold: Boolean = false, lines: Int = 1,
                   center: Boolean = false) {
    Text(value, modifier, color, fontSize = size.sp, lineHeight = (size + 3).sp,
        fontWeight = if (bold) FontWeight.Medium else FontWeight.Normal,
        maxLines = lines, overflow = TextOverflow.Ellipsis,
        textAlign = if (center) TextAlign.Center else TextAlign.Start)
}

@Composable
internal fun VariantHome(b: HomePresentation, prefs: PersistentState) {
    var classic by rememberSaveable { mutableStateOf(false) }
    if (classic) {
        androidx.activity.compose.BackHandler { classic = false }
        Column {
            TextButton(onClick = { classic = false }) { Text("‹  Return to Rethink UI") }
            Box(Modifier.weight(1f)) { HomeContent(b) }
        }
        return
    }
    var kind by rememberSaveable { mutableStateOf(Kind.Apps) }
    var window by rememberSaveable { mutableIntStateOf(1) }
    var blocked by rememberSaveable { mutableStateOf(true) }
    var graph by rememberSaveable { mutableStateOf(false) }
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val enabled = !b.fhsLogsEnableChip.isVisible && prefs.logsEnabled
    val snapshot by produceState<ActivitySnapshot?>(null, lifecycle, enabled, kind, window, blocked, graph) {
        value = null
        if (!enabled) return@produceState
        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (isActive) {
                value = try {
                    withContext(Dispatchers.IO) {
                        val snapshot = readActivity(GlobalContext.get().get<LogDatabase>(), kind, window, blocked, graph)
                        if (kind != Kind.Apps || !blocked || graph) snapshot else snapshot.copy(
                            rows = snapshot.rows.map { row ->
                                val app = FirewallManager.getAppInfoByUidAndPackage(row.uid, row.pkg)
                                if (app == null || app.uid == android.os.Process.myUid() ||
                                    FirewallManager.getPackageNamesByUid(row.uid).size != 1) {
                                    row.copy(uid = -1)
                                } else {
                                    row.copy(expiry = FirewallManager.getTempAllowExpiry(row.uid))
                                }
                            }
                        )
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    ActivitySnapshot(emptyList(), emptyList(), emptyList(), 0, error = true)
                }
                delay(if (window < 2) 10_000L else 60_000L)
            }
        }
    }
    Dashboard(b, { classic = true }) {
        ActivityPanel(b, enabled, snapshot, kind, window, blocked, graph,
            { kind = it }, { window = it }, { blocked = it; graph = false }, { graph = it })
    }
    HomeDialogs(b)
}

private val HomeNode.value get() = text?.toString().orEmpty().trim()

@Composable
internal fun Dashboard(b: HomePresentation, onClassic: () -> Unit, activity: @Composable () -> Unit) {
    val dark = MaterialTheme.colorScheme.background.luminance() < .45f
    val colors = remember(dark) { DashboardColors(dark) }
    CompositionLocalProvider(palette provides colors) {
        BoxWithConstraints(Modifier.fillMaxSize().background(colors.background), contentAlignment = Alignment.TopCenter) {
            val stacked = maxWidth < 335.dp || LocalDensity.current.fontScale > 1.4f
            val compact = stacked || maxHeight < 535.dp || LocalDensity.current.fontScale > 1.24f
            Column(Modifier.widthIn(max = 800.dp).fillMaxSize().padding(horizontal = 8.dp)) {
                val scroll = if (compact) Modifier.verticalScroll(rememberScrollState()) else Modifier
                Column(Modifier.weight(1f).fillMaxWidth().then(scroll)) {
                    Header(b, onClassic)
                    if (stacked) {
                        Dns(b, Modifier.fillMaxWidth())
                        Spacer(Modifier.height(8.dp))
                        Apps(b, Modifier.fillMaxWidth())
                        Spacer(Modifier.height(8.dp))
                        Rules(b, Modifier.fillMaxWidth())
                        Spacer(Modifier.height(8.dp))
                        Proxies(b, Modifier.fillMaxWidth())
                    } else {
                        Row(Modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Dns(b, Modifier.weight(.38f).fillMaxHeight())
                            Apps(b, Modifier.weight(.62f).fillMaxHeight())
                        }
                        Spacer(Modifier.height(8.dp))
                        Row(Modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Rules(b, Modifier.weight(.47f).fillMaxHeight())
                            Proxies(b, Modifier.weight(.53f).fillMaxHeight())
                        }
                    }
                    Spacer(Modifier.height(9.dp))
                    val bounds = if (compact) Modifier.height(430.dp) else Modifier.weight(1f)
                    Box(bounds.fillMaxWidth().homeTourAnchor(R.id.fhs_card_logs_ll)
                        .clip(RoundedCornerShape(20.dp)).background(colors.card)) { activity() }
                }
                Actions(b)
            }
        }
    }
}

@Composable
private fun Header(b: HomePresentation, onClassic: () -> Unit) {
    val c = palette.current
    var menu by remember { mutableStateOf(false) }
    Row(Modifier.fillMaxWidth().heightIn(min = 54.dp), verticalAlignment = Alignment.CenterVertically) {
        Box {
            Label("RETHINK", Modifier.clickable { menu = true }.padding(vertical = 11.dp), 23, c.dim)
            DropdownMenu(menu, { menu = false }) {
                DropdownMenuItem(text = { Text("Firewall Assist") }, onClick = {
                    menu = false; b.fhsCardAssist.performClick()
                })
                DropdownMenuItem(text = { Text("Original Home") }, onClick = { menu = false; onClassic() })
            }
        }
        Label(b.fhsProtectionLevelTxt.value.uppercase(), Modifier.weight(1f)
            .clickable { b.fhsProtectionLevelTxt.performClick() }.padding(horizontal = 4.dp, vertical = 8.dp),
            14, bold = true, lines = 2, center = true)
        if (b.fhsActiveSinceTxt.isVisible) Label(b.fhsActiveSinceTxt.value, Modifier.widthIn(max = 68.dp), 12, c.dim)
    }
}

@Composable
private fun Panel(modifier: Modifier, minHeight: Int, node: HomeNode, content: @Composable ColumnScope.() -> Unit) {
    Column(modifier.heightIn(min = minHeight.dp).homeTourAnchor(node.id)
        .clip(RoundedCornerShape(12.dp)).background(palette.current.card)
        .then(if (node.isClickable) Modifier.clickable(onClick = node::performClick) else Modifier)
        .padding(horizontal = 9.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.Center, content = content)
}

@Composable
private fun Dns(b: HomePresentation, modifier: Modifier) {
    Panel(modifier, 60, b.fhsCardDnsLl) {
        Label(b.fhsCardDnsConnectedDns.value.ifBlank { "DNS" }, size = 14, bold = true)
        if (b.fhsCardDnsLatency.isVisible) Label(b.fhsCardDnsLatency.value, Modifier.padding(top = 3.dp), 12, palette.current.dim, lines = 2)
    }
}

@Composable
private fun Apps(b: HomePresentation, modifier: Modifier) {
    val c = palette.current
    Panel(modifier, 60, b.fhsCardAppsCv) {
        if (!b.fhsAppsLabel.isVisible) {
            Label(b.fhsCardAllowedApps.value, size = 14, color = c.dim, lines = 2)
            return@Panel
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1.16f)) {
                Label((b.fhsCardAllowedApps.value + b.fhsCardAppsAllApps.value).ifBlank { "—" }, size = 14, bold = true)
                Label("Apps allowed", Modifier.padding(top = 3.dp), 11, c.dim)
            }
            listOf(b.fhsCardAppsBlockedCount to b.fhsCardAppsBypassedCount,
                b.fhsCardAppsIsolatedCount to b.fhsCardAppsExcludedCount).forEach { (upper, lower) ->
                Column(Modifier.weight(1f)) {
                    Label(upper.value, size = 11, color = c.dim)
                    Label(lower.value, Modifier.padding(top = 5.dp), 11, c.dim)
                }
            }
        }
    }
}

@Composable
private fun Rules(b: HomePresentation, modifier: Modifier) {
    val rules = b.fhsFirewallRulesPager.adapter as? HomeRulesPages
    Panel(modifier, 82, b.fhsCardFirewallLl) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Label("Universal rules", Modifier.weight(1f), 14, bold = true)
            Icon(painterResource(R.drawable.ic_settings), "Firewall Assist", Modifier.size(23.dp)
                .clickable { b.fhsCardAssist.performClick() }.padding(3.dp), tint = palette.current.dim)
        }
        Row {
            listOf("Firewall", "IP", "Domain").forEachIndexed { i, name ->
                Column(Modifier.weight(1f).clickable { rules?.onRulePageTapped?.invoke(i) }.padding(top = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally) {
                    Label(rules?.counts?.getOrNull(i) ?: "—", size = 14, bold = true)
                    Label(name, Modifier.padding(top = 2.dp), 12, palette.current.dim)
                }
            }
        }
    }
}

@Composable
private fun Proxies(b: HomePresentation, modifier: Modifier) {
    val c = palette.current
    Panel(modifier, 82, b.fhsCardProxyLl) {
        val header = b.fhsCardOtherProxyCount
        Label(if (header.isVisible) header.value.ifBlank { "Proxy" } else "VPN & Proxy", size = 14, bold = true)
        if (b.fhsProxyHealthContainer.isVisible && header.isVisible) {
            val values = listOf(b.fhsProxyLiveCount, b.fhsProxyIdleCount, b.fhsProxyFailingCount, b.fhsProxyStoppedCount)
            val colors = listOf(c.allowed, c.accent, c.blocked, c.dim)
            Row(Modifier.padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                listOf("Active", "Idle", "Failing", "Stopped").forEachIndexed { i, name ->
                    if (i != 3 || b.fhsProxyStoppedColumn.isVisible) {
                        Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                            Spacer(Modifier.fillMaxWidth().height(4.dp).background(colors[i], CircleShape))
                            Label(values[i].value.ifBlank { "—" }, Modifier.padding(vertical = 2.dp), 12, colors[i])
                            Label(name, size = 11, color = c.dim)
                        }
                    }
                }
            }
        } else Label(b.fhsProxyInactiveTxt.value.ifBlank { "Inactive" }, Modifier.padding(top = 5.dp), 12, c.dim)
    }
}

@Composable
private fun Actions(b: HomePresentation) {
    val c = palette.current
    val pause = b.homeFragmentPauseIcon
    val action = b.fhsDnsOnOffBtn
    val settings = b.homeFragmentBottomSheetIcon
    Row(Modifier.fillMaxWidth().padding(vertical = 10.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
        IconButton(onClick = pause::performClick, enabled = pause.isEnabled,
            modifier = Modifier.size(48.dp).background(c.card, CircleShape)) {
            Icon(painterResource(R.drawable.ic_pause), stringResource(R.string.notification_action_pause_vpn), Modifier.size(21.dp), tint = c.text)
        }
        Box(Modifier.weight(1f).heightIn(min = 46.dp).homeTourAnchor(action.id)
            .border(1.dp, c.dim, CircleShape).clip(CircleShape)
            .clickable(enabled = action.isEnabled, onClick = action::performClick), contentAlignment = Alignment.Center) {
            Label(action.value.lowercase().replaceFirstChar { it.titlecase() }, size = 16,
                color = if (action.isEnabled) c.text else c.dim, bold = true)
        }
        IconButton(onClick = settings::performClick, enabled = settings.isEnabled,
            modifier = Modifier.size(48.dp).background(c.card, CircleShape)) {
            Icon(painterResource(R.drawable.ic_arrow_down), stringResource(R.string.title_settings), Modifier.size(24.dp).rotate(180f), tint = c.text)
        }
    }
}
