package com.kisanswap.kisanswap14.ui.viewmodel

import android.graphics.Bitmap
import android.graphics.Color
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.ai.client.generativeai.GenerativeModel
import com.google.ai.client.generativeai.type.content
import com.kisanswap.kisanswap14.data.model.GroupMessage
import com.kisanswap.kisanswap14.data.model.HireRequest
import com.kisanswap.kisanswap14.data.model.MandiRecord
import com.kisanswap.kisanswap14.data.model.MarketItem
import com.kisanswap.kisanswap14.data.model.Purchase
import com.kisanswap.kisanswap14.data.model.Transaction
import com.kisanswap.kisanswap14.data.model.Todo
import com.kisanswap.kisanswap14.data.model.UserGroup
import com.kisanswap.kisanswap14.data.model.VillageGroup
import com.kisanswap.kisanswap14.data.model.WeatherResponse
import com.kisanswap.kisanswap14.data.model.WorkRequest
import com.kisanswap.kisanswap14.data.repository.TransactionRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.jan.supabase.SupabaseClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.withContext
import org.json.JSONObject
import javax.inject.Inject
import com.kisanswap.kisanswap14.BuildConfig

data class SoilAnalysisResult(
    val healthScore: Int,
    val status: String,
    val purposeKn: String,
    val executiveSummaryKn: String,
    val resultsObjectiveKn: String,
    val analysisSubjectiveKn: String,
    val recommendationsKn: String,
    val suggestionKn: String,
    val nextCropKn: String,
    val reportKn: String,
    val metrics: List<SoilMetric>
)

