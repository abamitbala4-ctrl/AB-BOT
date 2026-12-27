package com.abamitbala.abbot

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.abamitbala.abbot.capture.FloatingOverlayService
import com.abamitbala.abbot.domain.*

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            ABBotScreen(
                onStartFloating = {
                    if (Settings.canDrawOverlays(this)) {
                        startService(
                            Intent(this, FloatingOverlayService::class.java)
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
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ABBotScreen(onStartFloating: () -> Unit) {

    var symbol by remember { mutableStateOf("EUR/USD") }
    var horizon by remember { mutableStateOf(1) }
    var result by remember { mutableStateOf<Forecast?>(null) }

    val symbols = listOf(
        "EUR/USD", "GBP/USD", "USD/JPY",
        "AUD/USD", "BTC/USDT", "ETH/USDT"
    )

    MaterialTheme {
        Scaffold(
            topBar = {
                TopAppBar(title = { Text("AB BOT • Screen Vision") })
            }
        ) { pad ->

            LazyColumn(
                Modifier.padding(pad).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {

                item {
                    Text("Floating System", style = MaterialTheme.typography.titleMedium)
                    Button(
                        onClick = onStartFloating,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Start Floating Panel")
                    }
                }

                item {
                    Text("Market", style = MaterialTheme.typography.titleMedium)
                }

                item {
                    var expanded by remember { mutableStateOf(false) }

                    ExposedDropdownMenuBox(
                        expanded = expanded,
                        onExpandedChange = { expanded = !expanded }
                    ) {
                        OutlinedTextField(
                            value = symbol,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Select market") },
                            modifier = Modifier.menuAnchor().fillMaxWidth()
                        )

                        ExposedDropdownMenu(
                            expanded = expanded,
                            onDismissRequest = { expanded = false }
                        ) {
                            symbols.forEach { s ->
                                DropdownMenuItem(
                                    text = { Text(s) },
                                    onClick = {
                                        symbol = s
                                        result = null
                                        expanded = false
                                    }
                                )
                            }
                        }
                    }
                }

                item { Text("Forecast horizon") }

                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = horizon == 1,
                            onClick = { horizon = 1 },
                            label = { Text("1 minute") }
                        )

                        FilterChip(
                            selected = horizon == 5,
                            onClick = { horizon = 5 },
                            label = { Text("5 minutes") }
                        )
                    }
                }

                item {
                    Button(
                        onClick = {
                            result = AdaptiveForecastEngine.analyze(
                                symbol,
                                DemoData.candles(),
                                horizon
                            )
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Analyze demo data")
                    }
                }

                item {
                    Text(
                        "Important: this build uses demo candles. " +
                            "It does not read Quotex or provide a live trading signal.",
                        color = MaterialTheme.colorScheme.error
                    )
                }

                result?.let { r ->
                    item { HorizontalDivider() }
                    item {
                        Text("DEMO RESULT", style = MaterialTheme.typography.titleLarge)
                    }
                    item { Text("Direction: ${r.direction}") }
                    item {
                        Text("Score: ${r.score}/100 • Confidence: ${r.confidence}%")
                    }
                    item { Text("Horizon: ${r.horizonMinutes} minute(s)") }
                    item { Text("Reason: ${r.reason}") }
                }
            }
        }
    }
}
