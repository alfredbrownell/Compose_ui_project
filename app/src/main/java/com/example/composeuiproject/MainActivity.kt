package com.example.composeuiproject
import android.annotation.SuppressLint
import android.content.Context
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.benchmark.perfetto.PerfettoConfig
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Button
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.input.TextFieldValue
import coil3.compose.AsyncImage
import com.example.composeuiproject.ui.theme.ComposeUiProjectTheme
import com.google.ai.client.generativeai.GenerativeModel
import com.google.ai.client.generativeai.type.content
import com.google.ai.client.generativeai.type.generationConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.GlobalScope
import kotlinx.coroutines.launch
import java.util.Collections.emptyList


class MainActivity : ComponentActivity() {

    private var mContext : Context? = null

    @SuppressLint("UnusedMaterial3ScaffoldPaddingParameter")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        mContext = this
        enableEdgeToEdge()
        setContent {
            ComposeUiProjectTheme {
                Scaffold(modifier = Modifier.fillMaxSize()) {
                    PhotoSelectorView(mContext!!, maxSelectionCount = 3)
                }
            }
        }
    }
}

val geminiresponse = mutableStateOf("Invasive Species Detector")

@Composable
fun PhotoSelectorView(context: Context, maxSelectionCount: Int = 1) {
    var selectedImages by remember {
        mutableStateOf<List<Uri?>>(emptyList())
    }


    val buttonText = if (maxSelectionCount > 1) {
        "Select up to $maxSelectionCount images"
    } else {
        "Select an Image"
    }

    val singlePhotoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
        onResult = { uri ->
            selectedImages = listOf(uri)
            sendPrompt(context, selectedImages.get(0))

        }
    )

    val multiplePhotoPickerLauncher = rememberLauncherForActivityResult (
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = if (maxSelectionCount > 1) {
            maxSelectionCount
        } else {
            2
        }),
        onResult = { uris ->
            selectedImages = uris

            sendPrompt(context, selectedImages.get(0))
        }

    )
    fun launchPhotoPicker() {
        if (maxSelectionCount > 1) {
            multiplePhotoPickerLauncher.launch(
                PickVisualMediaRequest(
                    mediaType = ActivityResultContracts.PickVisualMedia.ImageOnly
                )
            )
        } else {
            singlePhotoPickerLauncher.launch(
                PickVisualMediaRequest(
                    mediaType = ActivityResultContracts.PickVisualMedia.ImageOnly
                )
            )
        }
    }

    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Button(onClick = { launchPhotoPicker() }) {
            Text(text = buttonText)
        }

        ImageLayoutView(selectedImages)
        val textNow by geminiresponse
        Text(textNow)
    }
}
    
    private val config = generationConfig {
        temperature = 0.2f // More Deterministic Output
        maxOutputTokens = 200
    }



    private val generativeModel = GenerativeModel(
        modelName = "gemini-2.0-flash",
        apiKey = "AIzaSyDRqJFdu3_6EgGISM0CG4Rows-u06VdDfA",
        generationConfig = config
    )

    fun sendPrompt(context: Context, imageUri: Uri?) {
        GlobalScope.launch(Dispatchers.IO) {
            try {
                val imageData = context.contentResolver.openInputStream(imageUri!!)?.use {it.readBytes()}

                val bmp = BitmapFactory.decodeByteArray(imageData, 0, imageData!!.size)

                val prompt = content {
                    image(bmp)
                    text("In a simple sentence, Identify the type of plant and determine if it's an invasive species in Boston Massachusetts, ")
                }
                val response = generativeModel.generateContent(prompt)
     //           geminiResponse = (response.text.toString())
                geminiresponse.value = response.text.toString()
                Log.d("test", response.text.toString())

            } catch (e: Exception) {
                e.printStackTrace()
            }
        }

    }





@Composable
fun ImageLayoutView(selectedImages: List<Uri?>) {
    LazyRow {
        items(selectedImages) { uri ->
            AsyncImage(
                model = uri,
                contentDescription = null,
                modifier = Modifier.fillMaxWidth(),
                contentScale = ContentScale.Fit
            )
        }
    }
}