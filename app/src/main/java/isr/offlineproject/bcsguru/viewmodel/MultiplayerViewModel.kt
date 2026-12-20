package isr.offlineproject.bcsguru.viewmodel

import android.app.Application
import android.net.nsd.NsdServiceInfo
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import isr.offlineproject.bcsguru.model.Question
import isr.offlineproject.bcsguru.service.MultiplayerManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class MultiplayerState {
    IDLE, HOSTING, DISCOVERING, CONNECTING, CONNECTED, IN_BATTLE, FINISHED, ERROR
}

data class MultiplayerUIState(
    val state: MultiplayerState = MultiplayerState.IDLE,
    val discoveredServices: List<NsdServiceInfo> = emptyList(),
    val isHost: Boolean = false,
    val opponentName: String = "প্রতিপক্ষ",
    val questions: List<Question> = emptyList(),
    val currentQuestionIndex: Int = 0,
    val selectedAnswers: Map<Int, Int> = emptyMap(),
    val myScore: Double = 0.0,
    val myCorrectAnswers: Int = 0,
    val myWrongAnswers: Int = 0,
    val opponentScore: Double = 0.0,
    val opponentProgress: Int = 0,
    val timeLimitSeconds: Int = 120,
    val remainingTimeSeconds: Int = 120,
    val gainedXp: Int = 0,
    val negativeMarkingEnabled: Boolean = false,
    val competitionName: String = "বিসিএস মাস্টার ব্যাটেল",
    val requiresPassword: Boolean = false,
    val authError: String? = null,
    val handshakeComplete: Boolean = false,
    val errorMessage: String? = null,
    val winner: String? = null,
    val isFinished: Boolean = false,
    val isOpponentFinished: Boolean = false,
    val hostQrCode: android.graphics.Bitmap? = null,
    val isScanning: Boolean = false,
    val opponentFinalScore: Double? = null
)

class MultiplayerViewModel(application: Application) : AndroidViewModel(application) {
    private val TAG = "MultiplayerVM"
    private val multiplayerManager = MultiplayerManager(application)
    private var timerJob: kotlinx.coroutines.Job? = null
    
    // Callback to sync XP with QuestionViewModel
    var onGameFinished: ((Int) -> Unit)? = null

    private val _uiState = MutableStateFlow(MultiplayerUIState())
    val uiState: StateFlow<MultiplayerUIState> = _uiState

    init {
        multiplayerManager.onServiceDiscovered = { service ->
            Log.d(TAG, "Service discovered: ${service.serviceName}")
            _uiState.update { it.copy(
                discoveredServices = (it.discoveredServices + service).distinctBy { s -> s.serviceName }
            )}
        }
        
        multiplayerManager.onConnected = {
            Log.d(TAG, "Connected! isHost=${_uiState.value.isHost}")
            _uiState.update { it.copy(state = MultiplayerState.CONNECTED, errorMessage = null) }
        }
        
        multiplayerManager.onMessageReceived = { message ->
            handleMessage(message)
        }
        
        multiplayerManager.onDisconnected = {
            Log.d(TAG, "Disconnected from peer")
            val currentState = _uiState.value.state
            // Don't show disconnect error if game is already finished
            if (currentState != MultiplayerState.FINISHED) {
                _uiState.update { it.copy(
                    state = MultiplayerState.ERROR,
                    errorMessage = "প্রতিপক্ষ সংযোগ বিচ্ছিন্ন হয়েছে"
                )}
            }
        }
        
        multiplayerManager.onError = { error ->
            Log.e(TAG, "Error: $error")
            _uiState.update { it.copy(state = MultiplayerState.ERROR, errorMessage = error) }
        }

        multiplayerManager.onHostStarted = { ip, port ->
            Log.d(TAG, "Host started at $ip:$port")
            generateQrCode(ip, port)
        }
    }

    fun startHosting(name: String, password: String?) {
        _uiState.update { MultiplayerUIState(
            state = MultiplayerState.HOSTING, 
            isHost = true,
            competitionName = name
        ) }
        multiplayerManager.hostGame(name, password)
    }

    fun startDiscovery() {
        _uiState.update { MultiplayerUIState(state = MultiplayerState.DISCOVERING, isHost = false) }
        multiplayerManager.discoverGames()
    }

    fun connectToService(service: NsdServiceInfo) {
        _uiState.update { it.copy(
            state = MultiplayerState.CONNECTING,
            competitionName = service.serviceName.removePrefix("🔒 ").trim()
        ) }
        multiplayerManager.connectToService(service)
    }

    fun connectToDirectAddress(host: String, port: Int) {
        if (_uiState.value.state == MultiplayerState.CONNECTING) return
        _uiState.update { it.copy(state = MultiplayerState.CONNECTING) }
        multiplayerManager.connectToDirectAddress(host, port)
    }

    fun startScanning() {
        _uiState.update { it.copy(isScanning = true) }
    }

    fun stopScanning() {
        _uiState.update { it.copy(isScanning = false) }
    }

