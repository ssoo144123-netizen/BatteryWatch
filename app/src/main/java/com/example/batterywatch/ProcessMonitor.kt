package com.example.batterywatch

import java.io.File

data class ProcInfo(val pid: Int, val name: String, val cpuTicks: Long)

object ProcessMonitor {

    fun totalCpuTicks(): Long {
        val line = File("/proc/stat").useLines { it.firstOrNull() } ?: return 0L
        return line.split(" ").filter { it.isNotBlank() }
            .drop(1).take(7).sumOf { it.toLongOrNull() ?: 0L }
    }

    fun readProcesses(): Map<Int, ProcInfo> {
        val result = HashMap<Int, ProcInfo>()
        File("/proc").listFiles()?.forEach { f ->
            val pid = f.name.toIntOrNull() ?: return@forEach
            try {
                val stat = File(f, "stat").readText()
                val nameStart = stat.indexOf('(')
                val nameEnd = stat.lastIndexOf(')')
                val name = stat.substring(nameStart + 1, nameEnd)
                val fields = stat.substring(nameEnd + 2).split(" ")
                val utime = fields[11].toLong()
                val stime = fields[12].toLong()
                result[pid] = ProcInfo(pid, name, utime + stime)
            } catch (_: Exception) {
            }
        }
        return result
    }
}
