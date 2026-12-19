package com.example.ui.viewmodel

import android.util.Size
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import androidx.lifecycle.ViewModel
import com.google.mlkit.vision.barcode.Barcode
import com.google.mlkit.vision.barcode.BarcodeScanner
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.BarcodeScannerOptions
import com.google.mlkit.vision.barcode.common.BarcodeFormat
import com.google.mlkit.vision.common.InputImage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.concurrent.ConcurrentHashMap

private const val TAG = "QRScannerVM"

private val QR_URL_PATTERN = Regex("""^https://ixzt\.com/u/@[a-z0-9._]+$|^https://ixzt\.app/u/@[a-z0-9._]+$|^ixzt://u/@[a-z0-9._]+$""")

data class ScanResult(
    val rawValue: String,
    val isValidProfileUrl: Boolean,
    val username: String?,
    val error: String?
)

sealed class ScannerState {
    object Idle : ScannerState()
    data class Scanning(val lastValidResult: ScanResult?) : ScannerState()
    data class FlashOn(val lastValidResult: ScanResult?) : ScannerState()
    data class FlashOff(val lastValidResult: ScanResult?) : ScannerState()
    data class Error(val message: String) : ScannerState()
    data class PermissionDenied : ScannerState()
}

class QRScannerViewModel(
    private val currentUserId: String
) : ViewModel() {

    private val scanner: BarcodeScanner = BarcodeScanning.getClient(
        BarcodeScannerOptions.Builder()
            .setBarcodeFormats(BarcodeFormat.QR_CODE)
            .build()
    )

    private val _scannerState = MutableStateFlow(ScannerState.Idle)
    val scannerState: StateFlow<ScannerState> = _scannerState.asStateFlow()

    private val _scanResult = MutableStateFlow<ScanResult?>(null)
    val scanResult: StateFlow<ScanResult?> = _scanResult.asStateFlow()

    // Debounce: track last processed QR value + timestamp to avoid repeated processing
    private val lastProcessed = ConcurrentHashMap<String, Long>()
    private val DEBOUNCE_MS = 3000L

    private val imageAnalysis = object : ImageAnalysis.Analyzer {
        override fun analyze(imageProxy: ImageProxy) {
            val startTime = System.currentTimeMillis()
            var mediaImage = imageProxy.image
            if (mediaImage == null) {
                imageProxy.close()
                return
            }

            val image = InputImage.fromMediaImage(mediaImage, imageProxy.imageInfo.rotationDegrees)
            scanner.process(image)
                .addOnSuccessListener { barcodes ->
                    if (barcodes.isNotEmpty()) {
                        val barcode = barcodes.firstOrNull { it.format == BarcodeFormat.QR_CODE }
                        if (barcode != null) {
                            val rawValue = barcode.rawValue ?: return
                            processQrResult(rawValue)
                        }
                    }
                    imageProxy.close()
                }
                .addOnFailureListener { e ->
                    imageProxy.close()
                }
        }
    }

    private fun processQrResult(rawValue: String) {
        val now = System.currentTimeMillis()
        val lastTime = lastProcessed[rawValue]
        if (lastTime != null && now - lastTime < DEBOUNCE_MS) {
            return
        }
        lastProcessed[rawValue] = now

        // Clean old entries (keep map small)
        if (lastProcessed.size > 100) {
            lastProcessed.keys().removeIf { key ->
                now - (lastProcessed[key] ?: 0L) > 60000L
            }
        }

        val result = validateQrResult(rawValue)

        viewModelScope.launch {
            _scanResult.value = result
            when {
                result.isValidProfileUrl && result.username != null && result.username != currentUserId ->
                    _scannerState.value = ScannerState.Scanning(result)
                else ->
                    _scannerState.value = ScannerState.Error(result.error ?: "QR Code tidak valid.")
            }
        }
    }

    private fun validateQrResult(rawValue: String): ScanResult {
        val trimmed = rawValue.trim()
        val matchResult = QR_URL_PATTERN.find(trimmed)

        if (matchResult != null) {
            val url = matchResult.value
            val username = extractUsername(url)
            if (username != null && username.isNotBlank()) {
                return ScanResult(
                    rawValue = trimmed,
                    isValidProfileUrl = true,
                    username = username,
                    error = null
                )
            }
        }

        return ScanResult(
            rawValue = trimmed,
            isValidProfileUrl = false,
            username = null,
            error = "Format QR Code tidak dikenali. Silakan scan ulang."
        )
    }

    private fun extractUsername(url: String): String? {
        return when {
            url.contains("ixzt.app/u/@") ->
                url.substringAfterLast("@").trim().takeIf { it.isNotEmpty() }
            url.contains("ixzt.com/u/@") ->
                url.substringAfterLast("@").trim().takeIf { it.isNotEmpty() }
            url.contains("ixzt://u/@") ->
                url.substringAfterLast("@").trim().takeIf { it.isNotEmpty() }
            else -> null
        }
    }

    fun toggleFlash(currentState: ScannerState): ScannerState {
        return when (currentState) {
            is ScannerState.FlashOn -> ScannerState.FlashOff(currentState.lastValidResult)
            is ScannerState.FlashOff -> ScannerState.FlashOn(currentState.lastValidResult)
            is ScannerState.Scanning -> ScannerState.FlashOn(currentState.lastValidResult)
            else -> ScannerState.FlashOn(null)
        }
    }

    fun clearResult() {
        _scanResult.value = null
        lastProcessed.clear()
    }

    fun getAnalyzer(): ImageAnalysis.Analyzer = imageAnalysis

    override fun onCleared() {
        super.onCleared()
        scanner.close()
        lastProcessed.clear()
    }
}
