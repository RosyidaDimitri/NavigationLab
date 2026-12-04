package com.example.navigationlab.ui.location

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.provider.Settings
import android.location.LocationManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.location.LocationManagerCompat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun LocationScreen(
    viewModel: LocationViewModel
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsState()

    val locationManager = remember {
        context.getSystemService(
            LocationManager::class.java
        )
    }

    fun hasFinePermission(): Boolean {
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
    }

    fun hasCoarsePermission(): Boolean {
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
    }

    var isLocationEnabled by remember {
        mutableStateOf(
            LocationManagerCompat.isLocationEnabled(locationManager)
        )
    }

    val settingsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) {
        isLocationEnabled =
            LocationManagerCompat.isLocationEnabled(locationManager)

        if (
            isLocationEnabled &&
            (hasFinePermission() || hasCoarsePermission())
        ) {
            viewModel.refreshLocation()
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val fineGranted =
            permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true

        val coarseGranted =
            permissions[Manifest.permission.ACCESS_COARSE_LOCATION] == true

        if (fineGranted || coarseGranted) {
            isLocationEnabled =
                LocationManagerCompat.isLocationEnabled(locationManager)

            if (isLocationEnabled) {
                viewModel.refreshLocation()
            }
        }
    }

    fun requestLocation() {
        if (!hasFinePermission() && !hasCoarsePermission()) {
            permissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        } else {
            isLocationEnabled =
                LocationManagerCompat.isLocationEnabled(locationManager)

            if (isLocationEnabled) {
                viewModel.refreshLocation()
            }
        }
    }

    val permissionStatus = when {
        hasFinePermission() -> "Precise Location"
        hasCoarsePermission() -> "Approximate Location"
        else -> "Permission belum diberikan"
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "Location Services",
            style = MaterialTheme.typography.headlineMedium
        )

        Text("Status Permission: $permissionStatus")

        Text(
            text = if (isLocationEnabled) {
                "Status Location Services: Aktif"
            } else {
                "Status Location Services: Tidak Aktif"
            },
            color = if (isLocationEnabled) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.error
            }
        )

        if (!isLocationEnabled) {
            Text(
                text = "Layanan lokasi perangkat belum aktif. " +
                        "Aktifkan lokasi melalui pengaturan perangkat.",
                color = MaterialTheme.colorScheme.error
            )

            Button(
                onClick = {
                    settingsLauncher.launch(
                        Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS)
                    )
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Aktifkan Location Services")
            }
        }

        Button(
            onClick = { requestLocation() },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Ambil Lokasi Saya")
        }

        Spacer(modifier = Modifier.height(8.dp))

        when (val state = uiState) {
            is LocationUiState.Idle -> {
                Text("Tekan tombol untuk mengambil lokasi perangkat.")
            }

            is LocationUiState.Loading -> {
                CircularProgressIndicator()
                Text("Sedang mengambil lokasi...")
            }

            is LocationUiState.Success -> {
                Text(
                    text = "Lokasi berhasil diperoleh!",
                    style = MaterialTheme.typography.titleMedium
                )

                Text("Latitude: ${state.location.latitude}")
                Text("Longitude: ${state.location.longitude}")

                Text(
                    "Accuracy: ${
                        state.location.accuracy?.let { "$it meter" }
                            ?: "Tidak tersedia"
                    }"
                )

                val formattedTime = remember(state.updatedAt) {
                    SimpleDateFormat(
                        "dd-MM-yyyy HH:mm:ss",
                        Locale.getDefault()
                    ).format(Date(state.updatedAt))
                }

                Text("Terakhir diperbarui: $formattedTime")

                OutlinedButton(
                    onClick = { requestLocation() },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Perbarui Lokasi")
                }
            }

            is LocationUiState.Error -> {
                Text(
                    text = "Terjadi kesalahan: ${state.message}",
                    color = MaterialTheme.colorScheme.error
                )

                if (!hasFinePermission() && !hasCoarsePermission()) {
                    Text("Izin lokasi diperlukan untuk mengambil lokasi.")

                    Button(
                        onClick = { requestLocation() }
                    ) {
                        Text("Minta Izin Lagi")
                    }
                } else if (!isLocationEnabled) {
                    Text("Aktifkan layanan lokasi terlebih dahulu.")
                } else {
                    OutlinedButton(
                        onClick = { requestLocation() }
                    ) {
                        Text("Coba Lagi")
                    }
                }
            }
        }

        if (!hasFinePermission() && !hasCoarsePermission()) {
            Text(
                text = "Aplikasi belum memiliki izin lokasi.",
                color = MaterialTheme.colorScheme.error
            )
        }
    }
}
