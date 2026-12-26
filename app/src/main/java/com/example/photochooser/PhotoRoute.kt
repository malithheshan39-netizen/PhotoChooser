package com.example.photochooser

import android.content.ActivityNotFoundException
import android.content.Intent
import android.util.Log
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import java.io.IOException

@Composable
fun PhotoRoute(viewModel: PhotoChooserViewModel = viewModel()) {
    val context = LocalContext.current

    val takePicture = rememberLauncherForActivityResult(
        ActivityResultContracts.TakePicture()
    ) { success -> viewModel.finishCapture(success) }

    val pickImage = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri == null) {
            viewModel.showMessage("Image selection canceled.")
        } else {
            try {
                context.contentResolver.takePersistableUriPermission(
                    uri, Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
                viewModel.selectImage(uri.toString())
            } catch (error: SecurityException) {
                Log.e("PhotoChooser", "Could not retain URI access.", error)
                viewModel.showMessage("Access to this image could not be retained.")
            }
        }
    }

    fun fail(message: String, error: Exception) {
        Log.e("PhotoChooser", message, error)
        viewModel.captureFailed(message)
    }

    fun launchCamera() {
        try {
            val uri = PhotoFiles.createUri(context)
            viewModel.beginCapture(uri.toString())
            takePicture.launch(uri)
        } catch (error: ActivityNotFoundException) {
            fail("No camera app is available. Choose an image instead.", error)
        } catch (error: SecurityException) {
            fail("The camera could not access the photo destination.", error)
        } catch (error: IOException) {
            fail("Could not create a photo file.", error)
        } catch (error: IllegalArgumentException) {
            fail("The photo provider is not configured correctly.", error)
        }
    }

    PhotoScreen(
        state = viewModel.uiState,
        onTakePhoto = { launchCamera() },
        onChooseImage = {
            try {
                pickImage.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                )
            } catch (error: ActivityNotFoundException) {
                Log.e("PhotoChooser", "No image picker is available.", error)
                viewModel.showMessage("No image picker is available on this device.")
            }
        },
        onPublishImage = viewModel::publishCurrentImage,
        onImageLoadError = {
            viewModel.showMessage(
                "This image cannot be opened. It may have been removed or access revoked."
            )
        }
    )
}
