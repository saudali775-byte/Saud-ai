package com.saudai.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

data class ChatMessage(val text: String, val fromUser: Boolean)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { SaudAiApp() }
    }
}

@Composable
fun SaudAiApp() {
    var input by remember { mutableStateOf("") }
    var messages by remember {
        mutableStateOf(listOf(ChatMessage(
            "Assalamualaikum! Main SAUD AI hoon. Yeh pehla prototype hai. Local AI engine abhi connect nahi hua.",
            false
        )))
    }
    MaterialTheme(colorScheme = darkColorScheme(
        primary = Color(0xFF9FC5FF),
        background = Color(0xFF0D1420),
        surface = Color(0xFF172335)
    )) {
        Column(Modifier.fillMaxSize().background(Color(0xFF0D1420))) {
            Column(Modifier.fillMaxWidth().background(Color(0xFF172335)).padding(18.dp)) {
                Text("SAUD AI", color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Bold)
                Text("YOUR AI. YOUR RULES.", color = Color(0xFFB8CBE5), fontSize = 11.sp)
                Text("Local-first assistant · Prototype 0.1", color = Color.LightGray, fontSize = 11.sp)
            }
            LazyColumn(
                modifier = Modifier.weight(1f).fillMaxWidth().padding(horizontal = 12.dp),
                contentPadding = PaddingValues(vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(messages) { msg ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement =
                        if (msg.fromUser) Arrangement.End else Arrangement.Start) {
                        Surface(
                            color = if (msg.fromUser) Color(0xFF24466F) else Color(0xFF1B293B),
                            shape = RoundedCornerShape(18.dp),
                            modifier = Modifier.widthIn(max = 310.dp)
                        ) { Text(msg.text, color = Color.White, modifier = Modifier.padding(13.dp)) }
                    }
                }
            }
            Row(Modifier.fillMaxWidth().padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = input, onValueChange = { input = it },
                    modifier = Modifier.weight(1f),
                    placeholder = { Text("SAUD AI se baat karein…") }, maxLines = 4
                )
                Spacer(Modifier.width(8.dp))
                Button(onClick = {
                    val text = input.trim()
                    if (text.isNotEmpty()) {
                        messages = messages + ChatMessage(text, true) +
                            ChatMessage("Abhi yeh UI demo hai; jawab dene wala AI model agle build mein connect hoga.", false)
                        input = ""
                    }
                }) { Text("Send") }
            }
        }
    }
}
