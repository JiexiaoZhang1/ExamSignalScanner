package com.examguard.signalscanner.scanner

internal object BleTargetMatcher {
    fun matches(
        targetAddress: String,
        targetName: String,
        targetAdvertisement: String,
        candidateAddress: String,
        candidateName: String,
        candidateAdvertisement: String
    ): Boolean {
        if (candidateAddress.equals(targetAddress, ignoreCase = true)) return true

        val targetIsUnknown = targetName.isBlank() || targetName.startsWith("<未知")
        if (!targetIsUnknown && candidateName.equals(targetName, ignoreCase = true)) return true

        return targetIsUnknown &&
            targetAdvertisement.isNotBlank() &&
            candidateAdvertisement.isNotBlank() &&
            advertisementLooksSame(targetAdvertisement, candidateAdvertisement)
    }

    fun advertisementLooksSame(targetAdvertisement: String, candidateAdvertisement: String): Boolean {
        val target = parseHexBytes(targetAdvertisement)
        val candidate = parseHexBytes(candidateAdvertisement)
        val size = minOf(target.size, candidate.size)
        if (size < 8) return false

        val samePositions = (0 until size).count { target[it] == candidate[it] }
        if (samePositions >= (size * 0.82f).toInt()) return true

        val targetTokens = target.take(32).toSet()
        val candidateTokens = candidate.take(32).toSet()
        val common = targetTokens.intersect(candidateTokens).size
        val union = targetTokens.union(candidateTokens).size.coerceAtLeast(1)
        return common.toFloat() / union >= 0.72f
    }

    private fun parseHexBytes(value: String): List<String> {
        return value
            .trim()
            .split(Regex("\\s+"))
            .mapNotNull { token ->
                val clean = token.uppercase()
                clean.takeIf { it.length == 2 && it.all { char -> char in '0'..'9' || char in 'A'..'F' } }
            }
    }
}
