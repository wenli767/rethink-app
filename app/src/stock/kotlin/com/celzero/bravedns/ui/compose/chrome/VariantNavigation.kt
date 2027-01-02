package com.celzero.bravedns.ui.compose.chrome

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.runtime.Composable
import com.celzero.bravedns.ui.compose.home.HomeTourAnchors

@Composable
internal fun VariantNavigation(selected: Int, anchors: HomeTourAnchors, insets: WindowInsets, onSelect: (Int) -> Unit) =
    HomeBottomNavigation(selected, anchors, windowInsets = insets, onSelect = onSelect)
