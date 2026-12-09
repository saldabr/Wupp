package com.wa.beastclient.ui.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.wa.beastclient.claude.ClaudeGatewayClient
import com.wa.beastclient.claude.ClaudeGatewayStore
import kotlinx.coroutines.launch
import androidx.compose.runtime.rememberCoroutineScope

@Composable
fun ClaudeSettingsDialog(onDismiss: () -> Unit) {
    val context = LocalContext.current
    val initial = remember { ClaudeGatewayStore.load(context) }
    var endpoint by remember { mutableStateOf(initial.endpoint) }
    var token by remember { mutableStateOf(initial.accessToken) }
    var status by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Claude") },
        text = {
            Column {
                Text("O Wupp fala com um gateway na sua rede. O login e o token do Claude ficam somente no computador que executa o Claude Code.", modifier = Modifier.padding(bottom = 12.dp))
                OutlinedTextField(endpoint, { endpoint = it }, label = { Text("Endereço do gateway") }, placeholder = { Text("http://192.168.1.10:8787") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                OutlinedTextField(token, { token = it }, label = { Text("Segredo do gateway (opcional)") }, visualTransformation = PasswordVisualTransformation(), modifier = Modifier.fillMaxWidth(), singleLine = true)
                if (status != null) Text(status!!, modifier = Modifier.padding(top = 8.dp))
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } },
        confirmButton = {
            TextButton(onClick = {
                ClaudeGatewayStore.save(context, endpoint, token)
                scope.launch { ClaudeGatewayClient(context).ping().onSuccess { status = "Gateway conectado." }.onFailure { status = it.message } }
            }) { Text("Salvar e testar") }
        }
    )
}
