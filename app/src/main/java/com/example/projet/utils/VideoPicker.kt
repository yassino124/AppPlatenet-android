package com.example.projet.utils

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.MediaStore
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext

@Composable
fun rememberVideoPicker(
    onVideoSelected: (Uri?) -> Unit
): VideoPicker {
    val context = LocalContext.current
    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent(),
        onResult = { uri -> onVideoSelected(uri) }
    )

    return remember {
        VideoPicker(context, launcher)
    }
}

class VideoPicker(
    private val context: Context,
    private val launcher: androidx.activity.result.ActivityResultLauncher<String>
) {
    fun pickVideo() {
        launcher.launch("video/*")
    }

    fun getVideoPath(uri: Uri): String {
        return uri.toString()
    }

    fun getVideoFileName(uri: Uri): String {
        var fileName = "video"
        context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
            val nameIndex = cursor.getColumnIndex(MediaStore.Video.Media.DISPLAY_NAME)
            if (cursor.moveToFirst() && nameIndex != -1) {
                fileName = cursor.getString(nameIndex)
            }
        }
        return fileName
    }
}