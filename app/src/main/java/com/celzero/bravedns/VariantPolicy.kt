package com.celzero.bravedns

internal object VariantPolicy {
    val redesign = BuildConfig.FLAVOR_releaseType == "redesign"
    val rpnAvailable = !redesign
}
