package com.example.pertemuan.Home.pertemuan_14

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.view.MenuItem
import android.view.View
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.OptIn
import androidx.appcompat.app.AppCompatActivity
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.ExperimentalGetImage
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.example.pertemuan.Home.pertemuan_10.NinthActivity
import com.example.pertemuan.Home.pertemuan_11.ElevenActivity
import com.example.pertemuan.Home.pertemuan_2.SecondActivity
import com.example.pertemuan.Home.pertemuan_4.FourthActivity
import com.example.pertemuan.Home.pertemuan_6.ProfileActivity
import com.example.pertemuan.Home.pertemuan_7.SevenActivity
import com.example.pertemuan.R
import com.example.pertemuan.databinding.ActivityQrScannerBinding
import com.google.mlkit.vision.barcode.BarcodeScannerOptions
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.common.InputImage
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors

class QrScannerActivity : AppCompatActivity() {

    private lateinit var binding: ActivityQrScannerBinding
    private lateinit var cameraExecutor: ExecutorService
    private var camera: Camera? = null
    private var isTorchEnabled = false
    private var isScanningPaused = false

    private val scanner by lazy {
        val options = BarcodeScannerOptions.Builder()
            .setBarcodeFormats(Barcode.FORMAT_QR_CODE)
            .build()
        BarcodeScanning.getClient(options)
    }

