package com.celzero.bravedns.ui.compose.home

import androidx.compose.runtime.Composable
import com.celzero.bravedns.service.PersistentState

@Composable
internal fun VariantHome(b: HomePresentation, prefs: PersistentState) = HomeContent(b)
