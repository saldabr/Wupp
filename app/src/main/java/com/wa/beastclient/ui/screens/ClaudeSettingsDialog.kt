package com.wa.beastclient.ui.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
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
    var mode by remember { mutableStateOf(initial.mode) }
    var endpoint by remember { mutableStateOf(initial.endpoint) }
    var gatewayToken by remember { mutableStateOf(initial.gatewayToken) }
    var apiKey by remember { mutableStateOf(initial.apiKey) }
    var model by remember { mutableStateOf(initial.model) }
    var status by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Claude") },
        text = {
            Column {
                Text("Escolha como o Wupp deve conversar com o Claude.", modifier = Modifier.padding(bottom = 8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    RadioButton(selected = mode == ClaudeGatewayStore.Mode.GATEWAY, onClick = { mode = ClaudeGatewayStore.Mode.GATEWAY })
                    Text("Gateway / MCP doméstico")
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    RadioButton(selected = mode == ClaudeGatewayStore.Mode.API, onClick = { mode = ClaudeGatewayStore.Mode.API })
                    Text("API da Anthropic")
                }
                if (mode == ClaudeGatewayStore.Mode.GATEWAY) {
                    Text("O login do Claude continua somente no computador que executa o Claude Code.", modifier = Modifier.padding(bottom = 8.dp))
                    OutlinedTextField(endpoint, { endpoint = it }, label = { Text("Endereço do gateway") }, placeholder = { Text("http://192.168.1.10:8787") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    OutlinedTextField(gatewayToken, { gatewayToken = it }, label = { Text("Segredo do gateway") }, visualTransformation = PasswordVisualTransformation(), modifier = Modifier.fillMaxWidth(), singleLine = true)
                } else {
                    Text("A chave será armazenada localmente e enviada diretamente à Anthropic.", modifier = Modifier.padding(bottom = 8.dp))
                    OutlinedTextField(apiKey, { apiKey = it }, label = { Text("Chave API Anthropic") }, placeholder = { Text("sk-ant-...") }, visualTransformation = PasswordVisualTransformation(), modifier = Modifier.fillMaxWidth(), singleLine = true)
                    OutlinedTextField(model, { model = it }, label = { Text("Modelo") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                }
                if (status != null) Text(status!!, modifier = Modifier.padding(top = 8.dp))
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } },
        confirmButton = {
            TextButton(onClick = {
                if (mode == ClaudeGatewayStore.Mode.API) ClaudeGatewayStore.saveApi(context, apiKey, model)
                else ClaudeGatewayStore.saveGateway(context, endpoint, gatewayToken)
                scope.launch {
                    ClaudeGatewayClient(context).ping()
                        .onSuccess { status = if (mode == ClaudeGatewayStore.Mode.API) "Chave API aceita para teste." else "Gateway conectado." }
                        .onFailure { status = it.message }
                }
            }) { Text("Salvar e testar") }
        }
    )
}
