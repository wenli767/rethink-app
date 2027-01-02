/* Licensed under Apache-2.0. */
package com.celzero.bravedns.ui.compose.home

import android.content.Context
import android.content.Intent
import android.os.Bundle
import com.celzero.bravedns.ui.activity.FragmentHostActivity
import com.celzero.bravedns.ui.fragment.ConnectionTrackerFragment
import com.celzero.bravedns.ui.fragment.DnsLogFragment
import com.celzero.bravedns.data.AppConfig
import com.celzero.bravedns.database.LogDatabase
import com.celzero.bravedns.ui.activity.NetworkLogsActivity
import com.celzero.bravedns.util.Constants
import org.koin.core.context.GlobalContext

internal enum class Kind(val label: String, val dns: Boolean) {
    Apps("Apps", false), Domain("Domain", true), Network("Network", false), DNS("DNS", true)
}
internal val windows = listOf("10m" to 600_000L, "1h" to 3_600_000L, "24h" to 86_400_000L, "1w" to 604_800_000L)
internal data class ActivityItem(
    val title: String, val detail: String, val search: String, val time: Long,
    val uid: Int, val pkg: String, val expiry: Long = 0
)
internal data class ActivitySnapshot(
    val counts: List<List<Int>>,
    val series: List<List<Int>>,
    val rows: List<ActivityItem>,
    val now: Long,
    val error: Boolean = false
)
internal const val BUCKETS = 12

/** All queries use the same half-open clock interval. Only a bounded page crosses into Compose. */
internal fun readActivity(db: LogDatabase, kind: Kind, window: Int, blocked: Boolean,
                          graph: Boolean, now: Long = System.currentTimeMillis()): ActivitySnapshot {
    val reader = db.openHelper.readableDatabase
    val width = windows[window].second
    val from = now - width
    val args = arrayOf<Any>(from, now)
    val network = "ConnectionTracker where timeStamp >= ? and timeStamp < ?"
    val dns = "DnsLogs where time >= ? and time < ?"
    val domain = "lower(rtrim(queryStr, '.'))"
    val counts = List(2) { MutableList(4) { 0 } }
    fun totals(table: String, key: String, grouped: Kind, events: Kind) {
        reader.query("select isBlocked, count(distinct $key), count(*) from $table group by isBlocked", args).use { c ->
            while (c.moveToNext()) {
                val side = counts[c.getInt(0)]
                side[grouped.ordinal] = c.getInt(1)
                side[events.ordinal] = c.getInt(2)
            }
        }
    }
    totals(network, "uid", Kind.Apps, Kind.Network)
    totals(dns, "nullif($domain, '')", Kind.Domain, Kind.DNS)
    val series = List(2) { MutableList(BUCKETS) { 0 } }
    val rows = mutableListOf<ActivityItem>()
    val stamp = if (kind.dns) "time" else "timeStamp"
    val table = if (kind.dns) dns else network
    if (graph) {
        val measure = when (kind) {
            Kind.Apps -> "distinct uid"
            Kind.Domain -> "distinct nullif($domain, '')"
            else -> "*"
        }
        val sql = "select isBlocked, ($stamp - $from) / ${width / BUCKETS}, count($measure) from $table group by 1,2"
        reader.query(sql, args).use { c ->
            while (c.moveToNext()) series[c.getInt(0)][c.getInt(1)] = c.getInt(2)
        }
    } else {
        val filtered = "$table and isBlocked = ${if (blocked) 1 else 0}"
        val sql = when (kind) {
            Kind.Apps -> """select coalesce(nullif(appName,''),nullif(packageName,''),'UID ' || uid),
                count(*), coalesce(nullif(appName,''),packageName), max(timeStamp), uid, packageName
                from $filtered group by uid order by 4 desc"""
            Kind.Domain -> """select $domain, count(*), $domain, max(time), -1, ''
                from $filtered and $domain <> '' group by $domain order by 4 desc"""
            Kind.Network -> """select coalesce(nullif(dnsQuery,''),ipAddress),
                coalesce(nullif(appName,''),ipAddress), coalesce(nullif(dnsQuery,''),ipAddress),
                timeStamp, uid, packageName from $filtered order by timeStamp desc, id desc"""
            Kind.DNS -> """select queryStr, typeName || ' · ' || status, queryStr, time, uid, packageName
                from $filtered order by time desc, id desc"""
        }
        reader.query("$sql limit 100", args).use { c ->
            while (c.moveToNext()) {
                val detail = when (kind) {
                    Kind.Apps, Kind.Domain -> c.getString(1) + (if (blocked) " blocked" else " allowed") +
                        if (kind.dns) " · DNS" else " · Network"
                    else -> c.getString(1).orEmpty()
                }
                rows.add(ActivityItem(c.getString(0).orEmpty(), detail, c.getString(2).orEmpty(),
                    c.getLong(3), c.getInt(4), c.getString(5).orEmpty()))
            }
        }
    }
    return ActivitySnapshot(counts, series, rows, now)
}

internal fun Context.showLogs(kind: Kind, search: String = "") {
    val mode = GlobalContext.get().get<AppConfig>().getBraveMode()
    // The stock pager omits one history when the user switches to a single mode.
    if ((kind.dns && mode.isFirewallMode()) || (!kind.dns && mode.isDnsMode())) {
        val screen = if (kind.dns) DnsLogFragment::class.java else ConnectionTrackerFragment::class.java
        startActivity(FragmentHostActivity.createIntent(this, screen,
            Bundle().apply { putString(Constants.SEARCH_QUERY, search) }))
        return
    }
    startActivity(Intent(this, NetworkLogsActivity::class.java).apply {
        putExtra(Constants.VIEW_PAGER_SCREEN_TO_LOAD, if (kind.dns && mode.isDnsFirewallMode()) 1 else 0)
        putExtra(Constants.SEARCH_QUERY, search)
    })
}
