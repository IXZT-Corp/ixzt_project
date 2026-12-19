package com.example.core

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay

/**
 * Debounce utilitas untuk pencarian di sisi klien.
 * Menunda eksekusi [onQuery] hingga [delayMs] milidetik setelah pemanggilan terakhir.
 * Jika pemanggilan baru datang sebelum jeda selesai, timer sebelumnya dibatalkan.
 */
class SearchDebouncer private constructor(
    private val scope: CoroutineScope,
    private val delayMs: Long,
    private val onQuery: (String) -> Unit
) {
    private var job: Job? = null

    fun submit(query: String) {
        job?.cancel()
        job = scope.launch {
            delay(delayMs)
            if (!job!!.isCancelled) {
                onQuery(query)
            }
        }
    }

    fun cancel() {
        job?.cancel()
        job = null
    }

    companion object {
        fun create(
            scope: CoroutineScope,
            delayMs: Long = 300,
            onQuery: (String) -> Unit
        ): SearchDebouncer =
            SearchDebouncer(scope, delayMs, onQuery)
    }
}
