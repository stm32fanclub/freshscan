/*
 * Copyright 2025 Google LLC
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package com.anupdas.freshscan.ui.common.chat

// import androidx.compose.ui.tooling.preview.Preview
// import com.anupdas.freshscan.ui.preview.PreviewModelManagerViewModel
// import com.anupdas.freshscan.ui.theme.GalleryTheme
import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import android.util.Log
import android.util.Size
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
import androidx.camera.core.CameraControl
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageProxy
import androidx.camera.core.resolutionselector.AspectRatioStrategy
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.core.resolutionselector.ResolutionStrategy
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.lifecycle.awaitInstance
import androidx.camera.view.PreviewView
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.rounded.FlipCameraAndroid
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Photo
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.PostAdd
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.anupdas.freshscan.common.AudioClip
import com.anupdas.freshscan.common.convertWavToMonoWithMaxSeconds
import com.anupdas.freshscan.data.MAX_AUDIO_CLIP_COUNT
import com.anupdas.freshscan.data.MAX_IMAGE_COUNT
import com.anupdas.freshscan.data.SAMPLE_RATE
import com.anupdas.freshscan.ui.modelmanager.ModelManagerViewModel
import java.util.concurrent.Executors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import com.anupdas.freshscan.common.ResponseProcessor
import com.anupdas.freshscan.ui.modelmanager.ModelInitializationStatusType

private const val TAG = "AGMessageInputText"

/**
 * Composable function to display a text input field for composing chat messages.
 *
 * This function renders a row containing a text field for message input and a send button. It
 * handles message composition, input validation, and sending messages.
 *
 * @param pickedImages The list of images selected by the user, managed by the ViewModel.
 * @param setPickedImages Function to update the selected images, managed by the ViewModel.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MessageInputText(
  modelManagerViewModel: ModelManagerViewModel,
  curMessage: String,
  isResettingSession: Boolean,
  inProgress: Boolean,
  imageMessageCount: Int,
  audioClipMessageCount: Int, // will be ignored
  modelInitializing: Boolean,
  @StringRes textFieldPlaceHolderRes: Int,
  onValueChanged: (String) -> Unit,
  onSendMessage: (List<ChatMessage>) -> Unit,
  modelPreparing: Boolean = false,
  onOpenPromptTemplatesClicked: () -> Unit = {},
  onStopButtonClicked: () -> Unit = {},
  showPromptTemplatesInMenu: Boolean = false,
  showImagePickerInMenu: Boolean = false,
  showAudioItemsInMenu: Boolean = false, // will be ignored
  showStopButtonWhenInProgress: Boolean = false,
  pickedImages: List<Bitmap>, // Managed by ViewModel
  setPickedImages: (List<Bitmap>) -> Unit, // Managed by ViewModel
  snackbarHostState: SnackbarHostState? = null, // For showing snackbar notifications
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val modelManagerUiState by modelManagerViewModel.uiState.collectAsState()
  var showAddContentMenu by remember { mutableStateOf(false) }
  var showCameraCaptureBottomSheet by remember { mutableStateOf(false) }
  val cameraCaptureSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  var hasFrontCamera by remember { mutableStateOf(false) }

  val updatePickedImages: (List<Bitmap>) -> Unit = { bitmaps ->
    var newPickedImages: MutableList<Bitmap> = mutableListOf()
    newPickedImages.addAll(pickedImages)
    newPickedImages.addAll(bitmaps)
    if (newPickedImages.size > MAX_IMAGE_COUNT) {
      newPickedImages = newPickedImages.subList(fromIndex = 0, toIndex = MAX_IMAGE_COUNT)
    }
    Log.d("MessageInputText", "updatePickedImages: bitmaps.size=${bitmaps.size}, newPickedImages.size=${newPickedImages.size}")
    setPickedImages(newPickedImages.toList())
  }

  LaunchedEffect(Unit) { checkFrontCamera(context = context, callback = { hasFrontCamera = it }) }

  val takePicturePermissionLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
      permissionGranted ->
      if (permissionGranted) {
        showAddContentMenu = false
        showCameraCaptureBottomSheet = true
      }
    }

  val pickMedia =
    rememberLauncherForActivityResult(ActivityResultContracts.PickMultipleVisualMedia()) { uris ->
      if (uris.isNotEmpty()) {
        handleImagesSelected(
          context = context,
          uris = uris,
          onImagesSelected = { bitmaps -> updatePickedImages(bitmaps) },
        )
      }
    }

  Column {
    if (pickedImages.isNotEmpty()) {
      Row(
        modifier =
          Modifier.offset(x = 16.dp).fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
      ) {
        for (image in pickedImages) {
          Box(contentAlignment = Alignment.TopEnd) {
            Image(
              bitmap = image.asImageBitmap(),
              contentDescription = "",
              modifier =
                Modifier.height(80.dp)
                  .shadow(2.dp, shape = RoundedCornerShape(8.dp))
                  .clip(RoundedCornerShape(8.dp))
                  .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(8.dp)),
            )
            MediaPanelCloseButton(
              onClicked = { 
                setPickedImages(pickedImages.filter { image != it })
                snackbarHostState?.let { hostState ->
                  scope.launch {
                    hostState.showSnackbar("Image cleared")
                  }
                }
              }
            )
          }
        }
      }
    }

    Box(contentAlignment = Alignment.CenterStart) {
      // Only the plus button for adding images
      IconButton(
        enabled = !inProgress && !isResettingSession,
        onClick = { showAddContentMenu = true },
        modifier = Modifier.offset(x = 16.dp).alpha(0.8f),
      ) {
        Icon(Icons.Rounded.Add, contentDescription = "", modifier = Modifier.size(28.dp))
      }
      Row(
        modifier =
          Modifier.fillMaxWidth()
            .padding(12.dp)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(28.dp)),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        val enableAddImageMenuItems = (imageMessageCount + pickedImages.size) < MAX_IMAGE_COUNT
        DropdownMenu(
          expanded = showAddContentMenu,
          onDismissRequest = { showAddContentMenu = false },
        ) {
          // Only image-related menu items
          DropdownMenuItem(
            text = {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                Icon(Icons.Rounded.PhotoCamera, contentDescription = "")
                Text("Take a picture")
              }
            },
            enabled = enableAddImageMenuItems,
            onClick = {
              when (PackageManager.PERMISSION_GRANTED) {
                ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) -> {
                  showAddContentMenu = false
                  showCameraCaptureBottomSheet = true
                }
                else -> {
                  takePicturePermissionLauncher.launch(Manifest.permission.CAMERA)
                }
              }
            },
          )
          DropdownMenuItem(
            text = {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                Icon(Icons.Rounded.Photo, contentDescription = "")
                Text("Pick from album")
              }
            },
            enabled = enableAddImageMenuItems,
            onClick = {
              pickMedia.launch(
                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
              )
              showAddContentMenu = false
            },
          )
        }
        // No text field, just a placeholder text
        val selectedLanguage by modelManagerViewModel.selectedLanguage.collectAsState()
        val uiStrings = com.anupdas.freshscan.common.ResponseProcessor.getUIStrings(selectedLanguage)
        Text(
          text = uiStrings.addImageToSend,
          color = MaterialTheme.colorScheme.outline,
          modifier = Modifier.weight(1f).padding(start = 36.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        // Send button enabled only if at least one image is picked
        Log.d("MessageInputText", "pickedImages.size=${pickedImages.size}")
        if (pickedImages.isNotEmpty()) {
          IconButton(
            enabled = !inProgress && !isResettingSession,
            onClick = {
              onSendMessage(
                createMessagesToSend(
                  pickedImages = pickedImages,
                  audioClips = listOf(), // No audio
                  text = "", // No user text
                  modelManagerViewModel = modelManagerViewModel
                )
              )
              setPickedImages(listOf())
            },
            colors =
              IconButtonDefaults.iconButtonColors(
                containerColor = MaterialTheme.colorScheme.secondaryContainer
              ),
          ) {
            Icon(
              Icons.AutoMirrored.Rounded.Send,
              contentDescription = "",
              modifier = Modifier.offset(x = 2.dp),
              tint = MaterialTheme.colorScheme.primary,
            )
          }
        }
        Spacer(modifier = Modifier.width(4.dp))
      }
    }
  }
  if (showCameraCaptureBottomSheet) {
    ModalBottomSheet(
      sheetState = cameraCaptureSheetState,
      onDismissRequest = { showCameraCaptureBottomSheet = false },
    ) {
      val lifecycleOwner = LocalLifecycleOwner.current
      val previewUseCase = remember { androidx.camera.core.Preview.Builder().build() }
      val imageCaptureUseCase = remember {
        val preferredSize = Size(512, 512)
        val resolutionStrategy =
          ResolutionStrategy(
            preferredSize,
            ResolutionStrategy.FALLBACK_RULE_CLOSEST_HIGHER_THEN_LOWER,
          )
        val resolutionSelector =
          ResolutionSelector.Builder()
            .setResolutionStrategy(resolutionStrategy)
            .setAspectRatioStrategy(AspectRatioStrategy.RATIO_4_3_FALLBACK_AUTO_STRATEGY)
            .build()
        ImageCapture.Builder().setResolutionSelector(resolutionSelector).build()
      }
      var cameraProvider by remember { mutableStateOf<ProcessCameraProvider?>(null) }
      var cameraControl by remember { mutableStateOf<CameraControl?>(null) }
      val localContext = LocalContext.current
      var cameraSide by remember { mutableIntStateOf(CameraSelector.LENS_FACING_BACK) }
      val executor = remember { Executors.newSingleThreadExecutor() }
      fun rebindCameraProvider() {
        cameraProvider?.let { cameraProvider ->
          val cameraSelector = CameraSelector.Builder().requireLensFacing(cameraSide).build()
          try {
            cameraProvider.unbindAll()
            val camera =
              cameraProvider.bindToLifecycle(
                lifecycleOwner = lifecycleOwner,
                cameraSelector = cameraSelector,
                previewUseCase,
                imageCaptureUseCase,
              )
            cameraControl = camera.cameraControl
          } catch (e: Exception) {
            Log.d(TAG, "Failed to bind camera", e)
          }
        }
      }
      LaunchedEffect(Unit) {
        cameraProvider = ProcessCameraProvider.awaitInstance(localContext)
        rebindCameraProvider()
      }
      LaunchedEffect(cameraSide) { rebindCameraProvider() }
      DisposableEffect(Unit) {
        onDispose {
          cameraProvider?.unbindAll()
          if (!executor.isShutdown) {
            executor.shutdown()
          }
        }
      }
      Box(modifier = Modifier.fillMaxSize()) {
        AndroidView(
          modifier = Modifier.fillMaxSize(),
          factory = { ctx ->
            PreviewView(ctx).also {
              previewUseCase.surfaceProvider = it.surfaceProvider
              rebindCameraProvider()
            }
          },
        )
        IconButton(
          onClick = {
            scope.launch {
              cameraCaptureSheetState.hide()
              showCameraCaptureBottomSheet = false
            }
          },
          colors =
            IconButtonDefaults.iconButtonColors(
              containerColor = MaterialTheme.colorScheme.surfaceVariant
            ),
          modifier = Modifier.offset(x = (-8).dp, y = 8.dp).align(Alignment.TopEnd),
        ) {
          Icon(
            Icons.Rounded.Close,
            contentDescription = "",
            tint = MaterialTheme.colorScheme.primary,
          )
        }
        IconButton(
          colors =
            IconButtonDefaults.iconButtonColors(containerColor = MaterialTheme.colorScheme.primary),
          modifier =
            Modifier.align(Alignment.BottomCenter)
              .padding(bottom = 32.dp)
              .size(64.dp)
              .border(2.dp, MaterialTheme.colorScheme.onPrimary, CircleShape),
          onClick = {
            val callback =
              object : ImageCapture.OnImageCapturedCallback() {
                override fun onCaptureSuccess(image: ImageProxy) {
                  try {
                    var bitmap = image.toBitmap()
                    val rotation = image.imageInfo.rotationDegrees
                    bitmap =
                      if (rotation != 0) {
                        val matrix = Matrix().apply { postRotate(rotation.toFloat()) }
                        Log.d(TAG, "image size: ${bitmap.width}, ${bitmap.height}")
                        Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
                      } else bitmap
                    Log.d(TAG, "onCaptureSuccess: bitmap=$bitmap")
                    updatePickedImages(listOf(bitmap))
                  } catch (e: Exception) {
                    Log.e(TAG, "Failed to process image", e)
                  } finally {
                    image.close()
                    scope.launch {
                      cameraCaptureSheetState.hide()
                      showCameraCaptureBottomSheet = false
                    }
                  }
                }
              }
            imageCaptureUseCase.takePicture(executor, callback)
          },
        ) {
          Icon(
            Icons.Rounded.PhotoCamera,
            contentDescription = "",
            tint = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier.size(36.dp),
          )
        }
        if (hasFrontCamera) {
          IconButton(
            colors =
              IconButtonDefaults.iconButtonColors(
                containerColor = MaterialTheme.colorScheme.secondaryContainer
              ),
            modifier =
              Modifier.align(Alignment.BottomEnd).padding(bottom = 40.dp, end = 32.dp).size(48.dp),
            onClick = {
              cameraSide =
                when (cameraSide) {
                  CameraSelector.LENS_FACING_BACK -> CameraSelector.LENS_FACING_FRONT
                  else -> CameraSelector.LENS_FACING_BACK
                }
            },
          ) {
            Icon(
              Icons.Rounded.FlipCameraAndroid,
              contentDescription = "",
              tint = MaterialTheme.colorScheme.onSecondaryContainer,
              modifier = Modifier.size(24.dp),
            )
          }
        }
      }
    }
  }
}

@Composable
private fun MediaPanelCloseButton(onClicked: () -> Unit) {
  Box(
    modifier =
      Modifier.offset(x = 10.dp, y = (-10).dp)
        .clip(CircleShape)
        .background(MaterialTheme.colorScheme.surface)
        .border((1.5).dp, MaterialTheme.colorScheme.outline, CircleShape)
        .clickable { onClicked() }
  ) {
    Icon(
      Icons.Filled.Clear,
      contentDescription = "Clear Image",
      modifier = Modifier.padding(3.dp).size(16.dp),
    )
  }
}

private fun handleImagesSelected(
  context: Context,
  uris: List<Uri>,
  onImagesSelected: (List<Bitmap>) -> Unit,
  // For some reason, some Android phone would store the picture taken by the camera rotated
  // horizontally. Use this flag to rotate the image back to portrait if the picture's width
  // is bigger than height.
  rotateForPortrait: Boolean = false,
) {
  val images: MutableList<Bitmap> = mutableListOf()
  for (uri in uris) {
    val bitmap: Bitmap? =
      try {
        val inputStream = context.contentResolver.openInputStream(uri)
        val tmpBitmap = BitmapFactory.decodeStream(inputStream)
        rotateImageIfNecessary(bitmap = tmpBitmap, rotateForPortrait = rotateForPortrait)
      } catch (e: Exception) {
        e.printStackTrace()
        null
      }
    if (bitmap != null) {
      images.add(bitmap)
    }
  }
  if (images.isNotEmpty()) {
    onImagesSelected(images)
  }
}

private fun rotateImageIfNecessary(bitmap: Bitmap, rotateForPortrait: Boolean = false): Bitmap {
  return if (rotateForPortrait && bitmap.width > bitmap.height) {
    val matrix = Matrix()
    matrix.postRotate(90f)
    Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
  } else {
    bitmap
  }
}

private fun checkFrontCamera(context: Context, callback: (Boolean) -> Unit) {
  val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
  cameraProviderFuture.addListener(
    {
      val cameraProvider = cameraProviderFuture.get()
      try {
        // Attempt to select the default front camera
        val hasFront = cameraProvider.hasCamera(CameraSelector.DEFAULT_FRONT_CAMERA)
        callback(hasFront)
      } catch (e: Exception) {
        e.printStackTrace()
        callback(false)
      }
    },
    ContextCompat.getMainExecutor(context),
  )
}

private fun createMessagesToSend(
  pickedImages: List<Bitmap>,
  audioClips: List<AudioClip>,
  text: String,
  modelManagerViewModel: ModelManagerViewModel
): List<ChatMessage> {
  // Get the current language from DataStore
  val selectedLanguage = modelManagerViewModel.getSelectedLanguage()
  
  // Get the language-specific prompt
  val promptMessage = ResponseProcessor.buildPrompt(selectedLanguage)

  var messages: MutableList<ChatMessage> = mutableListOf()

  // Add image messages.
  var imageMessages: MutableList<ChatMessageImage> = mutableListOf()
  if (pickedImages.isNotEmpty()) {
    for (image in pickedImages) {
      imageMessages.add(
        ChatMessageImage(bitmap = image, imageBitMap = image.asImageBitmap(), side = ChatSide.USER)
      )
    }
  }
  // Cap the number of image messages.
  if (imageMessages.size > MAX_IMAGE_COUNT) {
    imageMessages = imageMessages.subList(fromIndex = 0, toIndex = MAX_IMAGE_COUNT)
  }
  messages.addAll(imageMessages)

  // Add audio messages.
  var audioMessages: MutableList<ChatMessageAudioClip> = mutableListOf()
  if (audioClips.isNotEmpty()) {
    for (audioClip in audioClips) {
      audioMessages.add(
        ChatMessageAudioClip(
          audioData = audioClip.audioData,
          sampleRate = audioClip.sampleRate,
          side = ChatSide.USER,
        )
      )
    }
  }
  // Cap the number of audio messages.
  if (audioMessages.size > MAX_AUDIO_CLIP_COUNT) {
    audioMessages = audioMessages.subList(fromIndex = 0, toIndex = MAX_AUDIO_CLIP_COUNT)
  }
  messages.addAll(audioMessages)

  if (promptMessage.isNotEmpty()) {
    messages.add(ChatMessageText(
      content = promptMessage,
      side = ChatSide.SYSTEM
    ))
  }

  return messages
}

// @Preview(showBackground = true)
// @Composable
// fun MessageInputTextPreview() {
//   val context = LocalContext.current

//   GalleryTheme {
//     Column {
//       MessageInputText(
//         modelManagerViewModel = PreviewModelManagerViewModel(context = context),
//         curMessage = "hello",
//         inProgress = false,
//         isResettingSession = false,
//         modelInitializing = false,
//         hasImageMessage = false,
//         textFieldPlaceHolderRes = R.string.chat_textinput_placeholder,
//         onValueChanged = {},
//         onSendMessage = {},
//         showStopButtonWhenInProgress = true,
//         showImagePickerInMenu = true,
//       )
//       MessageInputText(
//         modelManagerViewModel = PreviewModelManagerViewModel(context = context),
//         curMessage = "hello",
//         inProgress = false,
//         isResettingSession = false,
//         hasImageMessage = false,
//         modelInitializing = false,
//         textFieldPlaceHolderRes = R.string.chat_textinput_placeholder,
//         onValueChanged = {},
//         onSendMessage = {},
//         showStopButtonWhenInProgress = true,
//       )
//       MessageInputText(
//         modelManagerViewModel = PreviewModelManagerViewModel(context = context),
//         curMessage = "hello",
//         inProgress = true,
//         isResettingSession = false,
//         hasImageMessage = false,
//         modelInitializing = false,
//         textFieldPlaceHolderRes = R.string.chat_textinput_placeholder,
//         onValueChanged = {},
//         onSendMessage = {},
//       )
//       MessageInputText(
//         modelManagerViewModel = PreviewModelManagerViewModel(context = context),
//         curMessage = "",
//         inProgress = false,
//         isResettingSession = false,
//         hasImageMessage = false,
//         modelInitializing = false,
//         textFieldPlaceHolderRes = R.string.chat_textinput_placeholder,
//         onValueChanged = {},
//         onSendMessage = {},
//       )
//       MessageInputText(
//         modelManagerViewModel = PreviewModelManagerViewModel(context = context),
//         curMessage = "",
//         inProgress = true,
//         isResettingSession = false,
//         hasImageMessage = false,
//         modelInitializing = false,
//         textFieldPlaceHolderRes = R.string.chat_textinput_placeholder,
//         onValueChanged = {},
//         onSendMessage = {},
//         showStopButtonWhenInProgress = true,
//       )
//     }
//   }
// }

