package com.wa.beastclient.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wa.beastclient.claude.ClaudeGatewayClient
import com.wa.beastclient.ui.theme.LocalWaColors
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject

private data class ClaudeMessage(val text: String, val fromUser: Boolean)

@Composable
fun ClaudeConversationScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val colors = LocalWaColors.current
    val messages = remember { mutableStateListOf<ClaudeMessage>().also { it.addAll(loadHistory(context)) } }
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    var draft by remember { mutableStateOf("") }
    var sending by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    fun persist() {
        val array = JSONArray()
        messages.forEach { array.put(JSONObject().put("text", it.text).put("user", it.fromUser)) }
        context.getSharedPreferences("wupp_claude_conversation", 0).edit().putString("messages", array.toString()).apply()
    }
    fun send() {
        val text = draft.trim()
        if (text.isEmpty() || sending) return
        draft = ""
        error = null
        messages += ClaudeMessage(text, true)
        persist()
        sending = true
        scope.launch {
            ClaudeGatewayClient(context).send("wupp-default", text)
                .onSuccess { reply -> messages += ClaudeMessage(reply.text, false); persist() }
                .onFailure { error = it.message ?: "Falha ao falar com o gateway." }
            sending = false
        }
    }
    LaunchedEffect(messages.size, sending) { if (messages.isNotEmpty()) listState.animateScrollToItem(messages.lastIndex) }

    Column(Modifier.fillMaxSize().background(colors.appSurface)) {
        Surface(color = colors.elevatedBar) {
            Row(Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Voltar", tint = colors.textPrimary) }
                Icon(Icons.Rounded.AutoAwesome, null, tint = colors.accentGreen, modifier = Modifier.size(28.dp))
                Text("Claude", color = colors.textPrimary, fontWeight = FontWeight.SemiBold, fontSize = 18.sp, modifier = Modifier.padding(start = 12.dp))
            }
        }
        LazyColumn(state = listState, modifier = Modifier.weight(1f).fillMaxWidth().padding(horizontal = 10.dp), verticalArrangement = Arrangement.spacedBy(6.dp), contentPadding = androidx.compose.foundation.layout.PaddingValues(vertical = 12.dp)) {
            items(messages) { message ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = if (message.fromUser) Arrangement.End else Arrangement.Start) {
                    Surface(color = if (message.fromUser) colors.pillActiveBg else colors.elevatedBar, shape = androidx.compose.foundation.shape.RoundedCornerShape(16.dp)) {
                        Text(message.text, color = colors.textPrimary, modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp))
                    }
                }
            }
            if (sending) item { Text("Claude está respondendo…", color = colors.textSecondary, modifier = Modifier.padding(8.dp)) }
            if (error != null) item { Text(error!!, color = colors.warningAmber, modifier = Modifier.padding(8.dp)) }
        }
        Row(Modifier.fillMaxWidth().imePadding().padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
            TextField(value = draft, onValueChange = { draft = it }, modifier = Modifier.weight(1f), placeholder = { Text("Mensagem") }, maxLines = 5, colors = TextFieldDefaults.colors(unfocusedContainerColor = colors.elevatedBar, focusedContainerColor = colors.elevatedBar))
            IconButton(onClick = ::send, enabled = draft.isNotBlank() && !sending) { Icon(Icons.Rounded.Send, "Enviar", tint = colors.accentGreen) }
        }
    }
}

private fun loadHistory(context: android.content.Context): List<ClaudeMessage> = runCatching {
    val array = JSONArray(context.getSharedPreferences("wupp_claude_conversation", 0).getString("messages", "[]"))
    List(array.length()) { i -> array.getJSONObject(i).let { ClaudeMessage(it.optString("text"), it.optBoolean("user")) } }
}.getOrDefault(emptyList())
