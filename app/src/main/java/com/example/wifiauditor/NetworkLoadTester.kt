package com.example.wifiauditor

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import java.net.InetSocketAddress
import java.net.Socket

data class RouterLoadReport(
    val host: String,
    val concurrentSessions: Int,
    val successCount: Int,
    val failureCount: Int,
    val avgLatencyMs: Long
)

class NetworkLoadTester {

    suspend fun testSessions(
        host: String = "192.168.1.1",
        port: Int = 80,
        sessions: Int = 30,
        timeoutMs: Int = 1500
    ): RouterLoadReport = withContext(Dispatchers.IO) {
        val boundedSessions = sessions.coerceIn(30, 50)
        val latencies = mutableListOf<Long>()
        var successCount = 0

        val results: List<Pair<Boolean, Long>> = coroutineScope {
            (1..boundedSessions).map {
                async {
                    val start = System.nanoTime()
                    val connected = try {
                        Socket().use { socket ->
                            socket.connect(InetSocketAddress(host, port), timeoutMs)
                            true
                        }
                    } catch (_: Exception) {
                        false
                    }
                    val elapsedMs = (System.nanoTime() - start) / 1_000_000
                    connected to elapsedMs
                }
            }.awaitAll()
        }

        for ((ok, ms) in results) {
            if (ok) {
                successCount++
                latencies.add(ms)
            }
        }

        val failureCount = boundedSessions - successCount
        val avg = if (latencies.isEmpty()) 0L else latencies.average().toLong()

        RouterLoadReport(
            host = "$host:$port",
            concurrentSessions = boundedSessions,
            successCount = successCount,
            failureCount = failureCount,
            avgLatencyMs = avg
        )
    }
}
