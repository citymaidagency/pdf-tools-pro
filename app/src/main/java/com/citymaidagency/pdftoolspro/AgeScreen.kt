package com.citymaidagency.pdftoolspro

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp

@Composable
fun AgeScreen(onChoice: (Int?) -> Unit) {
    var age by remember { mutableStateOf("") }
    val parsed = age.toIntOrNull()?.takeIf { it in 0..120 }
    Surface(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize().safeDrawingPadding().padding(24.dp),
            verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
            Text(s(R.string.age_title), style = MaterialTheme.typography.headlineSmall)
            Spacer(Modifier.height(12.dp))
            Text(s(R.string.age_explanation), style = MaterialTheme.typography.bodyLarge)
            Spacer(Modifier.height(20.dp))
            OutlinedTextField(value = age, onValueChange = { input ->
                if (input.length <= 3 && input.all { it in '0'..'9' }) age = input
            }, label = { Text(s(R.string.age_label)) }, singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
            Spacer(Modifier.height(16.dp))
            Button(onClick = { onChoice(parsed) }, enabled = parsed != null) { Text(s(R.string.next_page)) }
            TextButton(onClick = { onChoice(null) }) { Text(s(R.string.continue_private)) }
        }
    }
}
