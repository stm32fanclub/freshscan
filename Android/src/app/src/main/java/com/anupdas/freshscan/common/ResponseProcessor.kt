package com.anupdas.freshscan.common

import android.util.Log
import org.json.JSONObject

object ResponseProcessor {
    private const val TAG = "ResponseProcessor"
    
    // Language translations for fixed text
    private val translations = mapOf(
        "English" to LanguageStrings(
            notAProduce = "Not a produce",
            score = "Score",
            scoreNotAvailable = "Score: Not available",
            analysis = "Analysis",
            getStartedAddImages = "To get started, click + below to add images.",
            getStartedDownloadModel = "To get started, goto settings and click download model...",
            addImageToSend = " Add an image to enable send."
        ),
        "Hindi" to LanguageStrings(
            notAProduce = "यह एक उपज नहीं है",
            score = "स्कोर",
            scoreNotAvailable = "स्कोर: उपलब्ध नहीं है",
            analysis = "विश्लेषण",
            getStartedAddImages = "शुरू करने के लिए, चित्र जोड़ने के लिए नीचे + पर क्लिक करें।",
            getStartedDownloadModel = "शुरू करने के लिए, सेटिंग्स में जाएं और मॉडल डाउनलोड पर क्लिक करें...",
            addImageToSend = " भेजने के लिए एक चित्र जोड़ें।"
        )
    )

    // Data class to hold language-specific strings
    private data class LanguageStrings(
        val notAProduce: String,
        val score: String,
        val scoreNotAvailable: String,
        val analysis: String,
        val getStartedAddImages: String,
        val getStartedDownloadModel: String,
        val addImageToSend: String
    )
    
    // Buffer for storing complete response
    private var completeResponse = StringBuilder()
    private var isStreaming = false
    private var currentLanguage = "English" // Default language

    /**
     * Process a streaming chunk of response
     */
    fun processStreamingResponse(chunk: String, isDone: Boolean, language: String = "English"): String {
        try {
            Log.d(TAG, "Received chunk: $chunk")
            Log.d(TAG, "isDone: $isDone")
            Log.d(TAG, "language: $language")

            // Start new stream if not already streaming
            if (!isStreaming) {
                isStreaming = true
                completeResponse.clear()
                Log.d(TAG, "Starting new stream")
            }

            // Append new chunk
            completeResponse.append(chunk)

            // If this is the final chunk, do full processing
            if (isDone) {
                isStreaming = false
                val finalResponse = completeResponse.toString()
                Log.d(TAG, "Complete response: $finalResponse")
                return preprocessModelResponse(finalResponse, language)
            }

            // Return empty string while streaming
            return ""

        } catch (e: Exception) {
            Log.e(TAG, "Error processing streaming response", e)
            return if (isDone) extractMeaningfulResponse(completeResponse.toString(), language) else ""
        }
    }

    /**
     * Full preprocessing of the complete response
     */
    private fun preprocessModelResponse(response: String, language: String): String {
        try {
            Log.d(TAG, "Preprocessing response: $response")
            
            // Remove markdown code block if present
            val cleanResponse = response
                .replace("```json", "")
                .replace("```", "")
                .trim()
            
            Log.d(TAG, "Cleaned response (removed markdown): $cleanResponse")
            
            // Try to parse as JSON
            return try {
                val jsonResponse = JSONObject(cleanResponse)
                Log.d(TAG, "Successfully parsed as JSON")
                formatJsonResponse(jsonResponse, language)
            } catch (e: Exception) {
                Log.e(TAG, "Failed to parse as JSON, trying text extraction", e)
                extractMeaningfulResponse(cleanResponse, language)
            }

        } catch (e: Exception) {
            Log.e(TAG, "Error preprocessing response", e)
            return extractMeaningfulResponse(response, language)
        }
    }

