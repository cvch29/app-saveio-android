package com.savefinancial.saveio.chaos

import android.app.Activity

object ChaosHooks {
    val antesDeSolicitud: ((String, String) -> Pair<Int, String>?)? = null

    @Suppress("UNUSED_PARAMETER")
    fun install(activity: Activity) = Unit
}