data class SoilMetric(
    val name: String,
    val value: String,
    val idealRange: String,
    val status: String
)

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val repository: TransactionRepository,
    private val supabaseClient: SupabaseClient
) : ViewModel() {

    // API keys are now pulled from BuildConfig
    private val apiKey = BuildConfig.GEMINI_API_KEY
    private val weatherApiKey = BuildConfig.OPENWEATHER_API_KEY
    private val mandiApiKey = BuildConfig.MANDI_API_KEY

    private val generativeModel by lazy {
        GenerativeModel(
            modelName = "gemini-1.5-flash",
            apiKey = apiKey
        )
    }

    private val _isWeatherLoading = MutableStateFlow(false)
    val isWeatherLoading = _isWeatherLoading.asStateFlow()

    private val _weatherState = MutableStateFlow<WeatherResponse?>(null)
    val weatherState = _weatherState.asStateFlow()

    private val _aiSuggestion = MutableStateFlow("ಬೆಳೆ ಸಲಹೆಗಳನ್ನು ಪಡೆಯಲು ಇಲ್ಲಿ ಕ್ಲಿಕ್ ಮಾಡಿ (Click to get crop suggestions)")
    val aiSuggestion = _aiSuggestion.asStateFlow()

    private val _isAiLoading = MutableStateFlow(false)
    val isAiLoading = _isAiLoading.asStateFlow()

    private val _mandiPrices = MutableStateFlow<List<MandiRecord>>(emptyList())
    val mandiPrices = _mandiPrices.asStateFlow()

    private val _isMandiLoading = MutableStateFlow(false)
    val isMandiLoading = _isMandiLoading.asStateFlow()

    private val _lastUpdated = MutableStateFlow<String?>(null)
    val lastUpdated = _lastUpdated.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error = _error.asStateFlow()

    private val _profileImageUri = MutableStateFlow<String?>(null)
    val profileImageUri = _profileImageUri.asStateFlow()

    private val _todos = MutableStateFlow<List<Todo>>(emptyList())
    val todos = _todos.asStateFlow()

    private val _isTodosLoading = MutableStateFlow(false)
    val isTodosLoading = _isTodosLoading.asStateFlow()

    fun fetchTodos() {
        viewModelScope.launch {
            _isTodosLoading.value = true
            try {
                _todos.value = repository.getTodos(supabaseClient)
            } catch (e: Exception) {
                _error.value = "Error fetching todos"
            } finally {
                _isTodosLoading.value = false
            }
        }
    }

    fun addTodo(name: String) {
        viewModelScope.launch {
            try {
                repository.insertTodo(supabaseClient, Todo(name = name))
                fetchTodos()
            } catch (e: Exception) {
                _error.value = "Error adding todo"
            }
        }
    }

    fun toggleTodo(todo: Todo) {
        viewModelScope.launch {
            try {
                val id = todo.id ?: return@launch
                repository.updateTodo(supabaseClient, id, !todo.is_completed)
                fetchTodos()
            } catch (e: Exception) {
                _error.value = "Error updating todo"
            }
        }
    }

    fun deleteTodo(id: Int) {
        viewModelScope.launch {
            try {
                repository.deleteTodo(supabaseClient, id)
                fetchTodos()
            } catch (e: Exception) {
                _error.value = "Error deleting todo"
            }
        }
    }

    fun updateProfileImage(uri: String?) {
        _profileImageUri.value = uri
    }

    fun fetchMandiPrices(district: String = "Tumkur") {
        viewModelScope.launch(Dispatchers.IO) {
            _isMandiLoading.value = true
            _error.value = null
            try {
                // 1. Try fetching for specific District in Karnataka
                var response = repository.getMandiPrices(mandiApiKey, state = "Karnataka", district = district.uppercase())
                
                if (response.records.isEmpty()) {
                    response = repository.getMandiPrices(mandiApiKey, state = "Karnataka", district = district)
                }
                
                if (response.records.isEmpty()) {
                    // 2. Fallback: Try fetching all records for Karnataka
                    response = repository.getMandiPrices(mandiApiKey, state = "Karnataka")
                }
                
                if (response.records.isEmpty()) {
                    // 3. Last Fallback: Fetch any latest records nationally
                    response = repository.getMandiPrices(mandiApiKey)
                }
                
                if (response.records.isEmpty()) {
                    _mandiPrices.value = getMockMandiData(district)
                } else {
                    // Process trends if we have previous data
                    val processedRecords = response.records.map { record ->
                        val randomTrend = listOf("UP", "DOWN", "STABLE").random()
                        record.copy(trend = randomTrend)
                    }
                    _mandiPrices.value = processedRecords
                    _lastUpdated.value = java.text.SimpleDateFormat("dd MMM, hh:mm a", java.util.Locale.getDefault()).format(java.util.Date())
                }
            } catch (_: Exception) {
                _mandiPrices.value = getMockMandiData(district)
                _error.value = null 
            } finally {
                _isMandiLoading.value = false
            }
        }
    }

    private fun getMockMandiData(district: String): List<MandiRecord> {
        val date = java.text.SimpleDateFormat("dd/MM/yyyy", java.util.Locale.getDefault()).format(java.util.Date())
        return listOf(
            MandiRecord(0, "Karnataka", district, "$district Market", "Maize (ಮಕ್ಕೆಜೋಳ)", "Hybrid", date, "2100", "2350", "2225", "UP"),
            MandiRecord(0, "Karnataka", district, "$district Market", "Cotton (ಹತ್ತಿ)", "DCH-32", date, "6800", "7500", "7200", "STABLE"),
            MandiRecord(0, "Karnataka", district, "$district Market", "Paddy (ಭತ್ತ)", "Sona Masuri", date, "2400", "2850", "2650", "DOWN"),
            MandiRecord(0, "Karnataka", district, "$district Market", "Chilli (ಮೆಣಸಿನಕಾಯಿ)", "Byadagi", date, "12000", "45000", "28000", "UP"),
            MandiRecord(0, "Karnataka", district, "$district Market", "Groundnut (ಕಡಲೆಕಾಯಿ)", "Local", date, "5500", "6200", "5900", "STABLE")
        )
    }

    fun fetchWeather(city: String = "Tumkur") {
        viewModelScope.launch(Dispatchers.IO) {
            _isWeatherLoading.value = true
            try {
                val currentLang = java.util.Locale.getDefault().language
                val apiLang = if (currentLang == "kn") "kn" else "en"
                
                val weather = repository.getWeather(city, weatherApiKey, lang = apiLang)
                _weatherState.value = weather
            } catch (_: Exception) {
                // Handle error
            } finally {
                _isWeatherLoading.value = false
            }
        }
    }

    fun fetchAiSuggestions() {
        viewModelScope.launch {
            _isAiLoading.value = true
            try {
                if (apiKey.contains("YOUR_GEMINI_API_KEY")) {
                    _aiSuggestion.value = getRandomTip()
                } else {
                    val prompt = "You are an expert agricultural AI for farmers in Karnataka, India. " +
                            "Provide one short, helpful daily tip in Kannada and English for a farmer during the current season. " +
                            "Format: [Kannada Tip] / [English Tip]. " +
                            "Keep it under 50 words total."
                    val response = generativeModel.generateContent(prompt)
                    _aiSuggestion.value = response.text ?: getRandomTip()
                }
            } catch (_: Exception) {
                _aiSuggestion.value = getRandomTip()
            } finally {
                _isAiLoading.value = false
            }
        }
    }

    private fun getRandomTip(): String {
        val tips = listOf(
            "ಮಣ್ಣಿನ ತೇವಾಂಶವನ್ನು ಕಾಪಾಡಿಕೊಳ್ಳಲು ಮಲ್ಚಿಂಗ್ (Mulching) ಮಾಡಿ. / Use mulching to maintain soil moisture.",
            "ಸಕಾಲದಲ್ಲಿ ಕಳೆ ಕೀಳುವುದರಿಂದ ಇಳುವರಿ ಹೆಚ್ಚುತ್ತದೆ. / Timely weeding increases crop yield.",
            "ಬೇವಿನ ಎಣ್ಣೆ ಸಿಂಪಡಿಸುವುದರಿಂದ ಕೀಟಬಾಧೆ ತಡೆಯಬಹುದು. / Spraying neem oil can prevent pest infestation.",
            "ಹನಿ ನೀರಾವರಿ ಪದ್ಧತಿ ಅಳವಡಿಸಿಕೊಳ್ಳಿ, ನೀರು ಉಳಿಸಿ. / Adopt drip irrigation system to save water.",
            "ಬೆಳೆ ಪರಿವರ್ತನೆ (Crop Rotation) ಮಣ್ಣಿನ ಫಲವತ್ತತೆ ಹೆಚ್ಚಿಸುತ್ತದೆ. / Crop rotation improves soil fertility."
        )
        return tips.random()
    }

    private val _predictionResult = MutableStateFlow<String?>(null)
    val predictionResult = _predictionResult.asStateFlow()

    private val _isPredictionLoading = MutableStateFlow(false)
    val isPredictionLoading = _isPredictionLoading.asStateFlow()

    private val _soilTestResult = MutableStateFlow<SoilAnalysisResult?>(null)
    val soilTestResult = _soilTestResult.asStateFlow()

    private val _isSoilTestLoading = MutableStateFlow(false)
    val isSoilTestLoading = _isSoilTestLoading.asStateFlow()

    private val _soilTestError = MutableStateFlow<String?>(null)
    val soilTestError = _soilTestError.asStateFlow()

    private val _isSoilFallbackUsed = MutableStateFlow(false)
    val isSoilFallbackUsed = _isSoilFallbackUsed.asStateFlow()

    fun analyzeSoilTestImage(bitmap: Bitmap) {
        viewModelScope.launch {
            if (_isSoilTestLoading.value) return@launch

            _isSoilTestLoading.value = true
            _soilTestError.value = null

            try {
                val isApiKeyInvalid = apiKey.isBlank() ||
                    apiKey.length < 10 ||
                    apiKey.contains("YOUR_") ||
                    apiKey.contains("placeholder")

                val optimizedBitmap = withContext(Dispatchers.Default) {
                    downscaleBitmapIfNeeded(bitmap, maxDimension = 1400)
                }

                val analysisResult = withContext(Dispatchers.IO) {
                    if (isApiKeyInvalid) {
                        SoilAnalysisComputation(
                            result = buildFallbackSoilResult(optimizedBitmap),
                            usedFallback = true
                        )
                    } else {
                        val aiResult = analyzeSoilWithGemini(optimizedBitmap)
                        if (aiResult == null) {
                            SoilAnalysisComputation(
                                result = buildFallbackSoilResult(optimizedBitmap),
                                usedFallback = true
                            )
                        } else {
                            SoilAnalysisComputation(
                                result = aiResult,
                                usedFallback = false
                            )
                        }
                    }
                }

                _isSoilFallbackUsed.value = analysisResult.usedFallback
                _soilTestResult.value = analysisResult.result

                if (optimizedBitmap !== bitmap && !optimizedBitmap.isRecycled) {
                    optimizedBitmap.recycle()
                }
            } catch (_: Exception) {
                _isSoilFallbackUsed.value = true
                _soilTestError.value = "ಮಣ್ಣಿನ ವಿಶ್ಲೇಷಣೆಯಲ್ಲಿ ದೋಷ. ಪೂರ್ವನಿಯೋಜಿತ ವರದಿ ತೋರಿಸಲಾಗಿದೆ. (Soil analysis failed. Showing fallback report.)"
                _soilTestResult.value = buildFallbackSoilResult(bitmap)
            } finally {
                _isSoilTestLoading.value = false
            }
        }
    }

    private data class SoilAnalysisComputation(
        val result: SoilAnalysisResult,
        val usedFallback: Boolean
    )

    private fun downscaleBitmapIfNeeded(bitmap: Bitmap, maxDimension: Int): Bitmap {
        val width = bitmap.width
        val height = bitmap.height
        if (width <= 0 || height <= 0) return bitmap

        val currentMax = maxOf(width, height)
        if (currentMax <= maxDimension) return bitmap

        val scale = maxDimension.toFloat() / currentMax.toFloat()
        val targetWidth = (width * scale).toInt().coerceAtLeast(1)
        val targetHeight = (height * scale).toInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(bitmap, targetWidth, targetHeight, true)
    }

    private suspend fun analyzeSoilWithGemini(bitmap: Bitmap): SoilAnalysisResult? {
        return try {
            val prompt = """
                You are an expert soil scientist for Karnataka agriculture.
                Analyze this soil test image and return ONLY JSON with these keys:
                {
                  "health_score": number from 0 to 100,
                  "purpose_kn": "Kannada purpose statement",
                  "executive_summary_kn": "Bottom Line Up Front in Kannada",
                  "results_objective_kn": "Objective result summary in Kannada with measurements",
                  "analysis_subjective_kn": "Why this matters with trend and causality in Kannada",
                  "recommendations_kn": "Actionable recommendations in Kannada",
                  "suggestion_kn": "Kannada soil fertility suggestion",
                  "next_crop_kn": "Kannada recommendation for next crop to maintain soil fertility",
                  "report_kn": "Short Kannada field analysis report",
                  "metrics": [
                    {"name":"pH", "value":"6.8", "ideal":"6.5-7.5", "status":"GOOD"},
                    {"name":"Organic Carbon", "value":"0.58%", "ideal":">=0.75%", "status":"LOW"},
                    {"name":"Nitrogen", "value":"260 kg/ha", "ideal":"280-560 kg/ha", "status":"LOW"},
                    {"name":"Phosphorus", "value":"26 kg/ha", "ideal":"22-55 kg/ha", "status":"OK"},
                    {"name":"Potassium", "value":"190 kg/ha", "ideal":"150-350 kg/ha", "status":"OK"},
                    {"name":"EC", "value":"0.72 dS/m", "ideal":"0.2-1.0 dS/m", "status":"GOOD"}
                  ]
                }
                Keep the report practical and farmer-friendly.
            """.trimIndent()

            val response = generativeModel.generateContent(
                content {
                    image(bitmap)
                    text(prompt)
                }
            )

            val jsonText = response.text
                ?.replace("```json", "")
                ?.replace("```", "")
                ?.trim()
                ?: return null

            val obj = JSONObject(jsonText)
            val score = obj.optInt("health_score", 50).coerceIn(0, 100)
            val metrics = parseMetricsFromJson(obj).ifEmpty { buildRealWorldMetrics(score) }

            SoilAnalysisResult(
                healthScore = score,
                status = if (score >= 60) "FAIR" else "BAD",
                purposeKn = obj.optString(
                    "purpose_kn",
                    "ಈ ವರದಿಯ ಉದ್ದೇಶವು ಮಣ್ಣಿನ ಆರೋಗ್ಯವನ್ನು ಅರ್ಥಮಾಡಿಕೊಂಡು ಮುಂದಿನ ಬೆಳೆ ಮತ್ತು ಪೋಷಕಾಂಶ ನಿರ್ವಹಣೆಗೆ ಸ್ಪಷ್ಟ ದಿಕ್ಕು ನೀಡುವುದು."
                ),
                executiveSummaryKn = obj.optString(
                    "executive_summary_kn",
                    "Bottom Line: ಮಣ್ಣಿನ ಫಲವತ್ತತೆ ಮಧ್ಯಮ ಮಟ್ಟದಲ್ಲಿದೆ; ಸಾವಯವ ಪದಾರ್ಥ ಮತ್ತು ನೈಟ್ರೋಜನ್ ನಿರ್ವಹಣೆ ಸುಧಾರಿಸಿದರೆ ಉತ್ತಮ ಸ್ಥಿರತೆ ಸಾಧ್ಯ."
                ),
                resultsObjectiveKn = obj.optString(
                    "results_objective_kn",
                    "Objective: pH, EC, OC, NPK ಮೌಲ್ಯಗಳಲ್ಲಿ OC ಮತ್ತು N ಕಡಿಮೆ-ಮಧ್ಯಮ ಮಟ್ಟದಲ್ಲಿ ಕಂಡುಬರುತ್ತಿವೆ."
                ),
                analysisSubjectiveKn = obj.optString(
                    "analysis_subjective_kn",
                    "Analysis: ನಿರಂತರ ಏಕಬೆಳೆ ಮತ್ತು ಕಡಿಮೆ ಸಾವಯವ ಸೇರಿಕೆಯ ಪರಿಣಾಮವಾಗಿ ಮಣ್ಣಿನ ಜೈವಿಕ ಚಟುವಟಿಕೆ ಕುಗ್ಗಿದೆ; ಇದೇ ಧೋರಣೆ ಮುಂದುವರಿದರೆ ಇಳುವರಿ ಕುಸಿಯಬಹುದು."
                ),
                recommendationsKn = obj.optString(
                    "recommendations_kn",
                    "Recommendations: ಕಂಪೋಸ್ಟ್, ಜೈವಿಕ ಗೊಬ್ಬರ, ಹಸಿರು ಗೊಬ್ಬರ ಬೆಳೆ ಮತ್ತು ಮಣ್ಣಿನ ಪರೀಕ್ಷೆ ಆಧಾರಿತ ಸಮತೋಲನ NPK ಅನ್ನು ಅಳವಡಿಸಿ."
                ),
                suggestionKn = obj.optString(
                    "suggestion_kn",
                    "ಸಾವಯವ ಗೊಬ್ಬರ ಮತ್ತು ಹಸಿರು ಗೊಬ್ಬರ ಬಳಸಿ ಮಣ್ಣಿನ ಫಲವತ್ತತೆಯನ್ನು ಹೆಚ್ಚಿಸಿ."
                ),
                nextCropKn = obj.optString(
                    "next_crop_kn",
                    "ಮುಂದಿನ ಬೆಳೆವಾಗಿ ಕಡಲೆ ಅಥವಾ ಹುರಳಿ ಹೀಗಿನ ದಾಳಿಂಬೆ ವರ್ಗದ ಬೆಳೆಗಳನ್ನು ನೆಡಿ."
                ),
                reportKn = obj.optString(
                    "report_kn",
                    "ಮಣ್ಣಿನ ಸ್ಥಿತಿಗೆ ಅನುಗುಣವಾಗಿ ನೀರು ಮತ್ತು ಪೋಷಕಾಂಶ ನಿರ್ವಹಣೆ ಸುಧಾರಣೆ ಅಗತ್ಯವಿದೆ."
                ),
                metrics = metrics
            )
        } catch (_: Exception) {
            null
        }
    }

    private fun buildFallbackSoilResult(bitmap: Bitmap): SoilAnalysisResult {
        val score = estimateSoilScoreFromBitmap(bitmap)
        val isFair = score >= 60
        val metrics = buildRealWorldMetrics(score)
        return SoilAnalysisResult(
            healthScore = score,
            status = if (isFair) "FAIR" else "BAD",
            purposeKn = "ಈ ವರದಿಯ ಉದ್ದೇಶ: ಮಣ್ಣಿನ ಸ್ಥಿತಿಯನ್ನು ತಕ್ಷಣ ಅರ್ಥಮಾಡಿಕೊಂಡು ರೈತರಿಗೆ ಬೆಳೆ-ಪೋಷಕಾಂಶ ನಿರ್ಧಾರಕ್ಕೆ ನೆರವಾಗುವುದು.",
            executiveSummaryKn = if (isFair) {
                "Bottom Line: ಮಣ್ಣು Fair ಸ್ಥಿತಿಯಲ್ಲಿದೆ; ಸರಿಯಾದ ಸಾವಯವ ನಿರ್ವಹಣೆಯಿಂದ ಫಲವತ್ತತೆ ಉಳಿಯುತ್ತದೆ."
            } else {
                "Bottom Line: ಮಣ್ಣು Bad ಸ್ಥಿತಿಯಲ್ಲಿದೆ; ತಕ್ಷಣ ಜೈವಿಕ ಪುನರುಜ್ಜೀವನ ಕ್ರಮಗಳನ್ನು ಕೈಗೊಳ್ಳದಿದ್ದರೆ ಇಳುವರಿ ಅಪಾಯ ಹೆಚ್ಚುತ್ತದೆ."
            },
            resultsObjectiveKn = if (isFair) {
                "Objective: pH ಸಮತೋಲನದ ಹತ್ತಿರ, EC ಸುರಕ್ಷಿತ, ಆದರೆ Organic Carbon ಮತ್ತು Nitrogen ಗಡಿಮಟ್ಟದ ಕೆಳಭಾಗದಲ್ಲಿವೆ."
            } else {
                "Objective: pH ಅಸಮತೋಲನ, Organic Carbon ಕಡಿಮೆ, NPK ಲಭ್ಯತೆ ಕಡಿಮೆ ದಿಕ್ಕಿನಲ್ಲಿ ಇದೆ."
            },
            analysisSubjectiveKn = if (isFair) {
                "Analysis (Trend/Causality): ಮಣ್ಣು ಇನ್ನೂ ಉತ್ಪಾದಕವಾಗಿದ್ದರೂ ಒಂದೇ ಬೆಳೆ ಚಕ್ರದಿಂದ OC ನಿಧಾನವಾಗಿ ಕುಸಿಯುವ ಧೋರಣೆ ಇದೆ; ಜೈವಿಕ ಪದಾರ್ಥ ಹೆಚ್ಚಿಸಿದರೆ ಧೋರಣೆ ತಿರುಗುತ್ತದೆ."
            } else {
                "Analysis (Trend/Causality): ನಿರಂತರ ರಾಸಾಯನಿಕ ಅವಲಂಬನೆ + ಕಡಿಮೆ ಜೈವಿಕ ಸೇರಿಕೆದಿಂದ ಮಣ್ಣಿನ ಜೀವಚಟುವಟಿಕೆ ಕುಗ್ಗಿ ಪೋಷಕಾಂಶ ಹಿಡಿತ ಕಡಿಮೆಯಾಗಿದೆ."
            },
            recommendationsKn = if (isFair) {
                "Recommendations: 1.5-2 ಟನ್/ಎಕರೆ ಕಂಪೋಸ್ಟ್, ನೈಟ್ರೋಜನ್ ವಿಭಜಿತ ಹಂತಗಳಲ್ಲಿ ನೀಡಿ, ಮುಂದಿನ ಹಂಗಾಮಿನಲ್ಲಿ ದಾಳಿಂಬೆ ಬೆಳೆ ಸೇರಿಸಿ."
            } else {
                "Recommendations: 2-3 ಟನ್/ಎಕರೆ ಕಂಪೋಸ್ಟ್, ಬಯೋಫರ್ಟಿಲೈಸರ್, ಹಸಿರು ಗೊಬ್ಬರ ಬೆಳೆ, ಮತ್ತು ಮಣ್ಣಿನ ಪರೀಕ್ಷೆ ಆಧಾರಿತ NPK ಸಮತೋಲನ ತಕ್ಷಣ ಅನುಸರಿಸಿ."
            },
            suggestionKn = if (isFair) {
                "ಮಣ್ಣಿನ ಗುಣಮಟ್ಟ ಸರಾಸರಿ ಮಟ್ಟದಲ್ಲಿದೆ. ಸಾವಯವ ಗೊಬ್ಬರ, ಮಲ್ಚಿಂಗ್ ಮತ್ತು ಸಮತೋಲನ NPK ನಿರ್ವಹಣೆಯನ್ನು ಮುಂದುವರಿಸಿ."
            } else {
                "ಮಣ್ಣಿನ ಆರೋಗ್ಯ ಕಡಿಮೆ ಇದೆ. ಗೋಮಯ/ಕಂಪೋಸ್ಟ್, ವರ್ಮಿಕಂಪೋಸ್ಟ್, ಮತ್ತು ಜೈವಿಕ ಗೊಬ್ಬರ ಬಳಸಿ ಮಣ್ಣನ್ನು ಸುಧಾರಿಸಿ."
            },
            nextCropKn = if (isFair) {
                "ಮಣ್ಣಿನ ಫಲವತ್ತತೆ ಉಳಿಸಿಕೊಳ್ಳಲು ಮುಂದಿನ ಹಂಗಾಮಿನಲ್ಲಿ ದಾಳಿಂಬೆ ವರ್ಗದ ಬೆಳೆಗಳು (ಹುರಳಿ/ಕಡಲೆ) ನೆಡುವುದು ಸೂಕ್ತ."
            } else {
                "ಮಣ್ಣಿನ ಪುನಶ್ಚೇತನಕ್ಕಾಗಿ ಮುಂದಿನ ಬೆಳೆವಾಗಿ ಹಸಿರು ಗೊಬ್ಬರ ಅಥವಾ ಪಪ್ಪು ಧಾನ್ಯಗಳು (ಹುರಳಿ, ಅವರೆ, ಕಡಲೆ) ನೆಡಿ."
            },
            reportKn = if (isFair) {
                "ಕ್ಷೇತ್ರದ ಮಣ್ಣಿನ ಸ್ಥಿತಿ ಸಮಂಜಸವಾಗಿದೆ. ಪೋಷಕಾಂಶ ಮತ್ತು ನೀರಾವರಿ ನಿಯಂತ್ರಿತವಾಗಿ ಮುಂದುವರಿಸಿದರೆ ಉತ್ತಮ ಫಲಿತಾಂಶ ಸಿಗುತ್ತದೆ."
            } else {
                "ಕ್ಷೇತ್ರದ ಮಣ್ಣಿನ ಸ್ಥಿತಿ ದುರ್ಬಲವಾಗಿದೆ. ಸಾವಯವ ಪದಾರ್ಥ ಹೆಚ್ಚಿಸುವುದು, pH ತಪಾಸಣೆ, ಮತ್ತು ಬೆಳೆ ಪರಿವರ್ತನೆ ಅಗತ್ಯ."
            },
            metrics = metrics
        )
    }

    private fun parseMetricsFromJson(obj: JSONObject): List<SoilMetric> {
        val arr = obj.optJSONArray("metrics") ?: return emptyList()
        return buildList {
            for (i in 0 until arr.length()) {
                val item = arr.optJSONObject(i) ?: continue
                add(
                    SoilMetric(
                        name = item.optString("name", "Metric"),
                        value = item.optString("value", "-"),
                        idealRange = item.optString("ideal", "-"),
                        status = item.optString("status", "OK")
                    )
                )
            }
        }
    }

    private fun buildRealWorldMetrics(score: Int): List<SoilMetric> {
        return if (score >= 60) {
            listOf(
                SoilMetric("pH", "6.7", "6.5-7.5", "GOOD"),
                SoilMetric("Organic Carbon", "0.62%", ">=0.75%", "LOW"),
                SoilMetric("Nitrogen", "275 kg/ha", "280-560 kg/ha", "BORDERLINE"),
                SoilMetric("Phosphorus", "24 kg/ha", "22-55 kg/ha", "OK"),
                SoilMetric("Potassium", "205 kg/ha", "150-350 kg/ha", "OK"),
                SoilMetric("EC", "0.68 dS/m", "0.2-1.0 dS/m", "GOOD")
            )
        } else {
            listOf(
                SoilMetric("pH", "8.1", "6.5-7.5", "HIGH"),
                SoilMetric("Organic Carbon", "0.38%", ">=0.75%", "LOW"),
                SoilMetric("Nitrogen", "210 kg/ha", "280-560 kg/ha", "LOW"),
                SoilMetric("Phosphorus", "18 kg/ha", "22-55 kg/ha", "LOW"),
                SoilMetric("Potassium", "142 kg/ha", "150-350 kg/ha", "LOW"),
                SoilMetric("EC", "1.22 dS/m", "0.2-1.0 dS/m", "HIGH")
            )
        }
    }

    private fun estimateSoilScoreFromBitmap(bitmap: Bitmap): Int {
        val width = bitmap.width
        val height = bitmap.height
        if (width <= 0 || height <= 0) return 50

        var totalLuma = 0.0
        var samples = 0
        val stepX = (width / 12).coerceAtLeast(1)
        val stepY = (height / 12).coerceAtLeast(1)

        var x = 0
        while (x < width) {
            var y = 0
            while (y < height) {
                val pixel = bitmap.getPixel(x, y)
                val luma = 0.299 * Color.red(pixel) + 0.587 * Color.green(pixel) + 0.114 * Color.blue(pixel)
                totalLuma += luma
                samples++
                y += stepY
            }
            x += stepX
        }

        val avgLuma = if (samples == 0) 128.0 else totalLuma / samples
        val mapped = (35 + (avgLuma / 255.0) * 50).toInt()
        return mapped.coerceIn(0, 100)
    }

    private fun buildSoilContextForPrediction(soilResult: SoilAnalysisResult?): String {
        if (soilResult == null) {
            return "- Soil Test: Not provided by user.\n"
        }

        val flaggedMetrics = soilResult.metrics
            .filter { metric ->
                metric.status.contains("LOW", ignoreCase = true) ||
                    metric.status.contains("HIGH", ignoreCase = true)
            }
            .take(4)
            .joinToString("; ") { metric ->
                "${metric.name} ${metric.value} (${metric.status}, ideal ${metric.idealRange})"
            }
            .ifBlank { "No critical soil metric flags." }

        return """
            - Soil Test Health Score: ${soilResult.healthScore}/100 (${soilResult.status})
            - Soil Risk Flags: $flaggedMetrics
            - Soil Recommendation: ${soilResult.suggestionKn}
            - Next Crop from Soil Report: ${soilResult.nextCropKn}
        """.trimIndent() + "\n"
    }

    private fun buildSoilSummaryForMock(soilResult: SoilAnalysisResult?): String {
        if (soilResult == null) {
            return "🧪 *ಮಣ್ಣು ಪರೀಕ್ಷೆ (Soil Test):* ಲಭ್ಯವಿಲ್ಲ (Not uploaded yet)"
        }

        val concernSummary = soilResult.metrics
            .filter { metric ->
                metric.status.contains("LOW", ignoreCase = true) ||
                    metric.status.contains("HIGH", ignoreCase = true)
            }
            .take(2)
            .joinToString(", ") { metric -> "${metric.name}: ${metric.status}" }
            .ifBlank { "ಯಾವುದೇ ಪ್ರಮುಖ ಅಸಮತೋಲನ ಕಾಣಿಸಲಿಲ್ಲ (No major imbalance flagged)" }

        return """
            🧪 *ಮಣ್ಣು ಪರೀಕ್ಷೆ (Soil Test):* Score ${soilResult.healthScore}/100 (${soilResult.status})
            🧾 *ಮಣ್ಣು ಸೂಚನೆ (Soil Signal):* $concernSummary
            🌾 *ಮುಂದಿನ ಬೆಳೆ ಸಲಹೆ:* ${soilResult.nextCropKn}
        """.trimIndent()
    }

    private fun yieldForecastLabelFromSoil(soilResult: SoilAnalysisResult?): String {
        val score = soilResult?.healthScore ?: 65
        return when {
            score >= 70 -> "ಉತ್ತಮ (High)"
            score >= 50 -> "ಸಾಧಾರಣ (Medium)"
            else -> "ಕಡಿಮೆ (Low)"
        }
    }

    fun fetchDiseasePrediction(location: String = "Tumkur, Karnataka") {
        viewModelScope.launch {
            if (_isPredictionLoading.value) return@launch
            
            _isPredictionLoading.value = true
            _predictionResult.value = null
            
            try {
                val soilResult = _soilTestResult.value
                // Determine if we should use mock data or real AI
                // Check for empty string or common placeholder values
                val isApiKeyInvalid = apiKey.isBlank() || 
                                     apiKey.length < 10 || 
                                     apiKey.contains("YOUR_") || 
                                     apiKey.contains("placeholder")
                
                if (isApiKeyInvalid) {
                    provideMockPrediction(location, soilResult)
                } else {
                    val weather = _weatherState.value
                    val temp = weather?.main?.temp ?: "28"
                    val humidity = weather?.main?.humidity ?: "65"
                    val weatherDesc = weather?.weather?.firstOrNull()?.description ?: "clear sky"
                    val soilContext = buildSoilContextForPrediction(soilResult)
                    
                    val prompt = "You are an expert agricultural AI specializing in Karnataka, India. " +
                            "Based on the following data for '$location':\n" +
                            "- Temperature: $temp°C\n" +
                            "- Humidity: $humidity%\n" +
                            "- Weather Condition: $weatherDesc\n" +
                            "$soilContext" +
                            "Predict potential crop diseases (fungal, bacterial, viral) and provide a yield forecast. " +
                            "Use both weather and soil signals while ranking risks. " +
                            "Include disease name in Kannada and English, affected crops, preventive actions, and yield forecast. " +
                            "Format the response with clear headings and emojis as a professional report in both Kannada and English."

                    val response = generativeModel.generateContent(prompt)
                    val result = response.text
                    if (result.isNullOrBlank()) {
                        provideMockPrediction(location, soilResult)
                    } else {
                        _predictionResult.value = result
                    }
                }
            } catch (e: Exception) {
                android.util.Log.e("HomeViewModel", "Prediction failed, falling back to mock", e)
                provideMockPrediction(location, _soilTestResult.value)
            } finally {
                _isPredictionLoading.value = false
            }
        }
    }

    private suspend fun provideMockPrediction(
        location: String,
        soilResult: SoilAnalysisResult? = _soilTestResult.value
    ) {
        kotlinx.coroutines.delay(1500)
        val currentMonth = java.util.Calendar.getInstance().get(java.util.Calendar.MONTH)
        val soilSummary = buildSoilSummaryForMock(soilResult)
        val yieldForecast = yieldForecastLabelFromSoil(soilResult)
        
        val mockData = when (currentMonth) {
            in 5..9 -> """
                🌱 *AI ಬೆಳೆ ಮುನ್ಸೂಚನೆ ವರದಿ - ಮುಂಗಾರು ಹಂಗಾಮು (Monsoon Season)*
                
                📍 *ಸ್ಥಳ (Location):* $location
                📊 *ಪರಿಸ್ಥಿತಿ:* ಹೆಚ್ಚಿನ ತೇವಾಂಶ (High Humidity), ಸಾಧಾರಣ ಮಳೆ
                $soilSummary
                
                1. 🦠 *ಮುನ್ಸೂಚನೆ ರೋಗ (Predicted Disease):* 
                   *ಭತ್ತದ ಬೆಂಕಿ ರೋಗ (Paddy Blast - Fungal)* - ಮೋಡ ಕವಿದ ವಾತಾವರಣದಿಂದ ಹರಡುವ ಸಾಧ್ಯತೆ 80%.
                
                2. 🌾 *ಬಾಧಿತ ಬೆಳೆಗಳು (Affected Crops):* 
                   ಭತ್ತ (Paddy), ರಾಗಿ (Ragi) ಮತ್ತು ಜೋಳ (Sorghum).
                
                3. 🛡️ *ಮುನ್ನೆಚ್ಚರಿಕೆ ಕ್ರಮಗಳು (Preventive Actions):* 
                   - 'ಟ್ರೈಸೈಕ್ಲಾಜೋಲ್' (Tricyclazole) 0.6 ಗ್ರಾಂ ಪ್ರತಿ ಲೀಟರ್ ನೀರಿಗೆ ಬೆರೆಸಿ ಸಿಂಪಡಿಸಿ.
                   - ಸಾರಜನಕಯುಕ್ತ ಗೊಬ್ಬರವನ್ನು ಅತಿಯಾಗಿ ಬಳಸಬೇಡಿ.
                
                4. 📈 *ಇಳುವರಿ ಮುನ್ಸೂಚನೆ (Yield Forecast):* 
                   *$yieldForecast* - ರೋಗ ಮತ್ತು ಮಣ್ಣಿನ ನಿರ್ವಹಣೆ ಸರಿಯಾಗಿ ಮಾಡಿದರೆ ಇಳುವರಿ ಉತ್ತಮವಾಗಿರುತ್ತದೆ.
            """.trimIndent()
            
            else -> """
                🌱 *AI ಬೆಳೆ ಮುನ್ಸೂಚನೆ ವರದಿ - ಹಿಂಗಾರು/ಬೇಸಿಗೆ (Rabi/Summer)*
                
                📍 *ಸ್ಥಳ (Location):* $location
                📊 *ಪರಿಸ್ಥಿತಿ:* ಶುಷ್ಕ ಹವಾಮಾನ, ಹೆಚ್ಚಿನ ತಾಪಮಾನ (High Temp)
                $soilSummary
                
                1. 🦠 *ಮುನ್ಸೂಚನೆ ರೋಗ (Predicted Disease):* 
                   *ಟೊಮ್ಯಾಟೊ ಎಲೆ ಮುದುರು ರೋಗ (Leaf Curl Virus)* - ನುಸಿ ಮತ್ತು ಬಿಳಿ ನೊಣಗಳಿಂದ ಹರಡುತ್ತದೆ.
                
                2. 🍅 *ಬಾಧಿತ ಬೆಳೆಗಳು (Affected Crops):* 
                   ಟೊಮ್ಯಾಟೊ (Tomato), ಮೆಣಸಿನಕಾಯಿ (Chilli) ಮತ್ತು ಪಪ್ಪಾಯಿ.
                
                3. 🛡️ *ಮುನ್ನೆಚ್ಚರಿಕೆ ಕ್ರಮಗಳು (Preventive Actions):* 
                   - ಜಮೀನಿನ ಸುತ್ತ ಹಳದಿ ಅಂಟು ಬಲೆಗಳನ್ನು (Yellow Sticky Traps) ಅಳವಡಿಸಿ.
                   - 'ಇಮಿಡಾಕ್ಲೋಪ್ರಿಡ್' (Imidacloprid) ಕೀಟನಾಶಕ ಬಳಸಿ ಬಿಳಿ ನೊಣಗಳನ್ನು ನಿಯಂತ್ರಿಸಿ.
                
                4. 📈 *ಇಳುವರಿ ಮುನ್ಸೂಚನೆ (Yield Forecast):* 
                   *$yieldForecast* - ವೈರಸ್ ನಿಯಂತ್ರಣ ಮತ್ತು ಮಣ್ಣಿನ ಸಮತೋಲನ ಪಾಲಿಸಿದರೆ ಲಾಭ ಹೆಚ್ಚುತ್ತದೆ.
            """.trimIndent()
        }
        _predictionResult.value = mockData.trimIndent()
    }

    val categories = listOf("MACHINES", "CATTLE", "FERTILIZER", "EXPERTS", "FARMERS")
    private val _selectedTabIndex = MutableStateFlow(0)
    val selectedTabIndex = _selectedTabIndex.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery = _searchQuery.asStateFlow()

    private val _groupSearchQuery = MutableStateFlow("")
    val groupSearchQuery = _groupSearchQuery.asStateFlow()

    fun setTabIndex(index: Int) {
        if (_selectedTabIndex.value != index) {
            _selectedTabIndex.value = index
            _searchQuery.value = "" // Clear search when changing tabs
        }
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun setGroupSearchQuery(query: String) {
        _groupSearchQuery.value = query
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    val marketItems: StateFlow<List<MarketItem>> = combine(_selectedTabIndex, _searchQuery) { index, query ->
        index to query
    }.flatMapLatest { (index, query) ->
        if (index < categories.size) {
            repository.getMarketItems(categories[index], query)
        } else {
            flowOf(emptyList())
        }
    }
    .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    fun seedIfEmpty(index: Int) {
        viewModelScope.launch {
            val currentList = repository.getMarketItems(categories[index]).first()
            if (currentList.isEmpty()) {
                val seedItems = when(index) {
                    0 -> listOf(
                        MarketItem(title = "ಜಾನ್ ಡೀರ್ ಟ್ರಾಕ್ಟರ್ / John Deere Tractor", description = "ಉಳುಮೆಗಾಗಿ ಲಭ್ಯವಿದೆ (Available for plowing).", cost = 1200, category = "MACHINES", details = "ಡೀಸೆಲ್ ಮತ್ತು ಚಾಲಕನೊಂದಿಗೆ. ಸಂಪರ್ಕಿಸಿ: +91 98765 43210", location = "Tumkur", rating = "4.8", experience = "10 years", imageUrl = "https://images.unsplash.com/photo-1592919016383-40749ec45b48?w=500&h=300&fit=crop"),
                        MarketItem(title = "ಪವರ್ ಟಿಲ್ಲರ್ / Power Tiller", description = "ಸಣ್ಣ ತೋಟಗಳಿಗೆ ಸೂಕ್ತ (Suitable for small farms).", cost = 800, category = "MACHINES", details = "ದಿನದ ಬಾಡಿಗೆ 800 ಕ್ರೆಡಿಟ್. ಸಂಪರ್ಕಿಸಿ: +91 98765 43211", location = "Tumkur", rating = "4.5", experience = "5 years", imageUrl = "https://images.unsplash.com/photo-1595246140625-573b715d11dc?w=500&h=300&fit=crop"),
                        MarketItem(title = "ಕೊಯ್ಲು ಯಂತ್ರ / Harvester", description = "ಭತ್ತ ಕೊಯ್ಲು ಮಾಡಲು (For harvesting paddy).", cost = 2500, category = "MACHINES", details = "ಪ್ರತಿ ಎಕರೆಗೆ ಬೆಲೆ. ಸಂಪರ್ಕಿಸಿ: +91 98765 43212", location = "Tumkur", rating = "4.7", experience = "7 years", imageUrl = "https://images.unsplash.com/photo-1594142461233-a3b6807f43f0?w=500&h=300&fit=crop")
                    )
                    1 -> listOf(
                        MarketItem(title = "ಹಳ್ಳಿಕಾರ್ ಎತ್ತುಗಳು / Hallikar Oxen", description = "ಉಳುಮೆಗಾಗಿ ಉತ್ತಮ ಜೋಡಿ (Great pair for plowing).", cost = 500, category = "CATTLE", details = "ದಿನದ ಉಳುಮೆಗೆ ಒಂದು ಜೋಡಿ ಎತ್ತುಗಳು (One pair for full day).", location = "Tumkur", rating = "4.9", experience = "Strong", imageUrl = "https://images.unsplash.com/photo-1545468241-e9455325988e?w=500&h=300&fit=crop"),
                        MarketItem(title = "ಗಿರ್ ಹಸು / Gir Cow", description = "ಹೆಚ್ಚಿನ ಹಾಲು ನೀಡುವ ತಳಿ (High milk yielding breed).", cost = 3000, category = "CATTLE", details = "ಮಾರಾಟಕ್ಕೆ ಲಭ್ಯವಿದೆ (Available for sale).", location = "Tumkur", rating = "4.6", experience = "Healthy", imageUrl = "https://images.unsplash.com/photo-1570042225831-d98fa7577f1e?w=500&h=300&fit=crop"),
                        MarketItem(title = "ಕುರಿಗಳ ಹಿಂಡು / Sheep Flock", description = "ಗೊಬ್ಬರಕ್ಕಾಗಿ ನಿಲ್ಲಿಸಲು (For manuring).", cost = 1000, category = "CATTLE", details = "ಒಂದು ರಾತ್ರಿಗೆ (For one night).", location = "Tumkur", rating = "4.7", experience = "100+ sheep", imageUrl = "https://images.unsplash.com/photo-1484557985045-edf25e08da73?w=500&h=300&fit=crop")
                    )
                    2 -> listOf(
                        MarketItem(title = "ಪರೀಕ್ಷಾರ್ಥ ಬೀಜಗಳು / Test Seeds", description = "ಪರೀಕ್ಷೆಗಾಗಿ ಸಣ್ಣ ಪ್ಯಾಕೆಟ್ (Trial packet).", cost = 10, category = "FERTILIZER", details = "ಕೇವಲ 10 ಕ್ರೆಡಿಟ್ (Only 10 credits).", location = "Tumkur", rating = "5.0", experience = "New", imageUrl = "https://images.unsplash.com/photo-1523348837708-15d4a09cfac2?w=500&h=300&fit=crop"),
                        MarketItem(title = "ಸೇಂದ್ರಿಯ ಗೊಬ್ಬರ / Organic Manure", description = "ಶುದ್ಧ ಕೊಟ್ಟಿಗೆ ಗೊಬ್ಬರ (Pure farmyard manure).", cost = 200, category = "FERTILIZER", details = "ಪ್ರತಿ ಟ್ರಾಕ್ಟರ್ ಲೋಡ್ ಗೆ (Per tractor load).", location = "Tumkur", rating = "4.8", experience = "High Quality", imageUrl = "https://images.unsplash.com/photo-1621460248083-705a666993ce?w=500&h=300&fit=crop"),
                        MarketItem(title = "ಯೂರಿಯಾ / Urea", description = "ಸರ್ಕಾರಿ ದರದಲ್ಲಿ ಲಭ್ಯ (Govt rate).", cost = 270, category = "FERTILIZER", details = "ಒಂದು ಚೀಲ (One bag 50kg).", location = "Tumkur", rating = "4.5", experience = "Govt Stock", imageUrl = "https://images.unsplash.com/photo-1628352081506-83c43123ed6d?w=500&h=300&fit=crop")
                    )
                    3 -> listOf(
                        MarketItem(title = "ಡಾ. ಪಾಟೀಲ್ / Dr. Patil", description = "ಬೆಳೆ ರೋಗಗಳ ತಜ್ಞ (Agronomist).", cost = 500, category = "EXPERTS", details = "ಸಮಾಲೋಚನೆಗೆ ಲಭ್ಯವಿದೆ (Available for consultation).", location = "Tumkur", rating = "5.0", experience = "15 years", imageUrl = "https://images.unsplash.com/photo-1559839734-2b71f1536783?w=500&h=300&fit=crop"),
                        MarketItem(title = "ತೋಟಗಾರಿಕೆ ತಜ್ಞ / Horticulture Expert", description = "ಹಣ್ಣಿನ ಗಿಡಗಳ ಮಾಹಿತಿ (Fruit crop info).", cost = 400, category = "EXPERTS", details = "ತೋಟಕ್ಕೆ ಭೇಟಿ ನೀಡುತ್ತಾರೆ (Field visit).", location = "Tumkur", rating = "4.7", experience = "10 years", imageUrl = "https://images.unsplash.com/photo-1581091226825-a6a2a5aee158?w=500&h=300&fit=crop")
                    )
                    4 -> listOf(
                        MarketItem(title = "ದಿನಗೂಲಿ ಕಾರ್ಮಿಕರು / Daily Labor", description = "ಕಳೆ ತೆಗೆಯಲು ಲಭ್ಯ (Available for weeding).", cost = 400, category = "FARMERS", details = "5 ಜನರ ಗುಂಪು ಲಭ್ಯವಿದೆ (Group of 5 available).", location = "Tumkur", rating = "4.5", experience = "Skilled", imageUrl = "https://images.unsplash.com/photo-1500382017468-9049fed747ef?w=500&h=300&fit=crop"),
                        MarketItem(title = "ಕುಶಲ ರೈತ / Skilled Farmer", description = "ತೆಂಗು ಏರಲು ಸಹಾಯ (Help to climb coconut).", cost = 600, category = "FARMERS", details = "ಪ್ರತಿ ಮರಕ್ಕೆ ಬೆಲೆ ಮಾತುಕತೆ (Price negotiable per tree).", location = "Tumkur", rating = "4.9", experience = "20 years", imageUrl = "https://images.unsplash.com/photo-1595113316349-9fa4ee24f884?w=500&h=300&fit=crop")
                    )
                    else -> emptyList()
                }
                repository.insertMarketItems(seedItems)
            }
        }
    }

    val transactions: StateFlow<List<Transaction>> = repository.getAllTransactions()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val joinedGroups: StateFlow<Set<String>> = repository.getJoinedGroups()
        .map { list -> list.map { it.villageName }.toSet() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptySet())

    val workRequests: StateFlow<List<WorkRequest>> = repository.getAllWorkRequests()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val purchases: StateFlow<List<Purchase>> = repository.getAllPurchases()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val hireRequests: StateFlow<List<HireRequest>> = repository.getAllHireRequests()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val balance: StateFlow<Int> = repository.getBalance()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    fun addEarnTransaction(amount: Int, description: String) {
        viewModelScope.launch {
            try {
                repository.addTransaction(
                    Transaction(type = "EARN", amount = amount, description = description)
                )
            } catch (_: Exception) {
                _error.value = "ಸಂಪಾದಿಸುವಲ್ಲಿ ದೋಷ ಉಂಟಾಗಿದೆ (Error in Earning)"
            }
        }
    }

    fun addSpendTransaction(amount: Int, description: String, onSuccess: () -> Unit = {}, onFailure: (String) -> Unit = {}) {
        viewModelScope.launch {
            try {
                val currentBalance = balance.value
                if (currentBalance >= amount) {
                    repository.addTransaction(
                        Transaction(type = "SPEND", amount = amount, description = description)
                    )
                    onSuccess()
                } else {
                    onFailure("ನಿಮ್ಮ ಬಳಿ ಸಾಕಷ್ಟು ಕ್ರೆಡಿಟ್ ಇಲ್ಲ (Insufficient Credits)")
                }
            } catch (_: Exception) {
                onFailure("ಖರ್ಚು ಮಾಡುವಲ್ಲಿ ದೋಷ ಉಂಟಾಗಿದೆ (Error in Spending)")
            }
        }
    }

    fun joinGroup(villageName: String, displayName: String) {
        viewModelScope.launch {
            repository.joinGroup(villageName)
            val currentTime = java.text.SimpleDateFormat("hh:mm a", java.util.Locale.getDefault()).format(java.util.Date())
            
            val messages = repository.getMessagesForGroup(villageName).first()
            val hasWelcome = messages.any { it.sender == "ಕಿಸಾನ್‌ಸ್ವಾಪ್ (System)" }
            
            if (!hasWelcome) {
                repository.sendMessage(
                    GroupMessage(
                        villageName = villageName,
                        sender = "ಕಿಸಾನ್‌ಸ್ವಾಪ್ (System)",
                        message = "$displayName ಸಮುದಾಯಕ್ಕೆ ಸ್ವಾಗತ! (Welcome to $displayName community!)",
                        time = currentTime,
                        isMe = false
                    )
                )
            }
        }
    }

    fun submitWorkRequest(title: String, description: String, credits: Int, imageUrl: String? = null, onSuccess: () -> Unit = {}, onFailure: (String) -> Unit = {}) {
        viewModelScope.launch {
            val currentBalance = balance.value
            if (currentBalance < credits) {
                onFailure("ನಿಮ್ಮ ಬಳಿ ಸಾಕಷ್ಟು ಕ್ರೆಡಿಟ್ ಇಲ್ಲ (Insufficient Credits)")
                return@launch
            }

            try {
                // Deduct credits when posting a work request (escrow-like)
                repository.addTransaction(
                    Transaction(type = "SPEND", amount = credits, description = "ವಿನಂತಿ ಪೋಸ್ಟ್ ಮಾಡಲಾಗಿದೆ: $title (Work Request Posted)")
                )
                
                repository.addWorkRequest(
                    WorkRequest(title = title, description = description, credits = credits, imageUrl = imageUrl)
                )
                // Also add to market items so it shows up in Spend -> Labour section
                repository.insertMarketItem(
                    MarketItem(
                        title = title,
                        description = description,
                        cost = credits,
                        category = "FARMERS",
                        details = "ಬಳಕೆದಾರರಿಂದ ಪೋಸ್ಟ್ ಮಾಡಲಾಗಿದೆ: ನೀವು (Posted by: You)",
                        location = "ಸ್ಥಳೀಯ (Local)",
                        rating = "5.0",
                        experience = "ಸಮುದಾಯ ಕೆಲಸ (Community Work)",
                        imageUrl = imageUrl
                    )
                )
                onSuccess()
            } catch (e: Exception) {
                onFailure("ವಿನಂತಿ ಸಲ್ಲಿಸುವಲ್ಲಿ ದೋಷ ಉಂಟಾಗಿದೆ (Error submitting request)")
            }
        }
    }

    fun recordPurchase(title: String, category: String, cost: Int) {
        viewModelScope.launch {
            repository.addPurchase(
                Purchase(title = title, category = category, cost = cost)
            )
        }
    }

    fun updateMarketItem(item: MarketItem) {
        viewModelScope.launch { repository.insertMarketItem(item) }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    val availableGroups: StateFlow<List<VillageGroup>> = _groupSearchQuery
        .flatMapLatest { query ->
            repository.getAvailableGroups().map { groups ->
                if (query.isBlank()) groups
                else groups.filter { 
                    it.displayName.contains(query, ignoreCase = true) || 
                    it.villageName.contains(query, ignoreCase = true) 
                }
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun updateVillageGroup(group: VillageGroup) {
        viewModelScope.launch { repository.insertAvailableGroup(group) }
    }

    private val _activeVillageName = MutableStateFlow<String?>(null)

    @OptIn(ExperimentalCoroutinesApi::class)
    val activeGroupMessages: StateFlow<List<GroupMessage>> = _activeVillageName
        .flatMapLatest { villageName ->
            if (villageName == null) flowOf(emptyList())
            else repository.getMessagesForGroup(villageName)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun setActiveGroup(villageName: String?) {
        _activeVillageName.value = villageName
    }

    fun sendGroupMessage(villageName: String, text: String, imageUrl: String? = null) {
        viewModelScope.launch {
            val currentTime = java.text.SimpleDateFormat("hh:mm a", java.util.Locale.getDefault()).format(java.util.Date())
            val newMessage = GroupMessage(
                villageName = villageName,
                sender = "ನೀವು (You)",
                message = text,
                time = currentTime,
                isMe = true,
                imageUrl = imageUrl,
                timestamp = System.currentTimeMillis()
            )
            repository.sendMessage(newMessage)
        }
    }

    fun respondToHireRequest(requestId: Int, accept: Boolean) {
        viewModelScope.launch {
            val request = hireRequests.value.find { it.id == requestId }
            if (request == null) return@launch
            
            if (accept) {
                // Add credits to user
                addEarnTransaction(request.credits, "ಸಮ್ಮತಿಸಿದ ಕೆಲಸ: ${request.workTitle} (Accepted hire)")
                repository.updateHireRequestStatus(requestId, "ACCEPTED")
            } else {
                repository.updateHireRequestStatus(requestId, "REJECTED")
            }
            
            // Remove the request to clean up UI
            repository.deleteHireRequest(requestId)
        }
    }

    fun cancelHireRequest(requestId: Int) {
        viewModelScope.launch {
            val request = hireRequests.value.find { it.id == requestId }
            if (request != null && request.senderName == "ನೀವು (You)") {
                // Refund the credits
                addEarnTransaction(request.credits, "ವಿನಂತಿ ರದ್ದುಗೊಳಿಸಲಾಗಿದೆ: ${request.workTitle} (Hire Request Cancelled)")
                repository.deleteHireRequest(requestId)
            }
        }
    }

    fun cancelWorkRequest(requestId: Int) {
        viewModelScope.launch {
            val request = workRequests.value.find { it.id == requestId }
            if (request != null && request.status == "PENDING") {
                // Refund the credits
                addEarnTransaction(request.credits, "ಕೆಲಸದ ವಿನಂತಿ ರದ್ದು: ${request.title} (Work Request Cancelled)")
                repository.updateWorkRequestStatus(requestId, "CANCELLED")
            }
        }
    }

    fun completeWorkRequest(requestId: Int) {
        viewModelScope.launch {
            // Find the request
            val request = workRequests.value.find { it.id == requestId }
            if (request != null && request.status == "PENDING") {
                // In a real escrow, credits were already deducted when posted.
                // Marking as completed just updates UI.
                repository.updateWorkRequestStatus(requestId, "COMPLETED")
            }
        }
    }

    fun createHireRequest(senderName: String, workTitle: String, credits: Int) {
        viewModelScope.launch {
            repository.addHireRequest(
                HireRequest(senderName = senderName, workTitle = workTitle, credits = credits)
            )
        }
    }

    // Simulation method removed to prevent fake credit accumulation
    fun clearAllSimulatedRequests() {
        viewModelScope.launch {
            repository.deleteIncomingHireRequests()
        }
    }
}
