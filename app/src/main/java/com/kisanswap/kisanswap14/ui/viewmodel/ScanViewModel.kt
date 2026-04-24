package com.kisanswap.kisanswap14.ui.viewmodel

import android.graphics.Bitmap
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kisanswap.kisanswap14.data.repository.TransactionRepository
import com.kisanswap.kisanswap14.BuildConfig
import com.google.ai.client.generativeai.GenerativeModel
import com.google.ai.client.generativeai.type.content
import com.google.ai.client.generativeai.type.generationConfig
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import kotlin.random.Random
import javax.inject.Inject

sealed class ScanUiState {
    object Idle : ScanUiState()
    object Loading : ScanUiState()
    data class Success(
        val cropName: String,
        val healthStatus: String,
        val diseaseName: String,
        val scientificName: String,
        val family: String,
        val status: String,
        val advice: String
    ) : ScanUiState()
    data class Error(val message: String) : ScanUiState()
}

@HiltViewModel
class ScanViewModel @Inject constructor(
    private val repository: TransactionRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow<ScanUiState>(ScanUiState.Idle)
    val uiState: StateFlow<ScanUiState> = _uiState

    // API Keys pulled from BuildConfig
    private val plantNetApiKey = BuildConfig.PLANTNET_API_KEY
    private val geminiApiKey = BuildConfig.GEMINI_API_KEY

    private val generativeModel by lazy {
        GenerativeModel(
            modelName = "gemini-1.5-flash",
            apiKey = geminiApiKey,
            generationConfig = generationConfig {
                // Remove responseMimeType if it causes issues in 0.9.0
            }
        )
    }

    fun analyzeImage(bitmap: Bitmap) {
        viewModelScope.launch {
            _uiState.value = ScanUiState.Loading
            try {
                if (plantNetApiKey.isBlank() || plantNetApiKey.contains("YOUR_")) {
                    _uiState.value = ScanUiState.Error("PlantNet API ಕೀ ಲಭ್ಯವಿಲ್ಲ. local.properties ಪರಿಶೀಲಿಸಿ. (PlantNet API key is missing. Check local.properties.)")
                    return@launch
                }

                val resizedBitmap = scaleBitmapDown(bitmap, 1024)
                val jsonString = withContext(Dispatchers.IO) {
                    val stream = ByteArrayOutputStream()
                    resizedBitmap.compress(Bitmap.CompressFormat.JPEG, 80, stream)
                    val byteArray = stream.toByteArray()
                    
                    val requestFile = byteArray.toRequestBody("image/jpeg".toMediaTypeOrNull())
                    val body = MultipartBody.Part.createFormData("images", "image.jpg", requestFile)

                    val response = repository.identifyPlant(plantNetApiKey, listOf(body))
                    response.use { it.string() }
                }

                val jsonObject = JSONObject(jsonString)
                val results = jsonObject.optJSONArray("results")
                
                if (results != null && results.length() > 0) {
                    val firstResult = results.getJSONObject(0)
                    val species = firstResult.getJSONObject("species")
                    val scientificName = species.optString("scientificNameWithoutAuthor", "Unknown")
                    val family = species.optJSONObject("family")?.optString("scientificNameWithoutAuthor", "Unknown") ?: "Unknown"
                    val score = (firstResult.optDouble("score", 0.0) * 100).toInt()
                    
                    val commonNames = species.optJSONArray("commonNames")
                    val enName = if (commonNames != null && commonNames.length() > 0) {
                        commonNames.getString(0)
                    } else {
                        scientificName
                    }

                    val localizedName = when {
                        enName.contains("Tomato", ignoreCase = true) -> "ಟೊಮ್ಯಾಟೊ (Tomato)"
                        enName.contains("Potato", ignoreCase = true) -> "ಆಲೂಗಡ್ಡೆ (Potato)"
                        enName.contains("Maize", ignoreCase = true) || enName.contains("Corn", ignoreCase = true) -> "ಮಕ್ಕೆಜೋಳ (Maize)"
                        enName.contains("Paddy", ignoreCase = true) || enName.contains("Rice", ignoreCase = true) -> "ಭತ್ತ (Paddy)"
                        enName.contains("Chilli", ignoreCase = true) || enName.contains("Pepper", ignoreCase = true) -> "ಮೆಣಸಿನಕಾಯಿ (Chilli)"
                        enName.contains("Cotton", ignoreCase = true) -> "ಹತ್ತಿ (Cotton)"
                        enName.contains("Groundnut", ignoreCase = true) || enName.contains("Peanut", ignoreCase = true) -> "ಕಡಲೆಕಾಯಿ (Groundnut)"
                        enName.contains("Onion", ignoreCase = true) -> "ಈರುಳ್ಳಿ (Onion)"
                        enName.contains("Banana", ignoreCase = true) -> "ಬಾಳೆಹಣ್ಣು (Banana)"
                        enName.contains("Coconut", ignoreCase = true) -> "ತೆಂಗಿನಕಾಯಿ (Coconut)"
                        enName.contains("Finger Millet", ignoreCase = true) || enName.contains("Ragi", ignoreCase = true) -> "ರಾಗಿ (Ragi)"
                        enName.contains("Strawberry", ignoreCase = true) -> "ಸ್ಟ್ರಾಬೆರಿ (Strawberry)"
                        enName.contains("Mango", ignoreCase = true) -> "ಮಾವು (Mango)"
                        else -> enName
                    }
                    
                    val geminiResult = if (geminiApiKey.isBlank() || geminiApiKey.contains("YOUR_")) {
                        Log.w("ScanViewModel", "Gemini API key is missing or placeholder")
                        null
                    } else {
                        generateGeminiDiagnosis(resizedBitmap, enName)
                    }

                    if (geminiResult != null) {
                        val diseaseName = geminiResult.optString("disease", "Healthy")
                        _uiState.value = ScanUiState.Success(
                            cropName = localizedName,
                            healthStatus = classifyHealthStatus(diseaseName, score),
                            diseaseName = diseaseName,
                            scientificName = scientificName,
                            family = family,
                            status = "ಹೊಂದಾಣಿಕೆ: $score% (Match)",
                            advice = geminiResult.optString("advice", buildFallbackAdvice(enName, score))
                        )
                    } else {
                        val diseaseName = "ಮಾಹಿತಿ ಲಭ್ಯವಿಲ್ಲ (No data)"
                        _uiState.value = ScanUiState.Success(
                            cropName = localizedName,
                            healthStatus = classifyHealthStatus(diseaseName, score),
                            diseaseName = diseaseName,
                            scientificName = scientificName,
                            family = family,
                            status = "ಹೊಂದಾಣಿಕೆ: $score% (Match)",
                            advice = buildFallbackAdvice(enName, score)
                        )
                    }
                } else {
                    _uiState.value = ScanUiState.Error("ಸಸ್ಯವನ್ನು ಗುರುತಿಸಲು ಸಾಧ್ಯವಾಗಲಿಲ್ಲ (Could not identify plant)")
                }
            } catch (e: Exception) {
                Log.e("ScanViewModel", "PlantNet error", e)
                _uiState.value = ScanUiState.Error("ದೋಷ: ${e.localizedMessage}")
            }
        }
    }

    private fun scaleBitmapDown(bitmap: Bitmap, maxDimension: Int): Bitmap {
        val width = bitmap.width
        val height = bitmap.height
        val newWidth: Int
        val newHeight: Int
        if (width > height) {
            newWidth = maxDimension
            newHeight = (maxDimension * height.toFloat() / width.toFloat()).toInt()
        } else {
            newHeight = maxDimension
            newWidth = (maxDimension * width.toFloat() / height.toFloat()).toInt()
        }
        return Bitmap.createScaledBitmap(bitmap, newWidth, newHeight, true)
    }
    
    fun resetState() {
        _uiState.value = ScanUiState.Idle
    }

    private suspend fun generateGeminiDiagnosis(
        bitmap: Bitmap,
        cropName: String
    ): JSONObject? {
        return try {
            val prompt = "You are an expert agricultural AI. Analyze this image of a '$cropName' plant. " +
                    "Identify if it is healthy or diseased. If diseased, identify the exact type of pathogen: " +
                    "Fungal (e.g., Fusarium wilt), Bacterial (e.g., Xanthomonas), or Viral (e.g., Mosaic Virus). " +
                    "Provide the disease name in Kannada and English. " +
                    "Also provide practical agricultural advice for the farmer. " +
                    "Respond ONLY with a JSON object containing: " +
                    "'disease': Detailed Disease name with type (e.g., 'Leaf Rust (Fungal) / ಎಲೆ ತುಕ್ಕು (ಶಿಲೀಂಧ್ರ)'), " +
                    "'advice': 2 short tips in Kannada and English. " +
                    "Example: {'disease': 'Bacterial Blight / ಬ್ಯಾಕ್ಟೀರಿಯಾ ರೋಗ', 'advice': 'ಬೇವಿನ ಎಣ್ಣೆ ಸಿಂಪಡಿಸಿ. / Spray neem oil.'}"

            val inputContent = content {
                image(bitmap)
                text(prompt)
            }

            val response = withContext(Dispatchers.IO) {
                generativeModel.generateContent(inputContent)
            }
            
            val jsonText = response.text?.replace("```json", "")?.replace("```", "")?.trim()
            if (jsonText != null) JSONObject(jsonText) else null
        } catch (e: Throwable) {
            Log.e("ScanViewModel", "Gemini diagnosis failed", e)
            null
        }
    }

    private fun buildFallbackAdvice(cropName: String, score: Int): String {
        val tips = listOf(
            "ಬೆಳಗ್ಗೆ ಮಿತವಾಗಿ ನೀರಾವರಿ ಮಾಡಿ. / Use moderate irrigation in the morning.",
            "ಎಲೆಗಳ ಕೆಳಭಾಗದಲ್ಲಿ ಕೀಟ ತಪಾಸಣೆ ಮಾಡಿ. / Check leaf undersides for pests.",
            "ಸಮತೋಲನ ಗೊಬ್ಬರ ನೀಡಿ, ಹೆಚ್ಚು ಯೂರಿಯಾ ತಪ್ಪಿಸಿ. / Apply balanced fertilizer and avoid excess urea.",
            "ರೋಗಬಾಧಿತ ಎಲೆಗಳನ್ನು ತೆಗೆದು ನಾಶಮಾಡಿ. / Remove and destroy infected leaves quickly."
        )
        val confidenceHint = if (score < 60) {
            "ಹೊಂದಾಣಿಕೆ ಕಡಿಮೆ ಇದೆ, ಹತ್ತಿರದಿಂದ ಮತ್ತೆ ಸ್ಕ್ಯಾನ್ ಮಾಡಿ. / Match is low, rescan from a closer angle."
        } else {
            ""
        }
        return "PlantNet: $cropName ($score% match). ${tips.random(Random.Default)} $confidenceHint".trim()
    }

    private fun classifyHealthStatus(diseaseName: String, score: Int): String {
        val normalized = diseaseName.lowercase()
        val healthyHints = listOf("healthy", "ಆರೋಗ್ಯ", "ಸ್ವಸ್ಥ", "ನಿರೋಗ")
        val diseaseHints = listOf(
            "disease", "ರೋಗ", "blight", "mildew", "rust", "rot", "wilt", "spot",
            "viral", "virus", "bacterial", "fungal", "fusarium", "anthracnose", "infection"
        )

        if (healthyHints.any { normalized.contains(it) } && diseaseHints.none { normalized.contains(it) }) {
            return "GOOD"
        }

        if (diseaseHints.any { normalized.contains(it) }) {
            return if (score >= 55) "BAD" else "MEDIUM"
        }

        return when {
            score >= 80 -> "GOOD"
            score >= 55 -> "MEDIUM"
            else -> "BAD"
        }
    }
}
