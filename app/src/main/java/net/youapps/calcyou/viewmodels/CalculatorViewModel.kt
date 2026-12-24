package net.youapps.calcyou.viewmodels

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import net.youapps.calcyou.CalculatorApplication
import net.youapps.calcyou.data.CalculatorEvent
import net.youapps.calcyou.data.EventHandler
import net.youapps.calcyou.data.HistoryEntry
import net.youapps.calcyou.data.HistoryStore
import net.youapps.calcyou.data.evaluator.TrigonometricMode
import net.youapps.calcyou.data.insertText

class CalculatorViewModel(context: Context) : ViewModel() {

    private val historyStore = HistoryStore(context)
    private val eventHandler =
        EventHandler(context, onUpdateHistory = this::onUpdateHistory)

    var displayText by mutableStateOf(TextFieldValue(""))
    var resultPreviewText by mutableStateOf<String?>(null)

    val history = mutableStateListOf<HistoryEntry>().apply {
        addAll(historyStore.load())
    }

    val trigonometricMode = mutableStateOf(TrigonometricMode.RADIAN)

    fun setExpression(text: String) {
        displayText = TextFieldValue(text, selection = TextRange(text.length))
        updatePreview()
    }

    /**
     * Appends a history result if the current input ends with an operator or opening parenthesis;
     * otherwise replaces the current expression with the selected result.
     */
    fun useHistoryResult(result: String) {
        val current = displayText.text
        val lastChar = current.trimEnd().lastOrNull()
        val shouldAppend = lastChar != null && lastChar in charArrayOf('+', '-', '−', '*', '×', '/', '÷', '^', '(')
        displayText = if (shouldAppend) {
            displayText.insertText(result)
        } else {
            TextFieldValue(result, selection = TextRange(result.length))
        }
        updatePreview()
    }

    fun deleteHistoryEntry(id: Long) {
        history.removeAll { it.id == id }
        historyStore.save(history)
    }

    fun clearHistory() {
        history.clear()
        historyStore.save(history)
    }

    fun onEvent(event: CalculatorEvent) {
        displayText = eventHandler.processEvent(event, displayText, trigonometricMode)
        if (displayText.text.isBlank() || event == CalculatorEvent.Evaluate) {
            resultPreviewText = null
        } else {
            updatePreview()
        }
    }

    private fun updatePreview() {
        if (displayText.text.isBlank()) {
            resultPreviewText = null
            return
        }
        runCatching {
            resultPreviewText = eventHandler.evaluateResult(displayText.text, trigonometricMode)
        }.onFailure {
            resultPreviewText = null
        }
    }

    private fun onUpdateHistory(expression: String, result: String) {
        val entry = HistoryEntry(
            id = System.nanoTime(),
            expression = expression,
            result = result,
            timestamp = System.currentTimeMillis()
        )
        history.add(entry)
        if (history.size > 100) {
            history.removeAt(0)
        }
        historyStore.save(history)
    }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                val application = this[APPLICATION_KEY] as CalculatorApplication
                CalculatorViewModel(application)
            }
        }
    }
}
