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
// import com.anupdas.freshscan.ui.theme.GalleryTheme
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

private const val PROGRESS_ANIMATION_DURATION = 2000

/** Composable function to display a loading indicator. */
@Composable
fun MessageBodyLoading() {
  Box(
    modifier = Modifier
      .fillMaxWidth()
      .padding(12.dp),
    contentAlignment = Alignment.Center
  ) {
    LinearProgressIndicator(
      modifier = Modifier.width(260.dp),
      color = MaterialTheme.colorScheme.primary,
      trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
    )
  }
}

// @Preview(showBackground = true)
// @Composable
// fun MessageBodyLoadingPreview() {
//   GalleryTheme { Row(modifier = Modifier.padding(16.dp)) { MessageBodyLoading() } }
// }

