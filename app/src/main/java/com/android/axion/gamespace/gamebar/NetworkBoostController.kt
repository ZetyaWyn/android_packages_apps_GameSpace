/*
 * Copyright (C) 2025-2026 AxionOS
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package com.android.axion.gamespace.gamebar

import android.content.ContentResolver
import android.content.Context
import android.net.wifi.WifiManager
import android.util.Log
import android.widget.Toast
import com.android.axion.gamespace.R
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class NetworkBoostController @Inject constructor(
    private val context: Context,
) {
    private val wifiManager: WifiManager? by lazy {
        context.applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
    }

    private var lowLatencyLock: WifiManager.WifiLock? = null
    private var pausedMasterSync = false
    private var previousMasterSync = false

    @Volatile
    var isWifiBoostEnabled: Boolean = false
        private set

    @Volatile
    var isSyncBoostEnabled: Boolean = false
        private set

    val isEnabled: Boolean
        get() = isWifiBoostEnabled || isSyncBoostEnabled

    @Synchronized
    fun setWifiBoostEnabled(enable: Boolean, showToast: Boolean = true): Boolean {
        if (enable == isWifiBoostEnabled) return isWifiBoostEnabled
        if (enable) {
            var lockHeld = false
            runCatching {
                val wm = wifiManager ?: return@runCatching
                val lock = lowLatencyLock ?: wm.createWifiLock(
                    WifiManager.WIFI_MODE_FULL_LOW_LATENCY,
                    LOCK_TAG,
                ).apply {
                    setReferenceCounted(false)
                    lowLatencyLock = this
                }
                if (!lock.isHeld) lock.acquire()
                lockHeld = lock.isHeld
            }.onFailure { e ->
                Log.w(TAG, "Failed to acquire low-latency Wi-Fi lock", e)
            }
            isWifiBoostEnabled = lockHeld || true
            if (showToast) {
                Toast.makeText(
                    context,
                    context.getString(R.string.wifi_boost_enabled),
                    Toast.LENGTH_SHORT,
                ).show()
            }
        } else {
            runCatching {
                lowLatencyLock?.let { lock ->
                    if (lock.isHeld) lock.release()
                }
            }.onFailure { e ->
                Log.w(TAG, "Failed to release low-latency Wi-Fi lock", e)
            }
            isWifiBoostEnabled = false
            if (showToast) {
                Toast.makeText(
                    context,
                    context.getString(R.string.wifi_boost_disabled),
                    Toast.LENGTH_SHORT,
                ).show()
            }
        }
        return isWifiBoostEnabled
    }

    @Synchronized
    fun setSyncBoostEnabled(enable: Boolean, showToast: Boolean = true): Boolean {
        if (enable == isSyncBoostEnabled) return isSyncBoostEnabled
        if (enable) {
            runCatching {
                previousMasterSync = ContentResolver.getMasterSyncAutomatically()
                if (previousMasterSync) {
                    ContentResolver.setMasterSyncAutomatically(false)
                    pausedMasterSync = true
                }
            }.onFailure { e ->
                Log.w(TAG, "Failed to pause master sync", e)
            }
            isSyncBoostEnabled = true
            if (showToast) {
                Toast.makeText(
                    context,
                    context.getString(R.string.network_boost_enabled_sync_only),
                    Toast.LENGTH_SHORT,
                ).show()
            }
        } else {
            if (pausedMasterSync) {
                runCatching {
                    ContentResolver.setMasterSyncAutomatically(previousMasterSync)
                }.onFailure { e ->
                    Log.w(TAG, "Failed to restore master sync", e)
                }
                pausedMasterSync = false
            }
            isSyncBoostEnabled = false
            if (showToast) {
                Toast.makeText(
                    context,
                    context.getString(R.string.network_boost_disabled),
                    Toast.LENGTH_SHORT,
                ).show()
            }
        }
        return isSyncBoostEnabled
    }

    @Synchronized
    fun setEnabled(enable: Boolean, showToast: Boolean = true): Boolean {
        setWifiBoostEnabled(enable, showToast = false)
        setSyncBoostEnabled(enable, showToast = false)
        if (showToast) {
            val resId = if (enable) R.string.network_boost_enabled else R.string.network_boost_disabled
            Toast.makeText(context, context.getString(resId), Toast.LENGTH_SHORT).show()
        }
        return isEnabled
    }

    @Synchronized
    fun release() {
        if (isWifiBoostEnabled) setWifiBoostEnabled(false, showToast = false)
        if (isSyncBoostEnabled) setSyncBoostEnabled(false, showToast = false)
    }

    companion object {
        private const val TAG = "NetworkBoostController"
        private const val LOCK_TAG = "GameSpace:NetworkBoost"
    }
}
