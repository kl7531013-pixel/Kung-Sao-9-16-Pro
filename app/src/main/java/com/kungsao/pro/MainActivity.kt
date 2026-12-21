
package com.kungsao.pro

import android.net.Uri
import android.provider.OpenableColumns
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Subtitles
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val Ink = Color(0xFF100B1C)
private val Panel = Color(0xFF211632)
private val Purple = Color(0xFFB66BFF)
private val Cyan = Color(0xFF63E6E2)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            KungSaoScreen()
        }
    }
}

@Composable
fun KungSaoScreen() {
    val context = LocalContext.current
    var videoUri by remember { mutableStateOf<Uri?>(null) }
    var videoName by remember {
        mutableStateOf("មិនទាន់ជ្រើសរើសវីដេអូ")
    }
    var serverUrl by remember {
        mutableStateOf("https://YOUR-SERVER.onrender.com")
    }
    var blur by remember { mutableFloatStateOf(98f) }
    var recognition by remember { mutableFloatStateOf(80f) }
    var overlayHeight by remember { mutableFloatStateOf(10f) }
    var status by remember { mutableStateOf("រង់ចាំវីដេអូ") }
    var showServer by remember { mutableStateOf(false) }

    val picker = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            videoUri = uri
            videoName = runCatching {
                context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                    if (cursor.moveToFirst()) cursor.getString(0) else null
                }
            }.getOrNull() ?: uri.lastPathSegment ?: "វីដេអូដែលបានជ្រើសរើស"
            status = "បានជ្រើសរើសវីដេអូរួចរាល់"
        }
    }

    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = Purple,
            secondary = Cyan,
            background = Ink,
            surface = Panel
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(Ink, Color(0xFF241238), Ink)
                    )
                )
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Column {
                Text(
                    "🎬 KUNG SAO",
                    color = Cyan,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    "កាត់វីដេអូ 9:16 ពេញ Pro",
                    color = Color.White,
                    fontSize = 25.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    "Khmer AI Video Studio • Android",
                    color = Color.LightGray,
                    fontSize = 12.sp
                )
            }

            Card(
                colors = CardDefaults.cardColors(
                    containerColor = Panel
                ),
                shape = RoundedCornerShape(22.dp)
            ) {
                Column(
                    Modifier.padding(14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        Modifier
                            .fillMaxWidth(0.66f)
                            .aspectRatio(9f / 16f)
                            .background(
                                Color(0xFF090710),
                                RoundedCornerShape(16.dp)
                            )
                            .border(
                                1.dp,
                                Purple,
                                RoundedCornerShape(16.dp)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                Icons.Default.Movie,
                                null,
                                tint = Purple,
                                modifier = Modifier.size(42.dp)
                            )
                            Text(
                                if (videoUri == null)
                                    "PREVIEW 9:16"
                                else
                                    "វីដេអូបានជ្រើសរើស",
                                color = Color.White
                            )
                            Text(
                                "9:16 FULL SCREEN",
                                color = Cyan,
                                fontSize = 10.sp
                            )
                        }
                    }

                    Text(
                        videoName,
                        color = Color.LightGray,
                        fontSize = 12.sp,
                        maxLines = 1
                    )

                    Button(
                        onClick = {
                            picker.launch("video/*")
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.CloudUpload, null)
                        Spacer(Modifier.width(8.dp))
                        Text("ជ្រើសរើសវីដេអូ")
                    }
                }
            }

            Card(
                colors = CardDefaults.cardColors(
                    containerColor = Panel
                ),
                shape = RoundedCornerShape(20.dp)
            ) {
                Column(
                    Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Default.Subtitles,
                            null,
                            tint = Cyan
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            "បកប្រែ និងសំឡេងខ្មែរ",
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Text(
                        "ភាសាដែលត្រូវស្គាល់៖ ចិន • អង់គ្លេស • ថៃ • វៀតណាម • ជប៉ុន",
                        color = Color.LightGray,
                        fontSize = 12.sp
                    )

                    Text("ព្រិលអក្សរដើម: ${blur.toInt()}%", color = Color.White)
                    Slider(
                        value = blur,
                        onValueChange = { blur = it },
                        valueRange = 0f..100f
                    )

                    Text("ល្បឿនស្គាល់អក្សរ: ${recognition.toInt()}%", color = Color.White)
                    Slider(
                        value = recognition,
                        onValueChange = { recognition = it },
                        valueRange = 10f..100f
                    )

                    Text("កម្ពស់អក្សរខ្មែរ: ${overlayHeight.toInt()}%", color = Color.White)
                    Slider(
                        value = overlayHeight,
                        onValueChange = { overlayHeight = it },
                        valueRange = 4f..30f
                    )

                    Button(
                        onClick = {
                            status = if (videoUri == null)
                                "សូមជ្រើសរើសវីដេអូជាមុន"
                            else
                                "មុខងារបកប្រែត្រូវការភ្ជាប់ Server"
                        },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Purple
                        )
                    ) {
                        Text("✨ បង្កើតសំឡេងខ្មែរ និងអក្សរខ្មែរស្វ័យប្រវត្តិ")
                    }

                    OutlinedButton(
                        onClick = {
                            status = "មុខងារទាញពី Server ត្រូវការភ្ជាប់ Server"
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("☁️ ទាញពី Server")
                    }

                    OutlinedButton(
                        onClick = {
                            status = "មុខងារដាក់ SRT មិនទាន់បានបង្កើត"
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("📥 ដាក់ .SRT")
                    }

                    Text(status, color = Cyan, fontSize = 12.sp)
                }
            }

            Card(
                colors = CardDefaults.cardColors(
                    containerColor = Panel
                ),
                shape = RoundedCornerShape(20.dp)
            ) {
                Column(
                    Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Tune, null, tint = Cyan)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            "ការកំណត់ Server",
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    OutlinedButton(
                        onClick = { showServer = !showServer },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            if (showServer) "លាក់"
                            else "កំណត់ URL Server"
                        )
                    }

                    if (showServer) {
                        OutlinedTextField(
                            value = serverUrl,
                            onValueChange = { serverUrl = it },
                            label = { Text("Server URL") },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true
                        )

                        Text(
                            "កុំដាក់ Gemini API Key នៅក្នុង APK។ រក្សា Key នៅ Server ដើម្បីការពារសុវត្ថិភាព។",
                            color = Color.LightGray,
                            fontSize = 11.sp
                        )
                    }
                }
            }

            Text(
                "Version 1.0 • Project starter",
                color = Color.Gray,
                fontSize = 11.sp,
                modifier = Modifier.align(Alignment.CenterHorizontally)
            )
        }
    }
}
