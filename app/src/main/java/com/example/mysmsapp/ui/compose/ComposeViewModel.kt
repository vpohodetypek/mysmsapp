package com.example.mysmsapp.ui.compose

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.mysmsapp.data.entity.Contact
import com.example.mysmsapp.data.repository.ContactRepository
import com.example.mysmsapp.sms.AppSmsManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class ComposeState(
    val recipients: List<String> = emptyList(),
    val body: String = "",
    val attachments: List<Uri> = emptyList(),
    val suggestions: List<Contact> = emptyList(),
    val isSending: Boolean = false,
    val error: String? = null
)

class ComposeViewModel(
    private val contactRepository: ContactRepository,
    private val smsManager: AppSmsManager
) : ViewModel() {
    private val recipientsFlow = MutableStateFlow<List<String>>(emptyList())
    private val bodyFlow = MutableStateFlow("")
    private val attachmentsFlow = MutableStateFlow<List<Uri>>(emptyList())
    private val isSendingFlow = MutableStateFlow(false)
    private val errorFlow = MutableStateFlow<String?>(null)
    private val queryFlow = MutableStateFlow("")

    private val contactsFlow = contactRepository.getAllContacts()

    val state: StateFlow<ComposeState> = combine(
        recipientsFlow, bodyFlow, attachmentsFlow, isSendingFlow, errorFlow
    ) { recipients, body, attachments, isSending, error ->
        ComposeState(recipients, body, attachments, emptyList(), isSending, error)
    }.combine(contactsFlow) { st, contacts -> st to contacts }
        .combine(queryFlow) { (st, contacts), query ->
            val suggestions = if (query.isBlank()) emptyList() else contacts.filter {
                it.displayName.contains(query, true) || it.phoneNumber.contains(query, true)
            }
            st.copy(suggestions = suggestions)
        }
        .stateIn(viewModelScope, SharingStarted.Lazily, ComposeState())

    fun setQuery(q: String) { queryFlow.value = q }
    fun setBody(b: String) { bodyFlow.value = b }
    fun setRecipients(list: List<String>) { recipientsFlow.value = list }
    fun addAttachment(uri: Uri) { attachmentsFlow.value = attachmentsFlow.value + uri }
    fun removeAttachment(uri: Uri) { attachmentsFlow.value = attachmentsFlow.value - uri }

    fun send(subscriptionId: Int?) {
        val recipients = recipientsFlow.value
        val body = bodyFlow.value
        viewModelScope.launch {
            try {
                isSendingFlow.emit(true)
                // For now, only SMS one-to-one
                if (recipients.isNotEmpty()) {
                    smsManager.sendSmsMessage(recipients.first(), body, subscriptionId)
                }
                isSendingFlow.emit(false)
            } catch (t: Throwable) {
                errorFlow.emit(t.message)
                isSendingFlow.emit(false)
            }
        }
    }
}