    private val cameraPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            startCamera()
        } else {
            Toast.makeText(this, "Izin kamera diperlukan untuk memindai QR Code", Toast.LENGTH_LONG).show()
            finish()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        binding = ActivityQrScannerBinding.inflate(layoutInflater)
        setContentView(binding.root)

        ViewCompat.setOnApplyWindowInsetsListener(binding.main) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        setSupportActionBar(binding.toolbar)
        supportActionBar?.apply {
            title = "Scan QR Code"
            setDisplayHomeAsUpEnabled(true)
            setDisplayShowHomeEnabled(true)
            setHomeAsUpIndicator(R.drawable.ic_arrow_back)
        }

        cameraExecutor = Executors.newSingleThreadExecutor()

        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) ==
            PackageManager.PERMISSION_GRANTED
        ) {
            startCamera()
        } else {
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        }

        binding.btnToggleFlash.setOnClickListener {
            val cam = camera ?: return@setOnClickListener
            if (cam.cameraInfo.hasFlashUnit()) {
                isTorchEnabled = !isTorchEnabled
                cam.cameraControl.enableTorch(isTorchEnabled)
                binding.btnToggleFlash.text = if (isTorchEnabled) "Matikan Flash" else "Flash"
            } else {
                Toast.makeText(this, "Perangkat tidak memiliki flash", Toast.LENGTH_SHORT).show()
            }
        }

        binding.btnCopyResult.setOnClickListener {
            val resultText = binding.tvScanResult.text.toString()
            val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            clipboard.setPrimaryClip(ClipData.newPlainText("QR Result", resultText))
            Toast.makeText(this, "Hasil QR disalin ke clipboard", Toast.LENGTH_SHORT).show()
        }

        binding.btnRescan.setOnClickListener {
            isScanningPaused = false
            binding.tvScanResult.text = "Arahkan kamera ke QR Code..."
            binding.btnCopyResult.isEnabled = false
            binding.btnRescan.isEnabled = false
            binding.btnOpenAction.visibility = View.GONE
            binding.btnOpenAction.setOnClickListener(null)
        }
    }

    private fun startCamera() {
        val cameraProviderFuture = ProcessCameraProvider.getInstance(this)
        cameraProviderFuture.addListener({
            val cameraProvider = cameraProviderFuture.get()
            val preview = Preview.Builder().build().also {
                it.surfaceProvider = binding.previewView.surfaceProvider
            }

            val imageAnalyzer = ImageAnalysis.Builder()
                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                .build()
                .also { analysis ->
                    analysis.setAnalyzer(cameraExecutor) { imageProxy ->
                        processImageProxy(imageProxy)
                    }
                }

            try {
                cameraProvider.unbindAll()
                camera = cameraProvider.bindToLifecycle(
                    this,
                    CameraSelector.DEFAULT_BACK_CAMERA,
                    preview,
                    imageAnalyzer
                )
            } catch (e: Exception) {
                Toast.makeText(this, "Gagal membuka kamera: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }, ContextCompat.getMainExecutor(this))
    }

    @OptIn(ExperimentalGetImage::class)
    private fun processImageProxy(imageProxy: ImageProxy) {
        if (isScanningPaused) {
            imageProxy.close()
            return
        }

        val mediaImage = imageProxy.image
        if (mediaImage == null) {
            imageProxy.close()
            return
        }

        val image = InputImage.fromMediaImage(mediaImage, imageProxy.imageInfo.rotationDegrees)
        scanner.process(image)
            .addOnSuccessListener { barcodes ->
                val rawValue = barcodes.firstOrNull { !it.rawValue.isNullOrBlank() }?.rawValue
                if (rawValue != null && !isScanningPaused) {
                    isScanningPaused = true
                    runOnUiThread {
                        binding.tvScanResult.text = rawValue
                        binding.btnCopyResult.isEnabled = true
                        binding.btnRescan.isEnabled = true
                        configureActionButton(rawValue)
                    }
                }
            }
            .addOnCompleteListener {
                imageProxy.close()
            }
    }

    private fun configureActionButton(rawValue: String) {
        val trimmed = rawValue.trim()
        val lower = trimmed.lowercase()

        when {
            lower.startsWith("http://") || lower.startsWith("https://") || lower.startsWith("www.") -> {
                val url = if (lower.startsWith("www.")) "https://$trimmed" else trimmed
                binding.btnOpenAction.text = "Buka Link"
                binding.btnOpenAction.visibility = View.VISIBLE
                binding.btnOpenAction.setOnClickListener {
                    try {
                        startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                    } catch (e: Exception) {
                        Toast.makeText(this, "Tidak dapat membuka link", Toast.LENGTH_SHORT).show()
                    }
                }
            }
            else -> {
                val targetIntent = resolveInternalRoute(lower)
                if (targetIntent != null) {
                    binding.btnOpenAction.text = "Buka Halaman: $trimmed"
                    binding.btnOpenAction.visibility = View.VISIBLE
                    binding.btnOpenAction.setOnClickListener {
                        startActivity(targetIntent)
                    }
                } else {
                    binding.btnOpenAction.visibility = View.GONE
                    binding.btnOpenAction.setOnClickListener(null)
                }
            }
        }
    }

    private fun resolveInternalRoute(keyword: String): Intent? {
        return when (keyword) {
            "profil", "profile" -> Intent(this, ProfileActivity::class.java)
            "camera", "capture" -> Intent(this, CameraCaptureActivity::class.java)
            "qr", "qr_generator", "generator" -> Intent(this, QrGeneratorActivity::class.java)
            "pertemuan2", "pertemuan_2" -> Intent(this, SecondActivity::class.java)
            "pertemuan4", "pertemuan_4" -> Intent(this, FourthActivity::class.java).apply {
                putExtra("name", "Politeknik Caltex Riau")
                putExtra("from", "Rumbai")
                putExtra("age", 25)
            }
            "pertemuan7", "pertemuan_7" -> Intent(this, SevenActivity::class.java)
            "pertemuan9", "pertemuan_9", "pertemuan10", "pertemuan_10" -> Intent(this, NinthActivity::class.java)
            "pertemuan11", "pertemuan_11" -> Intent(this, ElevenActivity::class.java)
            else -> null
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        cameraExecutor.shutdown()
        scanner.close()
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        return when (item.itemId) {
            android.R.id.home -> {
                onBackPressedDispatcher.onBackPressed()
                true
            }
            else -> super.onOptionsItemSelected(item)
        }
    }
}
