
package com.kungsao.pro

import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            KungSaoApp()
        }
    }
}

@Composable
fun KungSaoApp() {
    val purple = Color(0xFF171126)
    val cyan = Color(0xFF00E5FF)

    var serverUrl by remember {
        mutableStateOf("https://kung-sao-9-16-pro.onrender.com")
    }
    var sourceLanguage by remember { mutableStateOf("Chinese") }
    var inputText by remember { mutableStateOf("") }
    var translatedText by remember { mutableStateOf("") }
    var status by remember { mutableStateOf("ត្រៀមរួចរាល់") }
    var selectedVideo by remember { mutableStateOf<Uri?>(null) }
    var busy by remember { mutableStateOf(false) }
    var blur by remember { mutableFloatStateOf(50f) }
    var subtitleHeight by remember { mutableFloatStateOf(50f) }

    val videoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        selectedVideo = uri
        if (uri != null) status = "បានជ្រើសរើសវីដេអូរួចរាល់"
    }

    val client = remember { OkHttpClient() }

    fun translate() {
        if (inputText.isBlank()) {
            status = "សូមបញ្ចូលអត្ថបទជាមុន"
            return
        }

        busy = true
        status = "កំពុងបកប្រែ..."
        translatedText = ""

        Thread {
            try {
                val json = JSONObject().apply {
                    put("text", inputText)
                    put("sourceLanguage", sourceLanguage)
                }

                val body = json.toString().toRequestBody(
                    "application/json; charset=utf-8".toMediaType()
                )

                val request = Request.Builder()
                    .url("${serverUrl.trimEnd('/')}/api/translate")
                    .post(body)
                    .build()

                client.newCall(request).execute().use { response ->
                    val result = response.body?.string().orEmpty()

                    if (!response.isSuccessful) {
                        throw Exception(
                            JSONObject(result).optString(
                                "error",
                                "Server error: ${response.code}"
                            )
                        )
                    }

                    val translated = JSONObject(result)
                        .optString("translated", "")

                    if (translated.isBlank()) {
                        throw Exception("មិនទទួលបានលទ្ធផលបកប្រែ")
                    }

                    runOnUiThread {
                        translatedText = translated
                        status = "បកប្រែបានជោគជ័យ"
                        busy = false
                    }
                }
            } catch (e: Exception) {
                runOnUiThread {
                    status = "មានបញ្ហា៖ ${e.message}"
                    busy = false
                }
            }
        }.start()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(purple)
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        Text(
            "KUNG SAO",
            color = cyan,
            fontSize = 28.sp
        )
        Text(
            "កាត់វីដេអូ 9:16 ពេញ Pro",
            color = Color.White,
            fontSize = 20.sp
        )

        Spacer(Modifier.height(16.dp))

        Card(
            colors = CardDefaults.cardColors(
                containerColor = Color(0xFF29213D)
            ),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(Modifier.padding(14.dp)) {
                Text("ការភ្ជាប់ Server", color = cyan)
                Spacer(Modifier.height(8.dp))

                OutlinedTextField(
                    value = serverUrl,
                    onValueChange = { serverUrl = it },
                    label = { Text("Server URL") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                Text(
                    status,
                    color = Color.White,
                    modifier = Modifier.padding(top = 10.dp)
                )
            }
        }

        Spacer(Modifier.height(16.dp))

        Card(
            colors = CardDefaults.cardColors(
                containerColor = Color(0xFF29213D)
            ),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(Modifier.padding(14.dp)) {
                Text("១. ជ្រើសរើសវីដេអូ", color = cyan)
                Spacer(Modifier.height(8.dp))

                Button(
                    onClick = {
                        videoPicker.launch(arrayOf("video/*"))
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("ជ្រើសរើសវីដេអូពីទូរស័ព្ទ")
                }

                Text(
                    selectedVideo?.lastPathSegment
                        ?: "មិនទាន់មានវីដេអូ",
                    color = Color.White
                )

                Spacer(Modifier.height(12.dp))
                Text("កំណត់ Blur: ${blur.toInt()}%", color = Color.White)
                Slider(
                    value = blur,
                    onValueChange = { blur = it },
                    valueRange = 0f..100f
                )

                Text(
                    "កម្ពស់អក្សរខ្មែរ: ${subtitleHeight.toInt()}%",
                    color = Color.White
                )
                Slider(
                    value = subtitleHeight,
                    onValueChange = { subtitleHeight = it },
                    valueRange = 0f..100f
                )
            }
        }

        Spacer(Modifier.height(16.dp))

        Card(
            colors = CardDefaults.cardColors(
                containerColor = Color(0xFF29213D)
            ),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(Modifier.padding(14.dp)) {
                Text("២. បកប្រែទៅភាសាខ្មែរ", color = cyan)

                Spacer(Modifier.height(8.dp))

                Text("ភាសាដើម", color = Color.White)
                var languageMenu by remember { mutableStateOf(false) }

                Box {
                    OutlinedButton(
                        onClick = { languageMenu = true }
                    ) {
                        Text(sourceLanguage)
                    }

                    DropdownMenu(
                        expanded = languageMenu,
                        onDismissRequest = { languageMenu = false }
                    ) {
                        listOf("Chinese", "English", "Thai", "Vietnamese", "Japanese", "Korean", "auto")
                            .forEach { language ->
                                DropdownMenuItem(
                                    text = { Text(language) },
                                    onClick = {
                                        sourceLanguage = language
                                        languageMenu = false
                                    }
                                )
                            }
                    }
                }

                Spacer(Modifier.height(8.dp))

                OutlinedTextField(
                    value = inputText,
                    onValueChange = { inputText = it },
                    label = { Text("បញ្ចូលអត្ថបទដើម") },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 3
                )

                Spacer(Modifier.height(10.dp))

                Button(
                    onClick = { translate() },
                    enabled = !busy,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(if (busy) "កំពុងបកប្រែ..." else "បកប្រែជាភាសាខ្មែរ")
                }

                Spacer(Modifier.height(12.dp))

                Text("លទ្ធផលភាសាខ្មែរ", color = cyan)

                OutlinedTextField(
                    value = translatedText,
                    onValueChange = { translatedText = it },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 3,
                    readOnly = true
                )
            }
        }

        Spacer(Modifier.height(16.dp))

        Text(
            "៣. មុខងារវីដេអូ",
            color = cyan,
            fontSize = 18.sp
        )

        Text(
            "ការកាត់វីដេអូ 9:16, សំឡេងប្រុស/ស្រី, ដាក់អក្សរខ្មែរ និងបង្កើត MP4 នឹងត្រូវភ្ជាប់ទៅមុខងារ Video API បន្ទាប់។",
            color = Color.White
        )

        Spacer(Modifier.height(30.dp))
        Text(
            "KUNG SAO 9:16 PRO",
            color = cyan,
            modifier = Modifier.align(Alignment.CenterHorizontally)
        )
    }
}
