package com.anupdas.freshscan.ui.common

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import android.content.Intent
import android.net.Uri
import com.anupdas.freshscan.ui.home.SettingsDialog
import com.anupdas.freshscan.ui.modelmanager.ModelManagerViewModel

sealed class MenuAction {
    object About : MenuAction()
    object TermsOfUse : MenuAction()
    object PrivacyPolicy : MenuAction()
    object SendFeedback : MenuAction()
    object Settings : MenuAction()
    object Help : MenuAction()
}

@Composable
fun MoreOptionsMenu(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    onMenuAction: (MenuAction) -> Unit,
    modifier: Modifier = Modifier
) {
    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismissRequest,
        modifier = modifier
    ) {
        // About
        DropdownMenuItem(
            text = { Text("About") },
            leadingIcon = { Icon(Icons.Default.Info, "About") },
            onClick = {
                onMenuAction(MenuAction.About)
                onDismissRequest()
            }
        )

        // Terms of Use
        DropdownMenuItem(
            text = { Text("Terms of Use") },
            leadingIcon = { Icon(Icons.Default.Description, "Terms of Use") },
            onClick = {
                onMenuAction(MenuAction.TermsOfUse)
                onDismissRequest()
            }
        )

        // Privacy Policy
        DropdownMenuItem(
            text = { Text("Privacy Policy") },
            leadingIcon = { Icon(Icons.Default.Security, "Privacy Policy") },
            onClick = {
                onMenuAction(MenuAction.PrivacyPolicy)
                onDismissRequest()
            }
        )

        Divider()

        // Send Feedback
        DropdownMenuItem(
            text = { Text("Send Feedback") },
            leadingIcon = { Icon(Icons.Default.Feedback, "Send Feedback") },
            onClick = {
                onMenuAction(MenuAction.SendFeedback)
                onDismissRequest()
            }
        )

        // Settings
        DropdownMenuItem(
            text = { Text("Settings") },
            leadingIcon = { Icon(Icons.Default.Settings, "Settings") },
            onClick = {
                onMenuAction(MenuAction.Settings)
                onDismissRequest()
            }
        )

        // Help
        DropdownMenuItem(
            text = { Text("Help") },
            leadingIcon = { Icon(Icons.Default.Help, "Help") },
            onClick = {
                onMenuAction(MenuAction.Help)
                onDismissRequest()
            }
        )
    }
}

@Composable
fun HandleMenuAction(action: MenuAction?, modelManagerViewModel: ModelManagerViewModel? = null) {
    val context = LocalContext.current
    val uriHandler = LocalUriHandler.current
    var showAboutDialog by remember { mutableStateOf(false) }
    var showSettingsDialog by remember { mutableStateOf(false) }

    // Set dialog visibility based on action
    LaunchedEffect(action) {
        showAboutDialog = (action == MenuAction.About)
        showSettingsDialog = (action == MenuAction.Settings)
    }

    // About Dialog
    if (showAboutDialog) {
        AlertDialog(
            onDismissRequest = { showAboutDialog = false },
            title = { Text("About") },
            text = { Text("Version 1.0\n\nThis app helps analyze produce quality using AI.") },
            confirmButton = {
                TextButton(onClick = { showAboutDialog = false }) {
                    Text("OK")
                }
            }
        )
    }

    // Settings Dialog
    if (showSettingsDialog && modelManagerViewModel != null) {
        SettingsDialog(
            curThemeOverride = modelManagerViewModel.readThemeOverride(),
            modelManagerViewModel = modelManagerViewModel,
            onDismissed = { showSettingsDialog = false }
        )
    } else if (showSettingsDialog) {
        // No ViewModel available
        AlertDialog(
            onDismissRequest = { showSettingsDialog = false },
            title = { Text("Settings") },
            text = { Text("Please use the main settings button on the home screen.") },
            confirmButton = {
                TextButton(onClick = { showSettingsDialog = false }) {
                    Text("OK")
                }
            }
        )
    }

    // Other menu actions
    when (action) {
        MenuAction.TermsOfUse -> {
            // Placeholder: Open terms of use URL or show dialog
            // uriHandler.openUri("https://your-domain.com/terms")
        }
        MenuAction.PrivacyPolicy -> {
            // Placeholder: Open privacy policy URL or show dialog
            // uriHandler.openUri("https://your-domain.com/privacy")
        }
        MenuAction.SendFeedback -> {
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "message/rfc822"
                putExtra(Intent.EXTRA_EMAIL, arrayOf("support@your-domain.com"))
                putExtra(Intent.EXTRA_SUBJECT, "Feedback: Produce Quality Analysis App")
            }
            try {
                context.startActivity(Intent.createChooser(intent, "Send Feedback"))
            } catch (e: Exception) {
                // Handle error (e.g., no email app installed)
            }
        }
        MenuAction.Settings -> {
            // This is handled by the LaunchedEffect above
        }
        MenuAction.Help -> {
            // Placeholder: Open help center URL or show help dialog
            // uriHandler.openUri("https://your-domain.com/help")
        }
        MenuAction.About, null -> {} // Handled by the AlertDialog above
    }
} 

