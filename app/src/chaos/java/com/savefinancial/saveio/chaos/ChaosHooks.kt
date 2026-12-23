package com.savefinancial.saveio.chaos

import android.app.Activity
import com.miorg.chaos.ChaosConfig
import com.miorg.chaos.ChaosEngine
import com.savefinancial.saveio.BuildConfig
import java.util.concurrent.atomic.AtomicBoolean

object ChaosHooks {
    private val installed = AtomicBoolean(false)

    val antesDeSolicitud: ((String, String) -> Pair<Int, String>?)? = ::beforeRequest

    fun install(activity: Activity) {
        if (!installed.compareAndSet(false, true)) return
        ChaosEngine.install(
            ChaosConfig.forTesting(
                testingBuild = BuildConfig.CHAOS_TESTING_BUILD,
                appId = "saveio",
                controllerKeyHex = BuildConfig.CHAOS_SDK_KEY,
            ),
        )
        ChaosEngine.handleLaunch(activity.intent)
    }

    private fun beforeRequest(method: String, path: String): Pair<Int, String>? =
        when (val outcome = ChaosEngine.beforeRequest(method, path)) {
            is ChaosEngine.HttpOutcome.Respond -> outcome.status to outcome.body
            ChaosEngine.HttpOutcome.Proceed -> null
        }
}
