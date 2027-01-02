/* Licensed under Apache-2.0. */
package com.celzero.bravedns.ui.compose.home

import android.widget.Toast
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toBitmap
import com.celzero.bravedns.service.FirewallManager
import kotlinx.coroutines.*
import kotlin.math.ceil
import kotlin.math.max

@Composable
internal fun ActivityPanel(
    b: HomePresentation, enabled: Boolean, data: ActivitySnapshot?, kind: Kind, window: Int,
    blocked: Boolean, graph: Boolean, category: (Kind) -> Unit, range: (Int) -> Unit,
    decision: (Boolean) -> Unit, view: (Boolean) -> Unit
) {
    val c = palette.current
    val context = LocalContext.current
    Column(Modifier.fillMaxSize().padding(horizontal = 10.dp)) {
        Row(Modifier.fillMaxWidth().heightIn(min = 46.dp), verticalAlignment = Alignment.CenterVertically) {
            listOf("Allowed", "Blocked").forEachIndexed { i, name ->
                val selected = blocked == (i == 1) && !graph
                val color = if (i == 0) c.allowed else c.blocked
                Box(Modifier.weight(1.5f).heightIn(min = 42.dp)
                    .clickable { decision(i == 1) }, contentAlignment = Alignment.Center) {
                    Label(name, Modifier.fillMaxWidth().background(if (selected) c.selected else Color.Transparent,
                        RoundedCornerShape(10.dp)).padding(vertical = 8.dp), 14,
                        if (graph || selected) color else c.dim, selected || graph, center = true)
                }
            }
            Spacer(Modifier.width(8.dp))
            windows.forEachIndexed { i, w ->
                Column(Modifier.weight(1f).heightIn(min = 42.dp).clickable { range(i) },
                    horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                    Label(w.first, size = 12, color = if (i == window) c.accent else c.dim, bold = i == window)
                    Spacer(Modifier.padding(top = 3.dp).width(16.dp).height(2.dp)
                        .background(if (i == window) c.accent else Color.Transparent))
                }
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Kind.entries.forEach { k ->
                val active = k == kind
                val totals = data?.counts
                Column(Modifier.weight(1f).clip(RoundedCornerShape(10.dp))
                    .background(if (active) c.selected else Color.Transparent),
                    horizontalAlignment = Alignment.CenterHorizontally) {
                    Label(k.label + if (active) " ›" else "", Modifier.fillMaxWidth()
                        .semantics { contentDescription = "Open ${k.label} logs" }
                        .clickable { context.showLogs(k) }.padding(top = 4.dp, bottom = 2.dp),
                        12, bold = active, center = true)
                    Row(Modifier.fillMaxWidth().semantics { contentDescription = "Select ${k.label} activity" }
                        .clickable { category(k) }.padding(bottom = 4.dp, top = 1.dp),
                        horizontalArrangement = Arrangement.Center) {
                        fun total(idx: Int) = totals?.getOrNull(idx)?.get(k.ordinal)?.let(::compactCount) ?: "–"
                        if (graph || !blocked) Label(total(0), size = if (graph) 11 else 14, color = c.allowed)
                        if (graph) Label(" / ", size = 11, color = c.dim)
                        if (graph || blocked) Label(total(1), size = if (graph) 11 else 14, color = c.blocked)
                    }
                }
            }
            Spacer(Modifier.width(4.dp))
            for (chart in listOf(false, true)) {
                val tint = if (graph == chart) c.accent else c.dim
                Box(Modifier.width(39.dp).height(46.dp).semantics {
                    contentDescription = if (chart) "Graph view" else "List view"
                    selected = chart == graph
                }.clickable { view(chart) }, contentAlignment = Alignment.Center) {
                    Canvas(Modifier.size(21.dp)) {
                        val u = size.width / 22f
                        fun line(x: Int, y: Int, x2: Int, y2: Int) =
                            drawLine(tint, Offset(x*u,y*u), Offset(x2*u,y2*u), 1.8f*u)
                        if (chart) {
                            line(1,2,1,20); line(1,20,21,20)
                            line(4,16,10,8); line(10,8,14,12); line(14,12,21,2)
                        } else for (y in listOf(4,11,18)) {
                            line(1,y,4,y); line(7,y,21,y)
                        }
                    }
                    if (graph == chart) Spacer(Modifier.align(Alignment.BottomCenter).width(16.dp)
                        .height(2.dp).background(c.accent))
                }
            }
        }
        HorizontalDivider(Modifier.padding(top = 6.dp), color = c.selected)
        Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
            when {
                !enabled -> TextButton(onClick = b.fhsLogsEnableChip::performClick) { Text("Enable logging") }
                data == null -> Label("Loading activity…", color = c.dim)
                data.error -> Label("Activity unavailable", color = c.dim)
                graph && data.series.all { line -> line.all { it == 0 } } -> Label("No recorded activity", color = c.dim)
                graph -> Trend(data.series, window)
                data.rows.isEmpty() -> Label("No matching records", color = c.dim)
                else -> key(kind, window, blocked) {
                    LazyColumn(Modifier.fillMaxSize()) {
                        items(data.rows) { row -> ActivityRow(row, kind, blocked, data.now) }
                        item {
                            Label("Open full logs ›", Modifier.fillMaxWidth().clickable { context.showLogs(kind) }
                                .padding(14.dp), color = c.allowed, center = true)
                        }
                    }
                }
            }
        }
    }
}

private fun compactCount(n: Int) = when {
    n >= 1_000_000 -> "${n / 1_000_000}M"
    n >= 10_000 -> "${n / 1000}k"
    else -> n.toString()
}

