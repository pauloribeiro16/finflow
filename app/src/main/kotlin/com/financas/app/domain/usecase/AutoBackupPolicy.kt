package com.financas.app.domain.usecase

import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

object AutoBackupPolicy {

    const val COPIES_TO_KEEP = 7
    const val MIN_INTERVAL_MS = 20L * 60 * 60 * 1000
    private val fileStamp = DateTimeFormatter.ofPattern("yyyy-MM-dd-HHmm")

    fun isDue(lastSuccessMs: Long, nowMs: Long): Boolean =
        lastSuccessMs <= 0L || nowMs < lastSuccessMs || nowMs - lastSuccessMs >= MIN_INTERVAL_MS

    fun fileName(moment: LocalDateTime): String = "Finflow-${moment.format(fileStamp)}.finflow"

    fun copiesToRemove(oldestFirst: List<String>, transactionCount: Int, highestCount: Int): List<String> =
        if (transactionCount * 2L < highestCount) emptyList() else oldestFirst.dropLast(COPIES_TO_KEEP)
}
