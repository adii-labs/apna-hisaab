package com.merakharch.app.util

data class SourcePreset(
    val displayName: String,
    val iconKey: String,
    val colorHex: Long,
    val shortBadge: String
)

object SourcePresets {
    val suggestions = listOf(
        SourcePreset("नकद (जेब)", "CASH", 0xFF059669, "₹"),
        SourcePreset("SBI Bank", "SBI", 0xFF1D4ED8, "SBI"),
        SourcePreset("Union Bank", "UBI", 0xFFDC2626, "UBI"),
        SourcePreset("Bank of Baroda", "BOB", 0xFFEA580C, "BOB"),
        SourcePreset("HDFC Bank", "HDFC", 0xFF1E3A8A, "HDFC"),
        SourcePreset("ग्रामीण बैंक", "GRAMIN", 0xFF15803D, "GB"),
        SourcePreset("PNB Bank", "PNB", 0xFF9F1239, "PNB"),
        SourcePreset("ICICI Bank", "ICICI", 0xFFC2410C, "ICICI"),
        SourcePreset("UPI वॉलेट", "UPI", 0xFF7C3AED, "UPI")
    )

    fun detectStyleFromName(name: String): Pair<String, Long> {
        val lower = name.lowercase()
        return when {
            lower.contains("cash") || lower.contains("नकद") || lower.contains("नगद") ||
                lower.contains("जेब") || lower.contains("jeb") || lower.contains("pocket") ->
                "CASH" to 0xFF059669

            lower.contains("sbi") || lower.contains("state bank") || lower.contains("स्टेट बैंक") ->
                "SBI" to 0xFF1D4ED8

            lower.contains("union") || lower.contains("ubi") || lower.contains("यूनियन") ->
                "UBI" to 0xFFDC2626

            lower.contains("baroda") || lower.contains("bob") || lower.contains("बड़ौदा") ||
                lower.contains("बडौदा") ->
                "BOB" to 0xFFEA580C

            lower.contains("hdfc") || lower.contains("एचडीएफसी") ->
                "HDFC" to 0xFF1E3A8A

            lower.contains("gramin") || lower.contains("ग्रामीण") || lower.contains("grameen") ->
                "GRAMIN" to 0xFF15803D

            lower.contains("pnb") || lower.contains("punjab") || lower.contains("पंजाब") ->
                "PNB" to 0xFF9F1239

            lower.contains("icici") ->
                "ICICI" to 0xFFC2410C

            lower.contains("axis") ->
                "AXIS" to 0xFF9D174D

            lower.contains("kotak") ->
                "KOTAK" to 0xFFB91C1C

            lower.contains("upi") || lower.contains("paytm") || lower.contains("phonepe") ||
                lower.contains("gpay") || lower.contains("वॉलेट") || lower.contains("wallet") ->
                "UPI" to 0xFF7C3AED

            else -> "BANK" to 0xFF0F766E
        }
    }

    fun badgeTextFor(iconKey: String, name: String): String {
        return when (iconKey) {
            "SBI", "UBI", "BOB", "HDFC", "PNB", "ICICI", "AXIS", "UPI" -> iconKey
            "GRAMIN" -> "GB"
            "KOTAK" -> "KTK"
            "CASH" -> "₹"
            else -> name.trim().take(2).uppercase().ifEmpty { "₹" }
        }
    }
}
