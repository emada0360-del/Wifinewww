package com.example.wifiauditor

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.net.wifi.WifiManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private val permissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {}

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        requestLocationPermission()

        val auditor = WifiSecurityAuditor()
        val loadTester = NetworkLoadTester()
        val topics = auditor.encyclopediaTopics()

        setContent {
            MaterialTheme {
                val scope = rememberCoroutineScope()
                var selectedTopic by remember { mutableStateOf<SecurityTopic?>(null) }
                var networks by remember { mutableStateOf<List<ScannedNetworkInfo>>(emptyList()) }
                var sessionCount by remember { mutableIntStateOf(30) }
                var hostIp by remember { mutableStateOf("192.168.1.1") }
                var isTestingLoad by remember { mutableStateOf(false) }
                var loadReport by remember { mutableStateOf<RouterLoadReport?>(null) }

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = { networks = readNetworks(auditor) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("فحص إعدادات الشبكات القريبة")
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { selectedTopic = topics[0] },
                            modifier = Modifier.weight(1f)
                        ) { Text("استجابة الشبكة") }

                        OutlinedButton(
                            onClick = { selectedTopic = topics[1] },
                            modifier = Modifier.weight(1f)
                        ) { Text("الشبكة الوهمية") }

                        OutlinedButton(
                            onClick = { selectedTopic = topics[2] },
                            modifier = Modifier.weight(1f)
                        ) { Text("أمان WPS") }
                    }

                    selectedTopic?.let { topic ->
                        Card(modifier = Modifier.fillMaxWidth()) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(topic.title, style = MaterialTheme.typography.titleMedium)
                                Text(topic.summary, style = MaterialTheme.typography.bodyMedium)
                                Text("الإجراء الدفاعي: ${topic.defenseAction}", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }

                    HorizontalDivider()

                    OutlinedTextField(
                        value = hostIp,
                        onValueChange = { hostIp = it.trim() },
                        label = { Text("عنوان الموجه في شبكتك (IP)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedButton(
                            onClick = { sessionCount = (sessionCount - 5).coerceAtLeast(30) },
                            enabled = !isTestingLoad
                        ) { Text("-5") }

                        OutlinedButton(
                            onClick = { sessionCount = (sessionCount - 1).coerceAtLeast(30) },
                            enabled = !isTestingLoad
                        ) { Text("-1") }

                        Text(
                            text = "الجلسات: $sessionCount",
                            style = MaterialTheme.typography.titleSmall,
                            modifier = Modifier.weight(1f)
                        )

                        OutlinedButton(
                            onClick = { sessionCount = (sessionCount + 1).coerceAtMost(50) },
                            enabled = !isTestingLoad
                        ) { Text("+1") }

                        OutlinedButton(
                            onClick = { sessionCount = (sessionCount + 5).coerceAtMost(50) },
                            enabled = !isTestingLoad
                        ) { Text("+5") }
                    }

                    Button(
                        onClick = {
                            if (!isTestingLoad && hostIp.isNotBlank()) {
                                isTestingLoad = true
                                scope.launch {
                                    loadReport = loadTester.testSessions(
                                        host = hostIp,
                                        port = 80,
                                        sessions = sessionCount
                                    )
                                    isTestingLoad = false
                                }
                            }
                        },
                        enabled = !isTestingLoad,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(if (isTestingLoad) "جاري قياس الاستجابة..." else "قياس استجابة الموجه (30 - 50)")
                    }

                    loadReport?.let { rep ->
                        Card(modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text("الهدف: ${rep.host}", style = MaterialTheme.typography.titleSmall)
                                Text("الجلسات المتزامنة: ${rep.concurrentSessions} | ناجحة: ${rep.successCount} | فاشلة: ${rep.failureCount}")
                                Text("متوسط زمن الاستجابة: ${rep.avgLatencyMs} ms", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }

                    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(networks) { net ->
                            Card(modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text("${net.ssid} (${net.signalDbm} dBm)", style = MaterialTheme.typography.titleMedium)
                                    Text("التشفير: ${net.security} | WPS: ${if (net.wpsAdvertised) "ظاهر" else "غير ظاهر"}", style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    private fun requestLocationPermission() {
        val granted = ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        if (!granted) {
            permissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        }
    }

    @Suppress("DEPRECATION")
    private fun readNetworks(auditor: WifiSecurityAuditor): List<ScannedNetworkInfo> {
        val wifiManager = applicationContext.getSystemService(Context.WIFI_SERVICE) as WifiManager
        val list = wifiManager.scanResults ?: emptyList()
        return list.map { scan ->
            auditor.parseScan(
                ssid = scan.SSID.orEmpty(),
                bssid = scan.BSSID.orEmpty(),
                capabilities = scan.capabilities.orEmpty(),
                signalDbm = scan.level
            )
        }
    }
}
