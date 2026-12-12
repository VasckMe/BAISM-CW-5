package com.example.baism_cw_5

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { MaterialTheme { App() } }
    }
}

@Composable
fun App() {
    val scope = rememberCoroutineScope()
    var status by remember { mutableStateOf("Gotowe. Uruchom serwer i zacznij od kroku 1.") }
    var encrypted by remember { mutableStateOf("") }
    var decrypted by remember { mutableStateOf("") }

    // wspólna obsługa błędów dla wszystkich przycisków
    fun run(action: suspend () -> Unit) = scope.launch {
        try {
            action()
        } catch (e: Exception) {
            status = "Błąd: ${e.javaClass.simpleName}: ${e.message}"
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .systemBarsPadding()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Szyfrowanie hybrydowe RSA + AES", style = MaterialTheme.typography.titleLarge)

        Button(modifier = Modifier.fillMaxWidth(), onClick = {
            run {
                status = "Generuję klucz RSA..."
                val pub = withContext(Dispatchers.Default) { CryptoManager.getPublicKeyBase64() }
                val res = api.registerKey(KeyRequest(pub))
                status = "Klucz wysłany, status: ${res.status}"
            }
        }) { Text("1. Generuj i wyślij klucz publiczny") }

        Button(modifier = Modifier.fillMaxWidth(), onClick = {
            run {
                status = "Pobieram wspólny sekret..."
                val res = api.getSecret()
                val bits = withContext(Dispatchers.Default) {
                    CryptoManager.decryptAesKey(res.encrypted_secret)
                }
                status = "Otrzymano klucz AES, długość: $bits bitów"
            }
        }) { Text("2. Odbierz wspólny sekret AES") }

        Button(modifier = Modifier.fillMaxWidth(), onClick = {
            run {
                if (CryptoManager.aesKey == null) {
                    status = "Najpierw krok 2"
                    return@run
                }
                status = "Pobieram wiadomość..."
                val res = api.getMessage()
                encrypted = res.ciphertext
                decrypted = CryptoManager.decryptMessage(res.ciphertext)
                status = "Wiadomość odszyfrowana (AES-GCM)"
            }
        }) { Text("3. Odbierz i odszyfruj wiadomość") }

        Card(modifier = Modifier.fillMaxWidth()) {
            Text("Status: $status", modifier = Modifier.padding(12.dp))
        }

        OutlinedTextField(
            value = encrypted, onValueChange = {}, readOnly = true,
            label = { Text("Szyfrogram (Base64: iv || ciphertext || tag)") },
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = decrypted, onValueChange = {}, readOnly = true,
            label = { Text("Odszyfrowana wiadomość") },
            modifier = Modifier.fillMaxWidth()
        )
    }
}
