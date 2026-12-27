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

import android.app.ActivityManager
import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import java.io.File
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext

data class SystemUsageStats(
    val cpuPercent: Int = 0,
    val gpuPercent: Int = 0,
    val gpuAvailable: Boolean = true,
)

private data class CpuSnapshot(
    val idle: Long,
    val total: Long,
)

private object SystemStatsReader {

    private val GPU_UTIL_NODES = listOf(
        "/sys/class/kgsl/kgsl-3d0/gpu_busy_percentage",
        "/sys/kernel/ged/hal/gpu_utilization",
        "/sys/kernel/ged/hal/total_gpu_loading",
        "/sys/module/ged/parameters/gpu_loading",
        "/proc/mali/utilization",
        "/sys/class/misc/mali0/device/utilization",
        "/sys/devices/platform/soc/13000000.mali/utilization",
        "/sys/devices/platform/13000000.mali/utilization",
        "/sys/devices/platform/mali/utilization",
    )

    private const val KGSL_GPU_BUSY_PAIR = "/sys/class/kgsl/kgsl-3d0/gpubusy"
    private val FIRST_INT_REGEX = Regex("\\d+")

    fun readCpuSnapshot(): CpuSnapshot? = runCatching {
        val line = File("/proc/stat").bufferedReader().use { it.readLine() } ?: return null
        if (!line.startsWith("cpu ")) return null
        val parts = line.trim().split(Regex("\\s+")).drop(1).mapNotNull { it.toLongOrNull() }
        if (parts.size < 4) return null
        val idle = parts[3] + (parts.getOrNull(4) ?: 0L)
        val total = parts.sum()
        CpuSnapshot(idle = idle, total = total)
    }.getOrNull()

    fun computeCpuPercent(prev: CpuSnapshot?, curr: CpuSnapshot?): Int? {
        if (prev == null || curr == null) return null
        val totalDelta = curr.total - prev.total
        val idleDelta = curr.idle - prev.idle
        if (totalDelta <= 0L) return null
        val used = (totalDelta - idleDelta).coerceAtLeast(0L)
        return ((used * 100.0) / totalDelta.toDouble()).roundToInt().coerceIn(0, 100)
    }

    fun readCpuFreqFallbackPercent(): Int? = runCatching {
        val cpuDir = File("/sys/devices/system/cpu")
        val cores = cpuDir.listFiles { f -> f.isDirectory && f.name.matches(Regex("cpu\\d+")) }
            ?: return null
        var sumPct = 0.0
        var count = 0
        for (core in cores) {
            val cur = File(core, "cpufreq/scaling_cur_freq")
                .takeIf { it.canRead() }?.readText()?.trim()?.toLongOrNull() ?: continue
            val max = File(core, "cpufreq/cpuinfo_max_freq")
                .takeIf { it.canRead() }?.readText()?.trim()?.toLongOrNull()
                ?.takeIf { it > 0L } ?: continue
            sumPct += ((cur * 100.0) / max.toDouble()).coerceIn(0.0, 100.0)
            count++
        }
        if (count > 0) (sumPct / count).roundToInt().coerceIn(0, 100) else null
    }.getOrNull()

    fun readGpuPercent(): Int? {
        for (path in GPU_UTIL_NODES) {
            val file = File(path)
            if (!file.canRead()) continue
            val raw = runCatching { file.readText().trim() }.getOrNull() ?: continue
            val value = FIRST_INT_REGEX.find(raw)?.value?.toIntOrNull()
            if (value != null) {
                return value.coerceIn(0, 100)
            }
        }

        val pairFile = File(KGSL_GPU_BUSY_PAIR)
        if (pairFile.canRead()) {
            val raw = runCatching { pairFile.readText().trim() }.getOrNull()
            if (!raw.isNullOrEmpty()) {
                val parts = raw.split(Regex("\\s+")).mapNotNull { it.toLongOrNull() }
                if (parts.size >= 2 && parts[1] > 0L) {
                    return ((parts[0] * 100.0) / parts[1].toDouble()).roundToInt().coerceIn(0, 100)
                } else if (parts.size >= 2) {
                    return 0
                }
            }
        }

        val devfreqDir = File("/sys/class/devfreq")
        if (devfreqDir.isDirectory && devfreqDir.canRead()) {
            val gpuNode = devfreqDir.listFiles()?.firstOrNull { dir ->
                val name = dir.name.lowercase()
                name.contains("gpu") || name.contains("kgsl") || name.contains("mali")
            }
            if (gpuNode != null) {
                val cur = runCatching { File(gpuNode, "cur_freq").readText().trim().toLongOrNull() }.getOrNull()
                val max = runCatching { File(gpuNode, "max_freq").readText().trim().toLongOrNull() }.getOrNull()
                if (cur != null && max != null && max > 0L) {
                    return ((cur * 100.0) / max.toDouble()).roundToInt().coerceIn(0, 100)
                }
            }
        }

        return null
    }

    fun readRamPercent(context: Context): Int = runCatching {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val info = ActivityManager.MemoryInfo()
        am.getMemoryInfo(info)
        if (info.totalMem <= 0L) return 0
        val used = (info.totalMem - info.availMem).coerceAtLeast(0L)
        ((used * 100.0) / info.totalMem.toDouble()).roundToInt().coerceIn(0, 100)
    }.getOrDefault(0)
}

@Composable
fun rememberSystemUsageStats(pollIntervalMs: Long = 1200L): SystemUsageStats {
    val context = LocalContext.current
    var stats by remember { mutableStateOf(SystemUsageStats()) }

    LaunchedEffect(context, pollIntervalMs) {
        withContext(Dispatchers.IO) {
            var prevCpu = SystemStatsReader.readCpuSnapshot()
            delay(250L)
            while (isActive) {
                val currCpu = SystemStatsReader.readCpuSnapshot()
                val cpuPct = SystemStatsReader.computeCpuPercent(prevCpu, currCpu)
                    ?: SystemStatsReader.readCpuFreqFallbackPercent()
                    ?: stats.cpuPercent
                prevCpu = currCpu

                val gpuRead = SystemStatsReader.readGpuPercent()
                val (secondaryPct, hasGpu) = if (gpuRead != null) {
                    gpuRead to true
                } else {
                    SystemStatsReader.readRamPercent(context) to false
                }

                stats = SystemUsageStats(
                    cpuPercent = cpuPct,
                    gpuPercent = secondaryPct,
                    gpuAvailable = hasGpu,
                )
                delay(pollIntervalMs)
            }
        }
    }

    return stats
}
