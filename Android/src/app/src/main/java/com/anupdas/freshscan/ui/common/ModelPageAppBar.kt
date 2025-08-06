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

package com.anupdas.freshscan.ui.common

import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.rounded.MapsUgc
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.ripple.rememberRipple
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.anupdas.freshscan.data.*
import com.anupdas.freshscan.ui.modelmanager.ModelInitializationStatusType
import com.anupdas.freshscan.ui.modelmanager.ModelManagerViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ModelPageAppBar(
  task: Task,
  model: Model,
  modelManagerViewModel: ModelManagerViewModel,
  onBackClicked: () -> Unit,
  onModelSelected: (Model) -> Unit,
  inProgress: Boolean,
  modelPreparing: Boolean,
  modifier: Modifier = Modifier,
  isResettingSession: Boolean = false,
  onResetSessionClicked: (Model) -> Unit = {},
  canShowResetSessionButton: Boolean = false,
  onConfigChanged: (oldConfigValues: Map<String, Any>, newConfigValues: Map<String, Any>) -> Unit =
    { _, _ -> },
  onClearClicked: () -> Unit = {},
  hasClearableContent: Boolean = false,
) {
  var showConfigDialog by remember { mutableStateOf(false) }
  var showClearConfirmation by remember { mutableStateOf(false) }
  var showMoreOptionsMenu by remember { mutableStateOf(false) }
  var currentMenuAction by remember { mutableStateOf<MenuAction?>(null) }
  val modelManagerUiState by modelManagerViewModel.uiState.collectAsState()
  val context = LocalContext.current
  val curDownloadStatus = modelManagerUiState.modelDownloadStatus[model.name]
  val modelInitializationStatus = modelManagerUiState.modelInitializationStatus[model.name]
  
  // Language selection state
  val selectedLanguage by modelManagerViewModel.selectedLanguage.collectAsState()
  var isLanguageDropdownExpanded by remember { mutableStateOf(false) }
  val languages = listOf("English", "Hindi")

  // For Ask Image task, show custom top bar
  if (task.type == TaskType.LLM_ASK_IMAGE) {
    Column(
      modifier = modifier
        .fillMaxWidth()
        .background(MaterialTheme.colorScheme.surface)
        .padding(start = 16.dp, end = 16.dp, bottom = 16.dp)
        .systemBarsPadding()
    ) {
      // Add top spacer for status bar - reduced for better visual balance
      Spacer(modifier = Modifier.height(32.dp))

      // Title row with download status and more options
      Box(
        modifier = Modifier.fillMaxWidth(),
        contentAlignment = Alignment.Center
      ) {
        Row(
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
          modifier = Modifier.fillMaxWidth()
        ) {
          // Empty space to balance the right side
          Box(modifier = Modifier.size(48.dp))

          // Centered logo and title section
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            Icon(
              painter = painterResource(com.anupdas.freshscan.R.drawable.file),
              contentDescription = "FreshScan Logo",
              modifier = Modifier.size(32.dp),
              tint = androidx.compose.ui.graphics.Color.Unspecified // Keep original colors
            )
            Text(
              "FreshScan.AI",
              style = MaterialTheme.typography.titleLarge,
              color = MaterialTheme.colorScheme.primary
            )
          }

          // Download status and more options
          Box(
            modifier = Modifier.size(48.dp),
            contentAlignment = Alignment.Center
          ) {
            if (curDownloadStatus?.status == ModelDownloadStatusType.IN_PROGRESS) {
              CircularProgressIndicator(
                trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                strokeWidth = 3.dp,
                modifier = Modifier.size(20.dp)
              )
            } else {
              // More options button
              IconButton(onClick = { showMoreOptionsMenu = true }) {
                Icon(
                  Icons.Default.MoreVert,
                  contentDescription = "More options",
                  tint = MaterialTheme.colorScheme.primary
                )
              }
              
              // Position the dropdown menu relative to this button
              MoreOptionsMenu(
                expanded = showMoreOptionsMenu,
                onDismissRequest = { showMoreOptionsMenu = false },
                onMenuAction = { action ->
                  currentMenuAction = action
                  showMoreOptionsMenu = false
                }
              )
            }
          }
        }
      }

      // Spacer
      Spacer(modifier = Modifier.height(16.dp))

      // Language selection and Clear button row
      Box(
        modifier = Modifier.fillMaxWidth(),
        contentAlignment = Alignment.Center
      ) {
        Row(
          horizontalArrangement = Arrangement.spacedBy(16.dp),
          verticalAlignment = Alignment.CenterVertically
        ) {
          // Language selection dropdown
          ExposedDropdownMenuBox(
            expanded = isLanguageDropdownExpanded,
            onExpandedChange = { isLanguageDropdownExpanded = it }
          ) {
            OutlinedTextField(
              value = selectedLanguage,
              onValueChange = {},
              readOnly = true,
              trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = isLanguageDropdownExpanded) },
              modifier = Modifier
                .menuAnchor()
                .width(160.dp),
              colors = ExposedDropdownMenuDefaults.outlinedTextFieldColors(),
              textStyle = MaterialTheme.typography.bodyLarge.copy(
                textAlign = TextAlign.Center
              )
            )

            ExposedDropdownMenu(
              expanded = isLanguageDropdownExpanded,
              onDismissRequest = { isLanguageDropdownExpanded = false },
              modifier = Modifier.width(160.dp)
            ) {
              languages.forEachIndexed { index, language ->
                DropdownMenuItem(
                  text = { 
                    Text(
                      language,
                      modifier = Modifier.fillMaxWidth(),
                      textAlign = TextAlign.Center,
                      style = MaterialTheme.typography.bodyLarge
                    )
                  },
                  onClick = {
                    modelManagerViewModel.saveSelectedLanguage(language)
                    isLanguageDropdownExpanded = false
                  },
                  modifier = Modifier.padding(vertical = 4.dp)
                )
                // Add divider between items (except after the last item)
                if (index < languages.size - 1) {
                  HorizontalDivider(
                    modifier = Modifier.padding(horizontal = 8.dp),
                    thickness = 0.5.dp,
                    color = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)
                  )
                }
              }
            }
          }

          // Clear button
          val interactionSource = remember { MutableInteractionSource() }
          val isHovered by interactionSource.collectIsHoveredAsState()
          
          OutlinedButton(
              onClick = { showClearConfirmation = true },
              enabled = hasClearableContent,
              colors = ButtonDefaults.outlinedButtonColors(
                  contentColor = MaterialTheme.colorScheme.error,
                  disabledContentColor = MaterialTheme.colorScheme.error.copy(alpha = 0.38f)
              ),
              border = ButtonDefaults.outlinedButtonBorder.copy(
                  brush = SolidColor(
                      when {
                          !hasClearableContent -> MaterialTheme.colorScheme.error.copy(alpha = 0.12f)
                          isHovered -> MaterialTheme.colorScheme.error.copy(alpha = 0.8f)
                          else -> MaterialTheme.colorScheme.error
                      }
                  )
              ),
              modifier = Modifier.height(56.dp),  // Match height with dropdown
              shape = MaterialTheme.shapes.small,
              interactionSource = interactionSource
          ) {
              Icon(
                  Icons.Filled.Clear,
                  contentDescription = "Clear all content",
                  modifier = Modifier.size(24.dp)
              )
          }
        }
      }

      // Show confirmation dialog if needed
      if (showClearConfirmation) {
          ClearConfirmationDialog(
              onDismiss = { showClearConfirmation = false },
              onConfirm = {
                  onClearClicked()
                  showClearConfirmation = false
              }
          )
      }

      // Spacer after language selection
      Spacer(modifier = Modifier.height(16.dp))
    }



    // Handle menu actions
    HandleMenuAction(currentMenuAction, modelManagerViewModel)
    
    return
  }

  // Original top bar for other tasks
  CenterAlignedTopAppBar(
    title = {
      Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
      ) {
        // Task type.
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Icon(
            task.icon ?: ImageVector.vectorResource(task.iconVectorResourceId!!),
            tint = getTaskIconColor(task = task),
            modifier = Modifier.size(16.dp),
            contentDescription = "",
          )
          Text(
            task.type.label,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
            color = getTaskIconColor(task = task),
          )
        }

        // Model chips pager.
        ModelPickerChipsPager(
          task = task,
          initialModel = model,
          modelManagerViewModel = modelManagerViewModel,
          onModelSelected = onModelSelected,
        )
      }
    },
    modifier = modifier,
    // The back button.
    navigationIcon = {
      IconButton(onClick = onBackClicked) {
        Icon(imageVector = Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "")
      }
    },
    // The config button for the model (if existed).
    actions = {
      val downloadSucceeded = curDownloadStatus?.status == ModelDownloadStatusType.SUCCEEDED
      val showConfigButton = model.configs.isNotEmpty() && downloadSucceeded
      val showResetSessionButton = canShowResetSessionButton && downloadSucceeded
      Box(modifier = Modifier.size(42.dp), contentAlignment = Alignment.Center) {
        var configButtonOffset = 0.dp
        if (showConfigButton && canShowResetSessionButton) {
          configButtonOffset = (-40).dp
        }
        val isModelInitializing =
          modelInitializationStatus?.status == ModelInitializationStatusType.INITIALIZING
        if (showConfigButton) {
          val enableConfigButton = !isModelInitializing && !inProgress
          IconButton(
            onClick = { showConfigDialog = true },
            enabled = enableConfigButton,
            modifier =
              Modifier.offset(x = configButtonOffset).alpha(if (!enableConfigButton) 0.5f else 1f),
          ) {
            Icon(
              imageVector = Icons.Rounded.Tune,
              contentDescription = "",
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(20.dp),
            )
          }
        }
        if (showResetSessionButton) {
          if (isResettingSession) {
            CircularProgressIndicator(
              trackColor = MaterialTheme.colorScheme.surfaceVariant,
              strokeWidth = 2.dp,
              modifier = Modifier.size(16.dp),
            )
          } else {
            val enableResetButton = !isModelInitializing && !modelPreparing
            IconButton(
              onClick = { onResetSessionClicked(model) },
              enabled = enableResetButton,
              modifier = Modifier.alpha(if (!enableResetButton) 0.5f else 1f),
            ) {
              Box(
                modifier =
                  Modifier.size(32.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surfaceContainer),
                contentAlignment = Alignment.Center,
              ) {
                Icon(
                  imageVector = Icons.Rounded.MapsUgc,
                  contentDescription = "",
                  tint = MaterialTheme.colorScheme.primary,
                  modifier = Modifier.size(20.dp),
                )
              }
            }
          }
        }
      }
    },
  )

  // Config dialog.
  if (showConfigDialog) {
    ConfigDialog(
      title = "Model configs",
      configs = model.configs,
      initialValues = model.configValues,
      onDismissed = { showConfigDialog = false },
      onOk = { curConfigValues ->
        // Hide config dialog.
        showConfigDialog = false

        // Check if the configs are changed or not. Also check if the model needs to be
        // re-initialized.
        var same = true
        var needReinitialization = false
        for (config in model.configs) {
          val key = config.key.label
          val oldValue =
            convertValueToTargetType(
              value = model.configValues.getValue(key),
              valueType = config.valueType,
            )
          val newValue =
            convertValueToTargetType(
              value = curConfigValues.getValue(key),
              valueType = config.valueType,
            )
          if (oldValue != newValue) {
            same = false
            if (config.needReinitialization) {
              needReinitialization = true
            }
            break
          }
        }
        if (same) {
          return@ConfigDialog
        }

        // Save the config values to Model.
        val oldConfigValues = model.configValues
        model.configValues = curConfigValues

        // Force to re-initialize the model with the new configs.
        if (needReinitialization) {
          modelManagerViewModel.initializeModel(
            context = context,
            task = task,
            model = model,
            force = true,
          )
        }

        // Notify.
        onConfigChanged(oldConfigValues, model.configValues)
      },
    )
  }
}