    /**
     * Formats a valid JSON response
     */
    private fun formatJsonResponse(jsonResponse: JSONObject, language: String): String {
        try {
            Log.d(TAG, "Formatting JSON response: $jsonResponse")
            
            val score = jsonResponse.optInt("score", -1)
            Log.d(TAG, "Extracted score: $score")

            // Get the raw analysis string from JSON
            val analysisText = if (jsonResponse.has("analysis")) {
                jsonResponse.getString("analysis")
                    .replace("```json", "")  // Remove any nested markdown
                    .replace("```", "")
                    .trim()
            } else {
                Log.d(TAG, "No analysis field found in JSON")
                ""
            }
            
            Log.d(TAG, "Final analysis text: $analysisText")
            return formatFinalResponse(score, analysisText, language)
        } catch (e: Exception) {
            Log.e(TAG, "Error formatting JSON response", e)
            return extractMeaningfulResponse(jsonResponse.toString(), language)
        }
    }

    /**
     * Attempts to extract meaningful information from invalid/non-JSON response
     */
    private fun extractMeaningfulResponse(response: String, language: String): String {
        Log.d(TAG, "Extracting meaningful response from: $response")
        
        // Remove markdown code block if present
        val cleanResponse = response
            .replace("```json", "")
            .replace("```", "")
            .trim()
        
        Log.d(TAG, "Cleaned response for extraction: $cleanResponse")
        
        // Try to parse as JSON first, in case it's valid JSON but was caught earlier
        try {
            if (cleanResponse.trim().startsWith("{") && cleanResponse.trim().endsWith("}")) {
                val jsonResponse = JSONObject(cleanResponse)
                if (jsonResponse.has("analysis")) {
                    Log.d(TAG, "Found JSON structure with analysis field")
                    return formatJsonResponse(jsonResponse, language)
                }
            }
        } catch (e: Exception) {
            Log.d(TAG, "Not a valid JSON response, continuing with text extraction")
        }

        // Try to find score in the text
        val score = when {
            cleanResponse.contains("score: 5") || cleanResponse.contains("score:5") || 
            cleanResponse.contains("score is 5") || cleanResponse.contains("quality: 5") ||
            cleanResponse.contains("best quality") || cleanResponse.contains("highest quality") -> 5
            
            cleanResponse.contains("score: 1") || cleanResponse.contains("score:1") ||
            cleanResponse.contains("score is 1") || cleanResponse.contains("quality: 1") ||
            cleanResponse.contains("worst quality") || cleanResponse.contains("lowest quality") -> 1
            
            cleanResponse.contains("not a produce") || cleanResponse.contains("no produce") ||
            cleanResponse.contains("not produce") || cleanResponse.contains("isn't a produce") -> 0
            
            cleanResponse.contains("score: 4") || cleanResponse.contains("score:4") ||
            cleanResponse.contains("score is 4") || cleanResponse.contains("quality: 4") ||
            cleanResponse.contains("good quality") -> 4
            
            cleanResponse.contains("score: 3") || cleanResponse.contains("score:3") ||
            cleanResponse.contains("score is 3") || cleanResponse.contains("quality: 3") ||
            cleanResponse.contains("average quality") || cleanResponse.contains("medium quality") -> 3
            
            cleanResponse.contains("score: 2") || cleanResponse.contains("score:2") ||
            cleanResponse.contains("score is 2") || cleanResponse.contains("quality: 2") ||
            cleanResponse.contains("poor quality") -> 2
            
            else -> -1
        }
        Log.d(TAG, "Extracted score from text: $score")

        // Try to find analysis text
        val analysis = try {
            // Look for common patterns that might indicate analysis text
            val patterns = listOf(
                "analysis:", "analysis -", "analysis is", 
                "quality analysis:", "detailed analysis:",
                "explanation:", "description:"
            )
            
            var extractedAnalysis = ""
            for (pattern in patterns) {
                val index = cleanResponse.lowercase().indexOf(pattern.lowercase())
                if (index >= 0) {
                    extractedAnalysis = cleanResponse.substring(index + pattern.length).trim()
                    Log.d(TAG, "Found analysis after pattern '$pattern': $extractedAnalysis")
                    break
                }
            }
            
            // If no pattern found, try to extract text after score or use whole response
            if (extractedAnalysis.isEmpty()) {
                extractedAnalysis = when {
                    cleanResponse.contains("score") -> {
                        val scoreIndex = cleanResponse.lowercase().indexOf("score")
                        val endOfScore = cleanResponse.indexOf(".", scoreIndex)
                        if (endOfScore >= 0) {
                            cleanResponse.substring(endOfScore + 1).trim()
                        } else {
                            cleanResponse
                        }
                    }
                    else -> cleanResponse
                }
                Log.d(TAG, "Extracted analysis without pattern: $extractedAnalysis")
            }
            
            // Clean up the analysis text
            val cleanedAnalysis = extractedAnalysis
                .replace(Regex("score:?\\s*\\d"), "") // Remove score mentions
                .replace(Regex("\\s+"), " ") // Clean up whitespace
                .replace(Regex("\""), "") // Remove quotes
                .replace(Regex("\\{.*?\\}"), "") // Remove any JSON-like structures
                .replace(Regex("analysis:?\\s*"), "") // Remove analysis label
                .trim()
            Log.d(TAG, "Cleaned analysis text: $cleanedAnalysis")
            cleanedAnalysis
        } catch (e: Exception) {
            Log.e(TAG, "Error extracting analysis text", e)
            cleanResponse.trim()
        }

        return formatFinalResponse(score, analysis, language)
    }

