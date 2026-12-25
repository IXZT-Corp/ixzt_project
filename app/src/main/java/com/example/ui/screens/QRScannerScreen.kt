package com.example.ui.screens

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.util.Size
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.core.content.ContextCompat
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.FlashOff
import androidx.compose.material.icons.rounded.FlashOn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.ui.viewmodel.QRScannerViewModel
import com.example.ui.viewmodel.ScannerState
import com.google.firebase.auth.FirebaseAuth

@Composable
fun QRScannerScreen(
    onProfileScanned: (username: String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val palette = MaterialTheme.colorScheme
    val qrVm: QRScannerViewModel = viewModel(factory = viewModelFactory {
        initializer { QRScannerViewModel(FirebaseAuth.getInstance().currentUser?.uid ?: "") }
    })

    var cameraPermissionGranted by remember { mutableStateOf(false) }
    var showErrorDialog by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf("") }
    var isFlashOn by remember { mutableStateOf(false) }

    val requestPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        cameraPermissionGranted = granted
        if (!granted) {
            errorMessage = "Izin kamera ditolak. Tidak dapat memindai QR Code."
            showErrorDialog = true
        }
    }

    // Check initial permission state
    if (ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
        cameraPermissionGranted = true
    }

    LaunchedEffect(Unit) {
        qrVm.scannerState.collect { state ->
            when (state) {
                is ScannerState.Error -> {
                    errorMessage = state.message
                    showErrorDialog = true
                }
                is ScannerState.Scanning -> {
                    val result = state.lastValidResult
                    if (result != null && result.isValidProfileUrl && result.username != null) {
                        onProfileScanned(result.username)
                    }
                }
                ScannerState.PermissionDenied -> {
                    errorMessage = "Izin kamera diperlukan untuk memindai QR Code."
                    showErrorDialog = true
                }
                else -> { /* Idle, FlashOn, FlashOff */ }
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Pindai QR Code") },
                navigationIcon = {
                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Tutup",
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = {
                            isFlashOn = !isFlashOn
                            qrVm.toggleFlash(qrVm.scannerState.value)
                        }
                    ) {
                        Icon(
                            imageVector = if (isFlashOn) Icons.Rounded.FlashOn else Icons.Rounded.FlashOff,
                            contentDescription = if (isFlashOn) "Matikan lampu linier" else "Nyalakan lampu linier",
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(Color.Black)
        ) {
            if (cameraPermissionGranted) {
                CameraPreview(
                    modifier = Modifier.fillMaxSize(),
                    context = context,
                    qrVm = qrVm
                )

                // Scanning frame overlay
                Box(
                    modifier = Modifier
                        .size(280.dp)
                        .align(Alignment.Center)
                        .border(2.dp, Color.Green, RoundedCornerShape(8.dp))
                )

                // Corner markers for scanning frame
                ScanningFrame(
                    modifier = Modifier
                        .size(300.dp)
                        .align(Alignment.Center)
                )

                // Flashlight button (bottom right)
                Box(
                    modifier = Modifier
                        .align(alignment = androidx.compose.ui.Alignment.BottomEnd)
                        .padding(20.dp)
                ) {
                    IconButton(
                        onClick = {
                            isFlashOn = !isFlashOn
                            qrVm.toggleFlash(qrVm.scannerState.value)
                        },
                        colors = IconButtonDefaults.iconButtonColors(
                            containerColor = Color.White.copy(alpha = 0.2f)
                        )
                    ) {
                        Icon(
                            imageVector = if (isFlashOn) Icons.Rounded.FlashOn else Icons.Rounded.FlashOff,
                            contentDescription = if (isFlashOn) "Flash on" else "Flash off",
                            tint = Color.White
                        )
                    }
                }

                // Status hint (bottom center)
                Box(
                    modifier = Modifier
                        .align(alignment = androidx.compose.ui.Alignment.BottomCenter)
                        .padding(bottom = 40.dp)
                ) {
                    Text(
                        text = "Arahkan kamera ke QR Code profil iXZT",
                        color = Color.White,
                        fontSize = 14.sp,
                        modifier = Modifier
                            .padding(horizontal = 16.dp, vertical = 8.dp)
                            .background(Color.Black.copy(alpha = 0.6f))
                            .clip(RoundedCornerShape(20.dp))
                    )
                }
            } else {
                // Permission not granted
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black)
                        .padding(32.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = Icons.Default.CameraAlt,
                        contentDescription = "Kamera",
                        tint = Color.White,
                        modifier = Modifier.size(64.dp)
                    )
                    Spacer(modifier = Modifier.size(16.dp))
                    Text(
                        text = "Izin Kamera Diperlukan",
                        color = Color.White,
                        fontSize = 18.sp,
                        fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.size(16.dp))
                    Text(
                        text = "iXZT perlu mengakses kamera untuk memindai QR Code profil.",
                        color = Color.White.copy(alpha = 0.7f),
                        fontSize = 14.sp
                    )
                    Spacer(modifier = Modifier.size(24.dp))
                    Button(
                        onClick = {
                            requestPermissionLauncher.launch(Manifest.permission.CAMERA)
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color.Green
                        )
                    ) {
                        Text("Berikan Izin Kamera", color = Color.Black)
                    }
                }
            }
        }
    }

    AlertDialog(
        onDismissRequest = { showErrorDialog = false },
        title = { Text("Peringatan", style = MaterialTheme.typography.titleMedium) },
        text = { Text(errorMessage) },
        confirmButton = {
            Button(
                onClick = { showErrorDialog = false },
                colors = ButtonDefaults.buttonColors(containerColor = palette.primary)
            ) {
                Text("Oke")
            }
        }
    )
}

