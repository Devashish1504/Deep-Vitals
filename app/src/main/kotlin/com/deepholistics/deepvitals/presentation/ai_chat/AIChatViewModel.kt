package com.deepholistics.deepvitals.presentation.ai_chat

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.deepholistics.deepvitals.domain.model.ChatMessage
import com.deepholistics.deepvitals.domain.repository.HealthRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.util.UUID
import javax.inject.Inject
import android.content.Context
import android.net.Uri
import com.deepholistics.deepvitals.data.local.dao.ChatDao
import com.deepholistics.deepvitals.data.local.dao.ReportChunkDao
import com.deepholistics.deepvitals.data.local.entity.ChatEntity
import com.deepholistics.deepvitals.data.local.entity.ReportChunkEntity
import com.deepholistics.deepvitals.utils.ReportProcessorUtil
import kotlinx.coroutines.Dispatchers
import org.json.JSONArray
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

data class AIChatState(
    val messages: List<ChatMessage> = emptyList(),
    val isTyping: Boolean = false,
    val error: String? = null,
    val reportUploadStatus: String? = null,
    val pendingImages: List<Uri> = emptyList(),
    val pendingDocs: List<Uri> = emptyList()
)

@HiltViewModel
class AIChatViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val healthRepository: HealthRepository,
    private val chatDao: ChatDao,
    private val reportChunkDao: ReportChunkDao
) : ViewModel() {

    private val _state = MutableStateFlow(AIChatState())
    val state: StateFlow<AIChatState> = _state.asStateFlow()

    init {
        viewModelScope.launch(Dispatchers.IO) {
            chatDao.getAllMessages().collect { entities ->
                if (entities.isEmpty()) {
                    // Welcome message
                    val welcomeMsg = ChatEntity(
                        id = UUID.randomUUID().toString(),
                        content = "Hey! 👋 I'm your DeepVitals AI companion. I can help you with fitness advice, nutrition tips, hydration reminders, sleep optimization, and understanding your biomarkers.\n\nHow can I help you today?",
                        isFromUser = false
                    )
                    chatDao.insertMessage(welcomeMsg)
                } else {
                    val messages = entities.map { ChatMessage(it.id, it.content, it.isFromUser, it.timestamp, it.imageUris.split(",").filter { uri -> uri.isNotBlank() }) }
                    _state.update { it.copy(messages = messages) }
                }
            }
        }
    }

    fun processUploadedReport(context: Context, uri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            _state.update { it.copy(reportUploadStatus = "Extracting text from PDF...") }
            
            // Memory safe extraction
            val totalPages = ReportProcessorUtil.getPdfPageCount(context, uri)
            if (totalPages == 0) {
                _state.update { it.copy(reportUploadStatus = "Failed to read PDF or document is empty.") }
                return@launch
            }

            val fullTextBuilder = StringBuilder()
            val batchSize = 3
            var currentPage = 1
            
            while (currentPage <= totalPages) {
                val endPage = minOf(currentPage + batchSize - 1, totalPages)
                val batchText = ReportProcessorUtil.extractTextFromPdfRange(context, uri, currentPage, endPage)
                fullTextBuilder.append(batchText).append("\n")
                
                System.gc() // Memory safety as requested
                currentPage += batchSize
            }
            
            val fullText = fullTextBuilder.toString()
            if (fullText.isBlank()) {
                _state.update { it.copy(reportUploadStatus = "Failed to extract text from PDF.") }
                return@launch
            }

            _state.update { it.copy(reportUploadStatus = "Analyzing and building knowledge base...") }
            val chunks = ReportProcessorUtil.chunkText(fullText)
            
            // Do NOT delete previous chunks to support multiple document uploads
            // reportChunkDao.deleteAll()
            
            val offset = reportChunkDao.getAllChunks().size
            val entities = chunks.mapIndexed { index, text ->
                val embedding = ReportProcessorUtil.generateEmbedding(text)
                val jsonArray = JSONArray()
                embedding.forEach { jsonArray.put(it.toDouble()) }
                
                ReportChunkEntity(
                    chunkId = "chunk_${offset + index}_${System.currentTimeMillis()}",
                    text = text,
                    embeddingJson = jsonArray.toString()
                )
            }
            
            reportChunkDao.insertAll(entities)
            _state.update { it.copy(reportUploadStatus = "✅ Health Report successfully processed & stored!") }
            
            // Clear status after 3 seconds
            kotlinx.coroutines.delay(3000)
            _state.update { it.copy(reportUploadStatus = null) }
        }
    }

    fun sendMessage(content: String) {
        if (content.isBlank()) return

        val userMessage = ChatMessage(
            id = UUID.randomUUID().toString(),
            content = content,
            isFromUser = true,
            imageUris = _state.value.pendingImages.map { it.toString() }
        )

        _state.update {
            it.copy(
                isTyping = true,
                error = null,
                pendingImages = emptyList() // Clear images after sending
            )
        }

        viewModelScope.launch(Dispatchers.IO) {
            chatDao.insertMessage(ChatEntity(userMessage.id, userMessage.content, userMessage.isFromUser, userMessage.timestamp, userMessage.imageUris.joinToString(",")))
            
            // Convert pending images to base64
            val currentImagesBase64 = userMessage.imageUris.mapNotNull { uriStr ->
                try {
                    val uri = Uri.parse(uriStr)
                    val inputStream = context.contentResolver.openInputStream(uri)
                    val bytes = inputStream?.readBytes()
                    android.util.Base64.encodeToString(bytes, android.util.Base64.DEFAULT)
                } catch (e: Exception) {
                    e.printStackTrace()
                    null
                }
            }

            val result = healthRepository.generateAIResponse(
                messages = _state.value.messages + userMessage,
                userContext = "",
                currentImagesBase64 = currentImagesBase64
            )

            val aiResponse = ChatMessage(
                id = UUID.randomUUID().toString(),
                content = result.getOrElse { "I'm having trouble connecting. Please try again." },
                isFromUser = false
            )
            
            chatDao.insertMessage(ChatEntity(aiResponse.id, aiResponse.content, aiResponse.isFromUser, aiResponse.timestamp, ""))
            
            _state.update { it.copy(isTyping = false) }
        }
    }

    fun clearAllChatHistory() {
        viewModelScope.launch(Dispatchers.IO) {
            chatDao.deleteAllMessages()
            _state.update { it.copy(messages = emptyList()) }
        }
    }

    fun deleteChatHistoryForDate(dateStr: String) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val sdf = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
                val date = sdf.parse(dateStr) ?: return@launch
                
                val calendar = Calendar.getInstance()
                calendar.time = date
                calendar.set(Calendar.HOUR_OF_DAY, 0)
                calendar.set(Calendar.MINUTE, 0)
                calendar.set(Calendar.SECOND, 0)
                calendar.set(Calendar.MILLISECOND, 0)
                val startOfDay = calendar.timeInMillis
                
                calendar.set(Calendar.HOUR_OF_DAY, 23)
                calendar.set(Calendar.MINUTE, 59)
                calendar.set(Calendar.SECOND, 59)
                calendar.set(Calendar.MILLISECOND, 999)
                val endOfDay = calendar.timeInMillis
                
                chatDao.deleteMessagesByDateRange(startOfDay, endOfDay)
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    fun attachImage(uri: Uri) {
        _state.update { it.copy(pendingImages = it.pendingImages + uri) }
    }

    fun removeImage(uri: Uri) {
        _state.update { it.copy(pendingImages = it.pendingImages - uri) }
    }
}
