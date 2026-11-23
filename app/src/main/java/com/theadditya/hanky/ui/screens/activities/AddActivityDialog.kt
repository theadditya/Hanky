package com.theadditya.hanky.ui.screens.activities

import androidx.compose.runtime.Composable

@Composable
fun AddActivityDialog(
    onDismiss: () -> Unit,
    onConfirm: (title: String, durationMinutes: Int) -> Unit
) {
    AddTaskDialog(
        onDismiss = onDismiss,
        onConfirm = { title, durationMinutes, _, _, _ ->
            onConfirm(title, durationMinutes)
        }
    )
}