@Composable
private fun ActivityRow(row: ActivityItem, kind: Kind, blocked: Boolean, now: Long) {
    val context = LocalContext.current
    val c = palette.current
    val age = max(0L, now - row.time) / 60_000
    val ago = when {
        age <= 0 -> "Just now"
        age < 60 -> "${age}m ago"
        age < 1440 -> "${age / 60}h ago"
        else -> "${age / 1440}d ago"
    }
    val icon by produceState<ImageBitmap?>(null, row.pkg) {
        value = null
        if (row.pkg.isNotBlank()) value = withContext(Dispatchers.IO) {
            runCatching { context.packageManager.getApplicationIcon(row.pkg).toBitmap(72,72).asImageBitmap() }.getOrNull()
        }
    }
    val open = { context.showLogs(kind, row.search) }
    Row(Modifier.fillMaxWidth().clickable(onClick = open).heightIn(min = 49.dp)
        .padding(vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(28.dp).background(c.selected, RoundedCornerShape(8.dp)), contentAlignment = Alignment.Center) {
            val image = icon
            if (image != null) Image(image, null, Modifier.size(23.dp))
            else Label(row.title.take(1).uppercase(), size = 15, color = c.allowed, bold = true)
        }
        Column(Modifier.weight(1f).padding(horizontal = 9.dp)) {
            Label(row.title, bold = true)
            Label("${row.detail} · $ago", size = 11, color = c.dim)
        }
        if (kind == Kind.Apps && blocked && row.uid >= 10000 && row.pkg.isNotBlank()) {
            TemporaryAllow(row, now)
        } else Label("›", Modifier.padding(end = 8.dp), 19, c.dim)
    }
    HorizontalDivider(color = c.selected)
}

@Composable
private fun TemporaryAllow(row: ActivityItem, now: Long) = key(row.uid, row.pkg) {
    val c = palette.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var expiry by remember(row.expiry) { mutableLongStateOf(row.expiry) }
    var confirm by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    val undo = expiry > now
    fun applyChange(allow: Boolean) {
        busy = true
        scope.launch {
            try {
                expiry = withContext(Dispatchers.IO) {
                    // A historical UID may have been reassigned or may be shared.
                    check(FirewallManager.getPackageNamesByUid(row.uid).singleOrNull() == row.pkg)
                    FirewallManager.updateTempAllow(row.uid, allow)
                    FirewallManager.getTempAllowExpiry(row.uid).also { check((it > 0) == allow) }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Toast.makeText(context, "Could not confirm the rule. Check app settings.", Toast.LENGTH_LONG).show()
            } finally { busy = false }
        }
    }
    val caption = if (undo) "Undo · ${(expiry - now + 59999)/60000}m" else "Allow (15 min)"
    Label(caption, Modifier.clip(RoundedCornerShape(10.dp)).background(c.selected)
        .clickable(enabled = !busy) { if (undo) applyChange(false) else confirm = true }
        .padding(8.dp), 12, if (undo) c.allowed else c.dim, true)
    if (confirm) AlertDialog(onDismissRequest = { confirm = false },
        title = { Text("Allow ${row.title} for 15 minutes?") },
        text = { Text("This temporarily relaxes firewall protection for the whole app, across all destinations. You can undo it from this list.") },
        confirmButton = { TextButton(onClick = { confirm = false; applyChange(true) }) { Text("Allow") } },
        dismissButton = { TextButton(onClick = { confirm = false }) { Text("Cancel") } })
}

@Composable
private fun Trend(lines: List<List<Int>>, window: Int) {
    val c = palette.current
    val step = max(1, ceil(lines.maxOf { it.max() } / 4.0).toInt())
    val maxY = step * 4
    val summary = "Allowed ${lines[0].joinToString()}, blocked ${lines[1].joinToString()}"
    Column(Modifier.fillMaxSize().padding(10.dp).semantics { contentDescription = summary }) {
        Row(Modifier.weight(1f)) {
            Column(Modifier.fillMaxHeight(), verticalArrangement = Arrangement.SpaceBetween) {
                for (i in 4 downTo 0) Label(compactCount(i * step), size = 11, color = c.dim)
            }
            Canvas(Modifier.weight(1f).fillMaxHeight().padding(start = 9.dp, top = 7.dp, bottom = 7.dp)) {
                for (i in 0..4) {
                    val y = i * size.height / 4
                    drawLine(c.dim.copy(alpha = .24f), Offset(0f, y), Offset(size.width, y))
                }
                lines.forEachIndexed { index, line ->
                    val path = Path()
                    line.forEachIndexed { i, count ->
                        val x = i * size.width / line.lastIndex
                        val y = (1f - count.toFloat() / maxY) * size.height
                        if (i == 0) path.moveTo(x,y) else path.lineTo(x,y)
                    }
                    val dash = if (index == 1) PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 4.dp.toPx())) else null
                    drawPath(path, if (index == 1) c.blocked else c.allowed, style = Stroke(2.4.dp.toPx(), pathEffect = dash))
                }
            }
        }
        Row(Modifier.fillMaxWidth().padding(start = 15.dp), horizontalArrangement = Arrangement.SpaceBetween) {
            val labels = listOf("10m 8m 6m 4m 2m", "1h 50m 40m 30m 20m 10m", "24h 20h 16h 12h 8h 4h", "1w 6d 5d 4d 3d 2d 1d")
            (labels[window].split(" ") + "Now").forEach { Label(it, size = 11, color = c.dim) }
        }
    }
}
