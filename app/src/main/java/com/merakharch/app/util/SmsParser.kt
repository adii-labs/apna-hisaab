package com.merakharch.app.util

import com.merakharch.app.data.TxType

data class ParsedSms(
    val type: String,
    val amount: Double,
    val snippet: String
)

object SmsParser {
    private val amountRegex = Regex(
        pattern = """(?i)(?:rs\.?|inr|₹)\s*([0-9,]+(?:\.[0-9]{1,2})?)"""
    )

    private val ignoreKeywords = listOf(
        "otp", "one time password", "verification code",
        "failed", "declined", "unsuccessful", "request", "collect", "offer", "loan"
    )

    private val creditKeywords = listOf(
        "credited", "received", "deposited", "refund", "cashback", "cr to", "cr."
    )

    private val debitKeywords = listOf(
        "debited", "spent", "paid", "sent", "withdrawn", "purchase", "dr from", "dr.", "transferred"
    )

    fun parse(body: String): ParsedSms? {
        val lower = body.lowercase()

        // Skip OTPs, failed transactions, and promo messages
        if (ignoreKeywords.any { lower.contains(it) }) return null

        val match = amountRegex.find(body) ?: return null
        val rawAmount = match.groupValues[1].replace(",", "")
        val amount = rawAmount.toDoubleOrNull() ?: return null
        if (amount <= 0.0) return null

        val isCredit = creditKeywords.any { lower.contains(it) }
        val isDebit = debitKeywords.any { lower.contains(it) }

        val type = when {
            isCredit && !isDebit -> TxType.INCOME
            isDebit && !isCredit -> TxType.EXPENSE
            isCredit && isDebit -> {
                // Pick whichever keyword appears first
                val firstCredit = creditKeywords.mapNotNull {
                    val idx = lower.indexOf(it)
                    if (idx >= 0) idx else null
                }.minOrNull() ?: Int.MAX_VALUE
                val firstDebit = debitKeywords.mapNotNull {
                    val idx = lower.indexOf(it)
                    if (idx >= 0) idx else null
                }.minOrNull() ?: Int.MAX_VALUE
                if (firstCredit < firstDebit) TxType.INCOME else TxType.EXPENSE
            }
            else -> return null
        }

        val cleanSnippet = body.replace("\n", " ").trim().take(120)
        return ParsedSms(type = type, amount = amount, snippet = cleanSnippet)
    }
}
