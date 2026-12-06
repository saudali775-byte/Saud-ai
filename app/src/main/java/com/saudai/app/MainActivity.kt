package com.saudai.app

import android.content.Context
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Bundle
import android.util.Base64
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.util.UUID

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { SaudAiApp(this) }
    }
}

@Composable
fun SaudAiApp(context: Context) {
    var page by remember { mutableStateOf("Chat") }
    var input by remember { mutableStateOf("") }
    var messages by remember { mutableStateOf(listOf("Assalamualaikum! Main SAUD AI hoon. Chat engine abhi connect nahi hua.")) }
    MaterialTheme(colorScheme = darkColorScheme(primary = Color(0xFF9FC5FF), background = Color(0xFF0D1420), surface = Color(0xFF172335))) {
        Column(Modifier.fillMaxSize().background(Color(0xFF0D1420))) {
            Column(Modifier.fillMaxWidth().background(Color(0xFF172335)).padding(18.dp)) {
                Text("SAUD AI", color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Bold)
                Text("YOUR AI. YOUR RULES.", color = Color(0xFFB8CBE5), fontSize = 11.sp)
            }
            Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("Chat", "Image Studio").forEach { tab ->
                    Button(onClick = { page = tab }, colors = ButtonDefaults.buttonColors(containerColor = if (page == tab) Color(0xFF315A85) else Color(0xFF243448))) { Text(tab) }
                }
            }
            if (page == "Image Studio") ImageStudio(context)
            else {
                Column(Modifier.weight(1f).fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    messages.forEach { msg -> Surface(color = Color(0xFF1B293B), shape = RoundedCornerShape(16.dp)) { Text(msg, color = Color.White, modifier = Modifier.padding(14.dp)) } }
                }
                Row(Modifier.fillMaxWidth().padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(value = input, onValueChange = { input = it }, modifier = Modifier.weight(1f), placeholder = { Text("SAUD AI se baat karein…") }, maxLines = 3)
                    Spacer(Modifier.width(8.dp))
                    Button(onClick = { if (input.isNotBlank()) { messages = messages + input.trim() + "Chat AI abhi configure nahi hua."; input = "" } }) { Text("Send") }
                }
            }
        }
    }
}