    fun submitPassword(password: String) {
        multiplayerManager.sendMessage(MultiplayerManager.MultiplayerMessage.AuthResponse(password))
    }

    fun initAndStartGame(
        topic: String?, 
        questions: List<Question>, 
        timeLimitSeconds: Int,
        negativeMarking: Boolean
    ) {
        if (!_uiState.value.isHost) return
        val compName = _uiState.value.competitionName
        Log.d(TAG, "initAndStartGame: ${questions.size} questions, topic=$topic, time=$timeLimitSeconds, neg=$negativeMarking")
        
        // Update local state immediately
        _uiState.update { it.copy(
            questions = questions,
            state = MultiplayerState.IN_BATTLE,
            currentQuestionIndex = 0,
            myScore = 0.0,
            opponentScore = 0.0,
            timeLimitSeconds = timeLimitSeconds,
            remainingTimeSeconds = timeLimitSeconds,
            negativeMarkingEnabled = negativeMarking
        )}
        
        startTimer(timeLimitSeconds)

        // Send messages sequentially
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            multiplayerManager.sendMessageSync(
                MultiplayerManager.MultiplayerMessage.GameInit(
                    topic, questions, timeLimitSeconds, compName, negativeMarking
                )
            )
            multiplayerManager.sendMessageSync(
                MultiplayerManager.MultiplayerMessage.StartGame(System.currentTimeMillis())
            )
        }
    }

    fun goToNextQuestion() {
        _uiState.update { it.copy(
            currentQuestionIndex = (it.currentQuestionIndex + 1).coerceAtMost(it.questions.size - 1)
        )}
    }

    fun goToPreviousQuestion() {
        _uiState.update { it.copy(
            currentQuestionIndex = (it.currentQuestionIndex - 1).coerceAtLeast(0)
        )}
    }

    fun skipQuestion() {
        val currentState = _uiState.value
        if (currentState.currentQuestionIndex < currentState.questions.size - 1) {
            goToNextQuestion()
        }
    }

    fun submitAnswer(index: Int, optionIndex: Int) {
        val currentState = _uiState.value
        if (index >= currentState.questions.size) return
        
        // RESTRICTION: Do not allow changing an already submitted answer
        if (currentState.selectedAnswers.containsKey(index)) return
        
        val updatedAnswers = currentState.selectedAnswers + (index to optionIndex)
        
        // Recalculate scores
        var correctCount = 0
        var wrongCount = 0
        updatedAnswers.forEach { (idx, opt) ->
            if (opt == currentState.questions[idx].correctAnswer) {
                correctCount++
            } else {
                wrongCount++
            }
        }
        
        // real-time score is now just correct count
        val newScore = correctCount.toDouble()
        
        _uiState.update { it.copy(
            selectedAnswers = updatedAnswers,
            myScore = newScore,
            myCorrectAnswers = correctCount,
            myWrongAnswers = wrongCount
        )}
        
        // Progress is how many have been answered
        val progressCount = updatedAnswers.size
        multiplayerManager.sendMessage(
            MultiplayerManager.MultiplayerMessage.PlayerProgress(progressCount, newScore)
        )
        
        // Auto-move if we just answered the "current" one and it's not the last
        if (index == currentState.currentQuestionIndex && index < currentState.questions.size - 1) {
            goToNextQuestion()
        }

        // Check if all answered to potentially finish
        if (updatedAnswers.size >= currentState.questions.size) {
            // We don't auto-finish here to allow review, 
            // but we could if the user wants it.
            // For now, let's keep it manual via a button we'll add to UI.
        }
    }

    fun finalizeBattle() {
        _uiState.update { it.copy(isFinished = true) }
        val currentState = _uiState.value
        
        // Calculate final score for message only
        val finalScore = if (currentState.negativeMarkingEnabled) {
            currentState.myCorrectAnswers.toDouble() - (currentState.myWrongAnswers * 0.25)
        } else {
            currentState.myScore
        }
        
        finishGame(finalScore)
    }

    private fun finishGame(finalScore: Double) {
        multiplayerManager.sendMessage(MultiplayerManager.MultiplayerMessage.GameFinished(finalScore))
        checkWinner()
    }

    private fun handleMessage(message: MultiplayerManager.MultiplayerMessage) {
        when (message) {
            is MultiplayerManager.MultiplayerMessage.GameInit -> {
                Log.d(TAG, "Received GameInit for ${message.competitionName}")
                _uiState.update { it.copy(
                    questions = message.questions,
                    timeLimitSeconds = message.timeLimitSeconds,
                    remainingTimeSeconds = message.timeLimitSeconds,
                    competitionName = message.competitionName,
                    negativeMarkingEnabled = message.negativeMarkingEnabled
                ) }
            }
            is MultiplayerManager.MultiplayerMessage.StartGame -> {
                Log.d(TAG, "Received StartGame")
                val state = _uiState.value
                _uiState.update { it.copy(
                    state = MultiplayerState.IN_BATTLE,
                    currentQuestionIndex = 0,
                    myScore = 0.0,
                    opponentScore = 0.0,
                    remainingTimeSeconds = state.timeLimitSeconds
                ) }
                startTimer(state.timeLimitSeconds)
            }
            is MultiplayerManager.MultiplayerMessage.PlayerProgress -> {
                _uiState.update { it.copy(
                    opponentProgress = message.questionIndex,
                    opponentScore = message.score
                )}
            }
            is MultiplayerManager.MultiplayerMessage.AuthRequest -> {
                if (message.requiresPassword) {
                    _uiState.update { it.copy(requiresPassword = true) }
                } else {
                    _uiState.update { it.copy(handshakeComplete = true) }
                }
            }
            is MultiplayerManager.MultiplayerMessage.AuthResult -> {
                if (message.success) {
                    _uiState.update { it.copy(requiresPassword = false, handshakeComplete = true, authError = null) }
                } else {
                    _uiState.update { it.copy(authError = message.message) }
                }
            }
            is MultiplayerManager.MultiplayerMessage.GameFinished -> {
                _uiState.update { it.copy(
                    opponentFinalScore = message.finalScore,
                    isOpponentFinished = true
                ) }
                checkWinner()
            }
            is MultiplayerManager.MultiplayerMessage.Ping -> {
                // Ignore pings — they're just keepalive
            }
            is MultiplayerManager.MultiplayerMessage.AuthResponse -> {
                // Handled at network level in MultiplayerManager
            }
        }
    }

    private fun checkWinner() {
        val state = _uiState.value
        if (state.state == MultiplayerState.FINISHED) return

        val timeOut = state.remainingTimeSeconds <= 0
        val bothFinished = state.isFinished && state.isOpponentFinished

        if (bothFinished || timeOut) {
            timerJob?.cancel()
            
            val myFinalScore = if (state.negativeMarkingEnabled) {
                state.myCorrectAnswers.toDouble() - (state.myWrongAnswers * 0.25)
            } else {
                state.myScore
            }
            
            // For opponent, we need to consider negative marks if enabled
            val oppFinalScore = if (state.negativeMarkingEnabled) {
                val currentOppScore = state.opponentFinalScore ?: state.opponentScore
                val currentOppProgress = state.opponentProgress
                // Derive wrong answers: progress - correct_count (score acts as correct count in real-time)
                val wrongCount = (currentOppProgress - currentOppScore.toInt()).coerceAtLeast(0)
                currentOppScore - (wrongCount * 0.25)
            } else {
                state.opponentFinalScore ?: state.opponentScore
            }
            
            val winnerText = when {
                myFinalScore > oppFinalScore -> "আপনি জিতেছেন! 🏆"
                myFinalScore < oppFinalScore -> "প্রতিপক্ষ জিতেছে!"
                else -> "ড্র! 🤝"
            }
            
            // Calculate XP based on correct answers and final win bonus
            val baseParticipation = 10
            val correctXp = state.myCorrectAnswers * 10
            val bonus = when {
                myFinalScore > oppFinalScore -> 50
                myFinalScore == oppFinalScore -> 20
                else -> 0
            }
            val totalXp = (baseParticipation + correctXp + bonus).coerceAtLeast(0)

            _uiState.update { it.copy(
                state = MultiplayerState.FINISHED,
                winner = winnerText,
                myScore = myFinalScore,
                opponentScore = oppFinalScore,
                gainedXp = totalXp
            ) }
            
            // If we didn't manually finish (e.g. timeout), send our final score now
            if (!state.isFinished) {
                finishGame(myFinalScore)
            }
            
            onGameFinished?.invoke(totalXp)
        }
    }

    private fun startTimer(seconds: Int) {
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            var remaining = seconds
            while (remaining > 0) {
                kotlinx.coroutines.delay(1000)
                remaining--
                _uiState.update { it.copy(remainingTimeSeconds = remaining) }
            }
            Log.d(TAG, "Timer reached zero!")
            checkWinner()
        }
    }

    fun resetToIdle() {
        timerJob?.cancel()
        multiplayerManager.stopAll()
        _uiState.update { MultiplayerUIState() }
    }

    private fun generateQrCode(ip: String, port: Int) {
        viewModelScope.launch {
            try {
                val writer = com.google.zxing.qrcode.QRCodeWriter()
                val data = "$ip:$port"
                val bitMatrix = writer.encode(data, com.google.zxing.BarcodeFormat.QR_CODE, 512, 512)
                val width = bitMatrix.width
                val height = bitMatrix.height
                val bitmap = android.graphics.Bitmap.createBitmap(width, height, android.graphics.Bitmap.Config.RGB_565)
                for (x in 0 until width) {
                    for (y in 0 until height) {
                        bitmap.setPixel(x, y, if (bitMatrix.get(x, y)) android.graphics.Color.BLACK else android.graphics.Color.WHITE)
                    }
                }
                _uiState.update { it.copy(hostQrCode = bitmap) }
            } catch (e: Exception) {
                Log.e(TAG, "Error generating QR code: ${e.message}")
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        timerJob?.cancel()
        multiplayerManager.stopAll()
    }
}
