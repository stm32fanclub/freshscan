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

package com.anupdas.freshscan

import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.core.os.bundleOf
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.anupdas.freshscan.ui.theme.GalleryTheme
import com.google.firebase.analytics.FirebaseAnalytics
import dagger.hilt.android.AndroidEntryPoint

import androidx.hilt.navigation.compose.hiltViewModel
import com.anupdas.freshscan.ui.llmchat.ChatViewWrapper
import com.anupdas.freshscan.ui.llmchat.LlmChatViewModel
import com.anupdas.freshscan.ui.modelmanager.ModelManagerViewModel
import com.anupdas.freshscan.data.TASK_LLM_CHAT
import androidx.compose.runtime.remember
import com.anupdas.freshscan.data.TASK_LLM_ASK_IMAGE
import com.anupdas.freshscan.data.Model
import com.anupdas.freshscan.data.Config
import com.anupdas.freshscan.data.ConfigKey
import com.anupdas.freshscan.data.ValueType
import com.anupdas.freshscan.data.ModelDownloadStatusType

import androidx.compose.ui.Alignment
import androidx.compose.ui.text.style.TextAlign
import android.util.Log

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)

    installSplashScreen()

    enableEdgeToEdge()
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
      // Fix for three-button nav not properly going edge-to-edge.
      // See: https://issuetracker.google.com/issues/298296168
      window.isNavigationBarContrastEnforced = false
    }
    setContent {

              GalleryTheme {
          Surface(modifier = Modifier.fillMaxSize()) {
            FreshScanApp()
          }
        }
    }
    // Keep the screen on while the app is running for better demo experience.
	

	
    window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
  }

  override fun onResume() {
    super.onResume()

    firebaseAnalytics?.logEvent(
      FirebaseAnalytics.Event.APP_OPEN,
      bundleOf(
        "app_version" to BuildConfig.VERSION_NAME,
        "os_version" to Build.VERSION.SDK_INT.toString(),
        "device_model" to Build.MODEL,
      ),
    )
  }

  override fun onBackPressed() {
    // If this is the root (Ask Image) screen, finish the activity
    finish()
  }

  companion object {
    private const val TAG = "AGMainActivity"
  }
}

