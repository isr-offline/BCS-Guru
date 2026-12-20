package isr.offlineproject.bcsguru.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import isr.offlineproject.bcsguru.repository.QuestionRepository
import isr.offlineproject.bcsguru.repository.SyllabusRepository

import androidx.lifecycle.AbstractSavedStateViewModelFactory
import androidx.lifecycle.SavedStateHandle
import androidx.savedstate.SavedStateRegistryOwner
import android.os.Bundle

class QuestionViewModelFactory(
    owner: SavedStateRegistryOwner,
    defaultArgs: Bundle? = null,
    private val repository: QuestionRepository,
    private val syllabusRepository: SyllabusRepository,
    private val dailyDoseRepository: isr.offlineproject.bcsguru.repository.DailyDoseRepository
) : AbstractSavedStateViewModelFactory(owner, defaultArgs) {
    override fun <T : ViewModel> create(
        key: String,
        modelClass: Class<T>,
        handle: SavedStateHandle
    ): T {
        if (modelClass.isAssignableFrom(QuestionViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return QuestionViewModel(handle, repository, syllabusRepository, dailyDoseRepository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
