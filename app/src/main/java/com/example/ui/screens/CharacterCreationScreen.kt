package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.HunterClass
import com.example.ui.components.ArcaneCard
import com.example.ui.components.SectionHeader
import com.example.ui.theme.*

@Composable
fun CharacterCreationScreen(
    isBusy: Boolean,
    errorMessage: String?,
    onCreate: (String, HunterClass) -> Unit
) {
    var hunterName by remember { mutableStateOf("") }
    var selectedClass by remember { mutableStateOf(HunterClass.SHADOW_BLADE) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(VoidObsidian, AbyssSlate, VoidObsidian)))
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 20.dp, vertical = 16.dp)
                .widthIn(max = 560.dp)
                .align(Alignment.TopCenter)
        ) {
            SectionHeader(
                title = "Hunter Registration",
                subtitle = "Hunter Association — Register your combat identity to enter the online realm",
                icon = Icons.Default.PersonAdd
            )
            Spacer(Modifier.height(16.dp))

            OutlinedTextField(
                value = hunterName,
                onValueChange = { hunterName = it.take(24) },
                label = { Text("Hunter Name (2–24 characters)") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().testTag("hunter_name_input")
            )
            Spacer(Modifier.height(16.dp))

            Text("CHOOSE COMBAT CLASS", style = MaterialTheme.typography.labelMedium, color = RiftCyan)
            Spacer(Modifier.height(8.dp))

            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(HunterClass.entries) { hClass ->
                    val selected = hClass == selectedClass
                    ArcaneCard(
                        borderColor = if (selected) MonarchViolet else BorderArcane,
                        onClick = { selectedClass = hClass },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(hClass.displayName, style = MaterialTheme.typography.titleLarge, color = InkPrimary)
                                Text(
                                    "${hClass.weaponType}  •  Primary: ${hClass.primaryStat}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (selected) MonarchVioletGlow else InkSecondary
                                )
                            }
                            if (selected) {
                                Icon(Icons.Default.CheckCircle, contentDescription = "Selected class", tint = MonarchVioletGlow)
                            }
                        }
                    }
                }
            }

            if (errorMessage != null) {
                Spacer(Modifier.height(8.dp))
                Text(errorMessage, style = MaterialTheme.typography.bodySmall, color = MythicCrimson)
            }

            Spacer(Modifier.height(14.dp))
            Button(
                onClick = { onCreate(hunterName, selectedClass) },
                enabled = hunterName.trim().length >= 2 && !isBusy,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MonarchViolet, contentColor = InkOnViolet),
                modifier = Modifier.fillMaxWidth().height(54.dp).testTag("create_hunter_button")
            ) {
                if (isBusy) {
                    CircularProgressIndicator(modifier = Modifier.size(22.dp), color = InkOnViolet, strokeWidth = 2.dp)
                } else {
                    Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("AWAKEN & ENTER WORLD", style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}
