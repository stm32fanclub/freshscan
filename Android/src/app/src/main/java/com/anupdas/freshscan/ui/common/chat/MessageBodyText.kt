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

// import com.anupdas.freshscan.ui.theme.GalleryTheme
// import androidx.compose.ui.tooling.preview.Preview

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.anupdas.freshscan.ui.common.MarkdownText

/** Composable function to display formatted text with special score styling. */
@Composable
private fun FormattedScoreText(content: String, modifier: Modifier = Modifier) {
  val lines = content.split("\n")
  val scoreLine = lines.firstOrNull { it.trim().startsWith("Score:") || it.trim().startsWith("स्कोर:") }
  val otherLines = lines.filter { !it.trim().startsWith("Score:") && !it.trim().startsWith("स्कोर:") }
  
  Column(modifier = modifier) {
    // Display score line with larger font and center alignment
    scoreLine?.let { score ->
      Text(
        text = score.trim(),
        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
        color = MaterialTheme.colorScheme.onSurface,
        textAlign = TextAlign.Center,
        modifier = Modifier
          .fillMaxWidth()
          .padding(vertical = 8.dp)
      )
    }
    
    // Display remaining text with smaller font
    if (otherLines.isNotEmpty()) {
      val remainingText = otherLines.joinToString("\n").trim()
      if (remainingText.isNotEmpty()) {
        Text(
          text = remainingText,
          style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Normal),
          color = MaterialTheme.colorScheme.onSurface,
          textAlign = TextAlign.Justify,
          modifier = Modifier.padding(top = 4.dp)
        )
      }
    }
  }
}

/** Composable function to display the text content of a ChatMessageText. */
@Composable
fun MessageBodyText(message: ChatMessageText, showProgressDuringStreaming: Boolean = false) {
  if (message.side == ChatSide.USER) {
    Text(
      message.content,
      style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
      color = Color.White,
      modifier = Modifier.padding(12.dp),
    )
  } else if (message.side == ChatSide.AGENT) {
    Column {
      // Check if message contains score for special formatting
      val hasScore = message.content.contains("Score:") || message.content.contains("स्कोर:")
      
      // Debug logging
      android.util.Log.d("MessageBodyText", "Message content: '${message.content}'")
      android.util.Log.d("MessageBodyText", "Has score: $hasScore")
      
      if (hasScore) {
        // Use special formatting for score text
        FormattedScoreText(content = message.content, modifier = Modifier.padding(12.dp))
      } else if (message.isMarkdown) {
        MarkdownText(text = message.content, modifier = Modifier.padding(12.dp))
      } else {
        Text(
          message.content,
          style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
          color = MaterialTheme.colorScheme.onSurface,
          modifier = Modifier.padding(12.dp),
        )
      }
      
      // Show progress indicator during streaming
      if (showProgressDuringStreaming) {
        MessageBodyLoading()
      }
    }
  }
}

// @Preview(showBackground = true)
// @Composable
// fun MessageBodyTextPreview() {
//   GalleryTheme {
//     Column {
//       Row(modifier = Modifier.padding(16.dp).background(MaterialTheme.colorScheme.primary)) {
//         MessageBodyText(ChatMessageText(content = "Hello world", side = ChatSide.USER))
//       }
//       Row(
//         modifier = Modifier.padding(16.dp).background(MaterialTheme.colorScheme.surfaceContainer)
//       ) {
//         MessageBodyText(ChatMessageText(content = "yes hello world", side = ChatSide.AGENT))
//       }
//     }
//   }
// }