    /**
     * Formats the final response with score stars and analysis
     */
    private fun formatFinalResponse(score: Int, analysis: String, language: String): String {
        Log.d(TAG, "Formatting final response - Score: $score, Analysis: $analysis, Language: $language")
        
        val strings = translations[language] ?: translations["English"]!!
        
        val scoreText = when (score) {
            0 -> "${strings.score}: ${strings.notAProduce}"
            in 1..5 -> "${strings.score}: ${"*".repeat(score)}"
            else -> "${strings.score}: ${strings.scoreNotAvailable}"
        }

        val formattedResponse = StringBuilder()
        formattedResponse.append(scoreText)
        
        if (analysis.isNotEmpty()) {
            formattedResponse.append("\n\n${strings.analysis}: ")
            formattedResponse.append(analysis)
        }
        
        val finalResponse = formattedResponse.toString()
        Log.d(TAG, "Final formatted response: $finalResponse")
        return finalResponse
    }

    /**
     * Get UI strings in the specified language
     */
    fun getUIStrings(language: String): UIStrings {
        val strings = translations[language] ?: translations["English"]!!
        return UIStrings(
            getStartedAddImages = strings.getStartedAddImages,
            getStartedDownloadModel = strings.getStartedDownloadModel,
            addImageToSend = strings.addImageToSend
        )
    }

    /**
     * Data class for UI strings that can be used by components
     */
    data class UIStrings(
        val getStartedAddImages: String,
        val getStartedDownloadModel: String,
        val addImageToSend: String
    )

    /**
     * Builds the prompt with language and JSON format requirements
     */
    fun buildPrompt(language: String): String {
        return """
            I am giving an image of a produce like fish, vegetables, and fruits.
            Do detailed analyse this image of produce for its quality based on your own quality criteria.
            If it is of best quality, give a score 5.
            If it is of worst quality, give a score 1.
            If it is not an image of produce, give a score 0.
            
            Please respond in $language language.
            Format your response as a JSON object with the following structure:
            {
                "score": number,
                 "analysis": "Only two sentence summary of detailed analysis in $language"
            }
        """.trimIndent()
    }
}

/*"analysis": "detailed analysis in $language"*/
/*"analysis": "Max two sentence analysis in $language"*/

