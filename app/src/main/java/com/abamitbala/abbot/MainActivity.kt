package com.abamitbala.abbot

import android.app.Activity
import android.content.Intent
import android.media.projection.MediaProjectionManager
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.abamitbala.abbot.capture.FloatingOverlayService
import com.abamitbala.abbot.capture.ScreenCaptureService

class MainActivity : ComponentActivity() {

    private val captureLauncher =
        registerForActivityResult(
            ActivityResultContracts.StartActivityForResult()
        ) { result ->

            if (result.resultCode == Activity.RESULT_OK &&
                result.data != null
            ) {
                val serviceIntent = Intent(
                    this,
                    ScreenCaptureService::class.java
                ).apply {
                    putExtra(
                        ScreenCaptureService.EXTRA_RESULT_CODE,
                        result.resultCode
                    )
                    putExtra(
                        ScreenCaptureService.EXTRA_RESULT_DATA,
                        result.data
                    )
                }

                try {
                    ContextCompat.startForegroundService(
                        this,
                        serviceIntent
                    )

                    Toast.makeText(
                        this,
                        "Screen Capture permission granted.",
                        Toast.LENGTH_LONG
                    ).show()

                } catch (e: Exception) {
                    Toast.makeText(
                        this,
                        "Service start failed: ${e.message}",
                        Toast.LENGTH_LONG
                    ).show()
                }

            } else {
                Toast.makeText(
                    this,
                    "Screen Capture permission was not granted.",
                    Toast.LENGTH_LONG
                ).show()
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            ABBotScreen(
                onStartFloating = { startFloating() },
                onEnableCapture = { requestScreenCapture() }
            )
        }
    }

    private fun startFloating() {
        if (Settings.canDrawOverlays(this)) {

            startService(
                Intent(
                    this,
                    FloatingOverlayService::class.java
                )
            )

        } else {

            startActivity(
                Intent(
                    Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    Uri.parse("package:$packageName")
                )
            )
        }
    }

    private fun requestScreenCapture() {
        val manager = getSystemService(
            MEDIA_PROJECTION_SERVICE
        ) as MediaProjectionManager

        captureLauncher.launch(
            manager.createScreenCaptureIntent()
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ABBotScreen(
    onStartFloating: () -> Unit,
    onEnableCapture: () -> Unit
) {

    var symbol by remember {
        mutableStateOf("EUR/USD")
    }

    var horizon by remember {
        mutableIntStateOf(1)
    }

    val symbols = listOf(
        "EUR/USD",
        "GBP/USD",
        "USD/JPY",
        "AUD/USD",
        "BTC/USDT",
        "ETH/USDT"
    )

    MaterialTheme {

        Scaffold(
            topBar = {
                TopAppBar(
                    title = {
                        Text("AB BOT • Screen Vision")
                    }
                )
            }

        ) { pad ->

            LazyColumn(
                modifier = Modifier
                    .padding(pad)
                    .padding(16.dp),

                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {

                item {
                    Text(
                        "Floating System",
                        style = MaterialTheme.typography.titleMedium
                    )

                    Button(
                        onClick = onStartFloating,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Start Floating Panel")
                    }
                }

                item {
                    Text(
                        "Screen Capture",
                        style = MaterialTheme.typography.titleMedium
                    )

                    Button(
                        onClick = onEnableCapture,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Enable Screen Capture")
                    }
                }

                item {
                    Text(
                        "After granting permission, switch to Quotex " +
                            "and press ANALYZE on the floating panel."
                    )
                }

                item {
                    Text(
                        "Market",
                        style = MaterialTheme.typography.titleMedium
                    )
                }

                item {
                    var expanded by remember {
                        mutableStateOf(false)
                    }

                    ExposedDropdownMenuBox(
                        expanded = expanded,
                        onExpandedChange = {
                            expanded = !expanded
                        }
                    ) {

                        OutlinedTextField(
                            value = symbol,
                            onValueChange = {},
                            readOnly = true,
                            label = {
                                Text("Select market")
                            },
                            modifier = Modifier
                                .menuAnchor()
                                .fillMaxWidth()
                        )

                        ExposedDropdownMenu(
                            expanded = expanded,
                            onDismissRequest = {
                                expanded = false
                            }
                        ) {

                            symbols.forEach { market ->

                                DropdownMenuItem(
                                    text = {
                                        Text(market)
                                    },
                                    onClick = {
                                        symbol = market
                                        expanded = false
                                    }
                                )
                            }
                        }
                    }
                }

                item {
                    Text("Forecast horizon")
                }

                item {
                    Row(
                        horizontalArrangement =
                            Arrangement.spacedBy(8.dp)
                    ) {

                        FilterChip(
                            selected = horizon == 1,
                            onClick = {
                                horizon = 1
                            },
                            label = {
                                Text("1 minute")
                            }
                        )

                        FilterChip(
                            selected = horizon == 5,
                            onClick = {
                                horizon = 5
                            },
                            label = {
                                Text("5 minutes")
                            }
                        )
                    }
                }

                item {
                    HorizontalDivider()
                    Text(
                        "Current stage: Screen capture and OCR. " +
                            "OCR reads visible text only. " +
                            "It does not generate a verified trading signal.",
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        }
    }
}
