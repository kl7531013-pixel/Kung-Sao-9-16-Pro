package com.kungsao.pro

import android.net.Uri
import android.app.DownloadManager
import android.os.Environment
import android.os.Bundle
import android.provider.OpenableColumns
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.*
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.asRequestBody
import org.json.JSONObject
import java.io.IOException
import java.io.File
import okio.source
import java.util.concurrent.TimeUnit

private val client = OkHttpClient.Builder()
    .connectTimeout(60, TimeUnit.SECONDS)
    .writeTimeout(30, TimeUnit.MINUTES)
    .readTimeout(30, TimeUnit.MINUTES)
    .callTimeout(3, TimeUnit.HOURS).build()

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { VideoTranslatorScreen() }
    }
}

@Composable
fun VideoTranslatorScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var uri by remember { mutableStateOf<Uri?>(null) }
    var name by remember { mutableStateOf("មិនទាន់ជ្រើសរើសវីដេអូ") }
    var server by remember { mutableStateOf("") }
    var status by remember { mutableStateOf("រង់ចាំវីដេអូ") }
    var output by remember { mutableStateOf("") }
    var working by remember { mutableStateOf(false) }
    var progress by remember { mutableFloatStateOf(0f) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { picked ->
        if (picked != null) {
            try { context.contentResolver.takePersistableUriPermission(picked, android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION) } catch (_: Exception) {}
            uri = picked
            name = runCatching {
                context.contentResolver.query(picked, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use {
                    if (it.moveToFirst()) it.getString(0) else null
                }
            }.getOrNull() ?: picked.lastPathSegment ?: "video.mp4"
            status = "បានជ្រើសរើសវីដេអូរួចរាល់ • ត្រៀម Upload"
            output = ""
        }
    }

    Column(Modifier.fillMaxSize().background(Color(0xFF100B1C)).verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("🎬 KUNG SAO 9:16 PRO", color = Color(0xFF63E6E2), fontSize = 23.sp)
        Text("ជ្រើសរើសវីដេអូ និងបកប្រែជាភាសាខ្មែរ", color = Color.White)
        Button(onClick = { picker.launch(arrayOf("video/*")) }, enabled = !working, modifier = Modifier.fillMaxWidth()) {
            Text("📂 ជ្រើសរើសវីដេអូពីទូរសព្ទ")
        }
        Text(name, color = Color.White)
        OutlinedTextField(value = server, onValueChange = { server = it }, label = { Text("Render Backend URL (បញ្ចូល URL ពិត)") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
        Button(enabled = uri != null && !working, modifier = Modifier.fillMaxWidth(), onClick = {
            val selected = uri ?: return@Button
            val base = server.trim().trimEnd('/')
            if (!base.startsWith("https://") || base.contains("YOUR-") || base.contains("YOUR_SERVER")) { status = "សូមបញ្ចូល URL Backend HTTPS ពិតប្រាកដពី Render ជាមុន"; return@Button }
            working = true
            progress = 0.02f
            output = ""
            status = "កំពុងអានវីដេអូ និងបញ្ជូនទៅ Server… (សូមកុំបិទកម្មវិធី)"
            scope.launch {
                try {
                    val jobId = withContext(Dispatchers.IO) {
                        val mime = context.contentResolver.getType(selected)
                            ?.takeIf { it.startsWith("video/") } ?: "video/mp4"
                        val tempVideo = File.createTempFile("kung-sao-upload-", ".mp4", context.cacheDir)
                        try {
                            val input = context.contentResolver.openInputStream(selected)
                                ?: throw IOException("Android មិនអាចអានវីដេអូនេះបាន។ សូមជ្រើសរើសវីដេអូម្តងទៀត។")
                            input.use { source ->
                                tempVideo.outputStream().use { target -> source.copyTo(target) }
                            }
                            if (tempVideo.length() == 0L) throw IOException("ឯកសារវីដេអូទទេ ឬមិនអាចអានបាន")
                            if (tempVideo.length() > 200L * 1024L * 1024L) {
                                throw IOException("វីដេអូធំពេក។ Backend បច្ចុប្បន្នកំណត់អតិបរមា 200 MB")
                            }
                            val body = tempVideo.asRequestBody(mime.toMediaType())
                            val form = MultipartBody.Builder().setType(MultipartBody.FORM)
                                .addFormDataPart("video", name, body).build()
                            val req = Request.Builder().url("$base/api/video/jobs").post(form).build()
                            client.newCall(req).execute().use { response ->
                                val txt = response.body?.string().orEmpty()
                                if (!response.isSuccessful) throw IOException("Upload បរាជ័យ (HTTP ${response.code}): $txt")
                                JSONObject(txt).optString("jobId").takeIf { it.isNotBlank() }
                                    ?: throw IOException("Server មិនបានផ្ដល់ Job ID")
                            }
                        } finally {
                            tempVideo.delete()
                        }
                    }
                    status = "Upload រួចរាល់ • កំពុងបកប្រែ"
                    var finished = false
                    var tries = 0
                    while (!finished && tries < 720) {
                        delay(3000)
                        tries++
                        val txt = withContext(Dispatchers.IO) {
                            val req = Request.Builder().url("$base/api/video/jobs/$jobId").get().build()
                            client.newCall(req).execute().use { response ->
                                val value = response.body?.string().orEmpty()
                                if (!response.isSuccessful) throw IOException("Server HTTP ${response.code}: $value")
                                value
                            }
                        }
                        val json = JSONObject(txt)
                        progress = json.optInt("progress", 0).coerceIn(0, 100) / 100f
                        when (json.optString("status")) {
                            "completed" -> {
                                val segments = json.optJSONObject("result")?.optJSONArray("segments")
                                val text = StringBuilder()
                                if (segments != null) for (i in 0 until segments.length()) {
                                    val seg = segments.optJSONObject(i) ?: continue
                                    val khmer = seg.optString("khmer", "")
                                    if (khmer.isNotBlank()) text.append("[${seg.optDouble("start")}s] $khmer\n")
                                }
                                output = text.toString().ifBlank { "Server មិនបានផ្ញើអត្ថបទបកប្រែមកទេ" }
                                val downloadPath = json.optString("downloadUrl", "")
                                if (downloadPath.isNotBlank()) {
                                    val request = DownloadManager.Request(Uri.parse(base + downloadPath))
                                        .setTitle("Kung Sao Khmer Dubbed MP4")
                                        .setDescription("កំពុងទាញយកវីដេអូដែលបកប្រែជាខ្មែរ")
                                        .setMimeType("video/mp4")
                                        .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                                        .setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, "Kung-Sao-Khmer-Dubbed.mp4")
                                    val manager = context.getSystemService(android.content.Context.DOWNLOAD_SERVICE) as DownloadManager
                                    manager.enqueue(request)
                                    status = "បង្កើត MP4 រួចហើយ • កំពុងទាញយកទៅ Downloads"
                                } else {
                                    status = "បកប្រែអត្ថបទរួចរាល់ ប៉ុន្តែ Server មិនបានផ្ញើតំណ MP4"
                                }
                                progress = 1f
                                finished = true
                            }
                            "failed" -> throw IOException(json.optString("error", "បកប្រែបរាជ័យ"))
                            else -> status = "កំពុងដំណើរការ… ${(progress * 100).toInt()}%"
                        }
                    }
                    if (!finished) throw IOException("អស់ពេលរង់ចាំលទ្ធផល")
                } catch (e: Exception) {
                    status = "កំហុស៖ ${e.message ?: "មិនស្គាល់"}"
                } finally { working = false }
            }
        }) { Text(if (working) "កំពុងបកប្រែ…" else "✨ ចាប់ផ្ដើមបកប្រែ") }
        if (working) LinearProgressIndicator(progress = { progress }, modifier = Modifier.fillMaxWidth())
        Text(status, color = Color(0xFF63E6E2))
        if (output.isNotBlank()) {
            Text("អត្ថបទខ្មែរ", color = Color.White, fontSize = 18.sp)
            Text(output, color = Color.White)
        }
        Text("ចំណាំ៖ API បច្ចុប្បន្នផ្ដល់អត្ថបទខ្មែរ និងពេលវេលាប៉ុណ្ណោះ។ មុខងារបង្កើតសំឡេងខ្មែរ និង MP4 ត្រូវការបន្ថែម TTS និង FFmpeg នៅ Backend។", color = Color.LightGray, fontSize = 12.sp)
    }
}
