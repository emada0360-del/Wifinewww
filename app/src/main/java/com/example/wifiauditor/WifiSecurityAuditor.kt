package com.example.wifiauditor

data class SecurityTopic(
    val title: String,
    val summary: String,
    val defenseAction: String
)

data class ScannedNetworkInfo(
    val ssid: String,
    val bssid: String,
    val security: String,
    val wpsAdvertised: Boolean,
    val signalDbm: Int
)

class WifiSecurityAuditor {

    fun encyclopediaTopics(): List<SecurityTopic> = listOf(
        SecurityTopic(
            title = "اختبار استجابة الشبكة المتزامن",
            summary = "تقييم استقرار نقطة الوصول وزمن الاستجابة عند تعدد الجلسات ضمن حدود آمنة ومصرح بها.",
            defenseAction = "اختر قناة أقل ازدحاماً وفعّل إدارة الأولويات QoS وحدّث برنامج الموجه."
        ),
        SecurityTopic(
            title = "الشبكة الوهمية (Evil Twin)",
            summary = "نقطة وصول تحاكي اسم شبكة قائمة لخداع المستخدمين أو اعتراض الجلسات غير المحمية.",
            defenseAction = "اعتمد WPA3 أو شهادات مؤسسية وتحقق من الشبكة الموثوقة قبل الاتصال."
        ),
        SecurityTopic(
            title = "أمان WPS ورمز PIN",
            summary = "آلية ربط سريعة قد تترك سطح هجوم إضافياً إذا بقيت مفعّلة دون حاجة.",
            defenseAction = "عطّل WPS من لوحة تحكم الموجه واستخدم كلمة مرور قوية مع WPA2/WPA3."
        )
    )

    fun parseScan(
        ssid: String,
        bssid: String,
        capabilities: String,
        signalDbm: Int
    ): ScannedNetworkInfo {
        val security = when {
            capabilities.contains("WPA3", ignoreCase = true) -> "WPA3"
            capabilities.contains("WPA2", ignoreCase = true) -> "WPA2"
            capabilities.contains("WPA", ignoreCase = true) -> "WPA"
            capabilities.contains("WEP", ignoreCase = true) -> "WEP"
            else -> "OPEN"
        }

        return ScannedNetworkInfo(
            ssid = ssid.ifBlank { "<شبكة غير مسماة>" },
            bssid = bssid.ifBlank { "غير متوفر" },
            security = security,
            wpsAdvertised = capabilities.contains("WPS", ignoreCase = true),
            signalDbm = signalDbm
        )
    }
}