@Composable
private fun CameraPreview(
    modifier: Modifier = Modifier,
    context: Context,
    qrVm: QRScannerViewModel
) {
    var cameraProvider by remember { mutableStateOf<ProcessCameraProvider?>(null) }

    AndroidView(
        factory = { ctx ->
            PreviewView(ctx).apply {
                layoutParams = android.view.ViewGroup.LayoutParams(
                    android.view.ViewGroup.LayoutParams.MATCH_PARENT,
                    android.view.ViewGroup.LayoutParams.MATCH_PARENT
                )
            }
        },
        modifier = modifier,
        update = { previewView ->
            if (cameraProvider == null) {
                val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
                cameraProviderFuture.addListener({
                    val provider = cameraProviderFuture.get()
                    cameraProvider = provider
                    bindCameraUseCases(provider, context, qrVm, previewView)
                }, androidx.core.content.ContextCompat.getMainExecutor(context))
            }
        }
    )
}

private fun bindCameraUseCases(
    cameraProvider: ProcessCameraProvider,
    context: Context,
    qrVm: QRScannerViewModel,
    previewView: PreviewView
) {
    val preview = Preview.Builder().build()
    preview.setSurfaceProvider(previewView.surfaceProvider)

    val cameraSelector = CameraSelector.DEFAULT_BACK_CAMERA

    val imageAnalyzer = ImageAnalysis.Builder()
        .setTargetResolution(Size(1280, 720))
        .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
        .build()

    imageAnalyzer.setAnalyzer(
        androidx.core.content.ContextCompat.getMainExecutor(context),
        qrVm.getAnalyzer()
    )

    try {
        cameraProvider.bindToLifecycle(
            androidx.lifecycle.ProcessLifecycleOwner.get(),
            cameraSelector,
            preview,
            imageAnalyzer
        )
    } catch (e: Exception) {
        // Binding will be retried on next recomposition
    }
}

@Composable
private fun ScanningFrame(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .border(2.dp, Color.Green, RoundedCornerShape(8.dp))
            .clip(RoundedCornerShape(8.dp))
    )
}
