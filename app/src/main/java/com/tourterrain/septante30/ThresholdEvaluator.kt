package com.tourterrain.septante30

object ThresholdEvaluator {

    const val STATUS_NONE = "NONE"
    const val STATUS_ORANGE = "ORANGE"
    const val STATUS_RED = "RED"

    private val RULE_REGEX = Regex("(<=|>=|≤|≥|<|>)\\s*(\\d+)")

    fun evaluate(item: MeasureItem, entry: DayEntry): String {
        if (entry.manualStatus != "AUTO") {
            return entry.manualStatus
        }
        val total = entry.actions + entry.constats
        if (total == 0) return STATUS_NONE

        if (matchesRule(item.redThreshold, total)) return STATUS_RED
        if (matchesRule(item.orangeThreshold, total)) return STATUS_ORANGE
        return STATUS_NONE
    }

    private fun matchesRule(rule: String, value: Int): Boolean {
        val trimmed = rule.trim()
        if (trimmed.isEmpty()) return false
        val match = RULE_REGEX.find(trimmed) ?: return false
        val op = match.groupValues[1]
        val limit = match.groupValues[2].toIntOrNull() ?: return false
        return when (op) {
            "≥", ">=" -> value >= limit
            ">" -> value > limit
            "≤", "<=" -> value <= limit
            "<" -> value < limit
            else -> false
        }
    }

    fun formatTallyText(count: Int): String {
        if (count <= 0) return ""
        val groups = count / 5
        val rem = count % 5
        val sb = StringBuilder()
        repeat(groups) { sb.append("||||/ ") }
        repeat(rem) { sb.append("|") }
        return sb.toString().trim()
    }
}
