package com.lqanh.exhibitionboothlayoutdesigner.ui

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue

@Composable
fun SaveVersionDialog(onDismiss: () -> Unit, onSave: (String) -> Unit) {
    var label by remember { mutableStateOf(formatTime(nowMillis())) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Save layout version") },
        text = { OutlinedTextField(label, { label = it }, label = { Text("Version name") }, singleLine = true) },
        confirmButton = { TextButton(enabled = label.isNotBlank(), onClick = { onSave(label.trim()) }) { Text("Save") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}