@Composable
fun ImageStudio(context: Context) {
    val prefs = remember { context.getSharedPreferences("saud_ai", Context.MODE_PRIVATE) }
    var endpoint by remember { mutableStateOf(prefs.getString("image_endpoint", "") ?: "") }
    var prompt by remember { mutableStateOf("") }
    var selectedUri by remember { mutableStateOf<Uri?>(null) }
    var selectedBytes by remember { mutableStateOf<ByteArray?>(null) }
    var resultBitmap by remember { mutableStateOf<android.graphics.Bitmap?>(null) }
    var status by remember { mutableStateOf("Cloud image engine setup pending. Backend URL add karein.") }
    var busy by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        selectedUri = uri
        selectedBytes = uri?.let { context.contentResolver.openInputStream(it)?.use { stream -> stream.readBytes() } }
        if (uri != null) status = "Photo selected. Ab edit prompt likhein."
    }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("AI IMAGE STUDIO", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 19.sp)
        Text("Text-to-image + Photo editing", color = Color(0xFFB8CBE5))
        OutlinedTextField(value = endpoint, onValueChange = { endpoint = it.trim(); prefs.edit().putString("image_endpoint", endpoint).apply() }, modifier = Modifier.fillMaxWidth(), label = { Text("Cloud backend URL") }, placeholder = { Text("https://your-worker.workers.dev") }, singleLine = true)
        OutlinedTextField(value = prompt, onValueChange = { prompt = it }, modifier = Modifier.fillMaxWidth(), label = { Text("Image prompt / edit instruction") }, placeholder = { Text("Describe the image you want...") }, minLines = 3)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = { picker.launch("image/*") }, colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF315A85))) { Text(if (selectedUri == null) "Choose photo" else "Change photo") }
            if (selectedUri != null) TextButton(onClick = { selectedUri = null; selectedBytes = null }) { Text("Remove") }
        }
        if (selectedUri != null) Text("Photo selected for editing", color = Color(0xFFB8CBE5))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(enabled = !busy, onClick = {
                if (endpoint.isBlank() || prompt.isBlank()) { status = "Backend URL aur prompt dono zaroori hain."; return@Button }
                busy = true; status = "Image generate ho rahi hai..."
                scope.launch {
                    try {
                        val bytes = withContext(Dispatchers.IO) { requestImage(endpoint, prompt, null) }
                        resultBitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                        status = "Image ready!"
                    } catch (e: Exception) { status = "Error: ${e.message ?: "request failed"}" }
                    busy = false
                }
            }) { Text("Generate") }
            Button(enabled = !busy && selectedBytes != null, onClick = {
                if (endpoint.isBlank() || prompt.isBlank()) { status = "Backend URL aur edit prompt zaroori hain."; return@Button }
                busy = true; status = "Photo edit ho rahi hai..."
                scope.launch {
                    try {
                        val bytes = withContext(Dispatchers.IO) { requestImage(endpoint, prompt, selectedBytes) }
                        resultBitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                        status = "Edited photo ready!"
                    } catch (e: Exception) { status = "Error: ${e.message ?: "request failed"}" }
                    busy = false
                }
            }) { Text("Edit photo") }
        }
        if (busy) LinearProgressIndicator(Modifier.fillMaxWidth())
        Text(status, color = Color(0xFFB8CBE5))
        resultBitmap?.let { Image(bitmap = it.asImageBitmap(), contentDescription = "Generated image", modifier = Modifier.fillMaxWidth().heightIn(max = 480.dp)) }
        Text("Note: Cloud generation uses paid API credits. Backend deploy aur API key required.", color = Color.LightGray, fontSize = 12.sp)
    }
}

private fun requestImage(baseUrl: String, prompt: String, sourceImage: ByteArray?): ByteArray {
    val route = if (sourceImage == null) "/generate" else "/edit"
    val connection = (URL(baseUrl.trimEnd('/') + route).openConnection() as HttpURLConnection).apply {
        requestMethod = "POST"
        connectTimeout = 30000
        readTimeout = 240000
        doOutput = true
    }
    try {
        if (sourceImage == null) {
            connection.setRequestProperty("Content-Type", "application/json")
            val body = JSONObject().put("prompt", prompt).toString().toByteArray(Charsets.UTF_8)
            connection.outputStream.use { it.write(body) }
        } else {
            val boundary = "SAUDAI-${UUID.randomUUID()}"
            connection.setRequestProperty("Content-Type", "multipart/form-data; boundary=$boundary")
            connection.outputStream.use { out ->
                fun field(name: String, value: String) {
                    out.write("--$boundary\r\n".toByteArray())
                    out.write("Content-Disposition: form-data; name=\"$name\"\r\n\r\n$value\r\n".toByteArray())
                }
                field("prompt", prompt)
                out.write("--$boundary\r\n".toByteArray())
                out.write("Content-Disposition: form-data; name=\"image\"; filename=\"upload.jpg\"\r\n".toByteArray())
                out.write("Content-Type: image/jpeg\r\n\r\n".toByteArray())
                out.write(sourceImage)
                out.write("\r\n--$boundary--\r\n".toByteArray())
            }
        }
        val code = connection.responseCode
        val response = (if (code in 200..299) connection.inputStream else connection.errorStream).bufferedReader().use { it.readText() }
        if (code !in 200..299) throw IllegalStateException(JSONObject(response).optString("error", "HTTP $code"))
        val encoded = JSONObject(response).getString("image")
        return Base64.decode(encoded, Base64.DEFAULT)
    } finally { connection.disconnect() }
}
