/* Licensed under Apache-2.0. */
package com.celzero.bravedns.ui.compose.chrome

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.celzero.bravedns.R
import com.celzero.bravedns.ui.compose.home.*

@Composable
internal fun VariantNavigation(selected: Int, anchors: HomeTourAnchors, insets: WindowInsets, onSelect: (Int) -> Unit) {
    val c = DashboardColors(MaterialTheme.colorScheme.background.luminance() < .45f)
    Column(Modifier.fillMaxWidth().background(c.background).windowInsetsPadding(insets)) {
        Spacer(Modifier.fillMaxWidth().height(1.dp).background(c.selected))
        Row(Modifier.fillMaxWidth().testTag("root_navigation").selectableGroup().homeTourAnchor(R.id.nav_view, anchors)) {
            rootNavigationItems.forEach { item ->
                val active = selected == item.id
                val tint = if (active) c.text else c.dim
                Column(Modifier.weight(1f).testTag("root_nav_${item.id}").homeTourAnchor(item.id, anchors)
                    .selectable(active, role = Role.Tab) { onSelect(item.id) }.padding(vertical = 5.dp),
                    horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(Modifier.widthIn(max = 68.dp).fillMaxWidth().height(32.dp)
                        .background(if (active) c.selected else Color.Transparent, CircleShape),
                        contentAlignment = Alignment.Center) {
                        Icon(painterResource(item.icon), null, Modifier.size(23.dp), tint = tint)
                    }
                    Label(if (item.id == R.id.summaryStatisticsFragment) "Stats" else stringResource(item.label),
                        Modifier.padding(top = 2.dp), 12, tint, active)
                }
            }
        }
    }
}
