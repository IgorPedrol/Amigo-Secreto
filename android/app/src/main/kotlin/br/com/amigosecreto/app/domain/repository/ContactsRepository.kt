package br.com.amigosecreto.app.domain.repository

import br.com.amigosecreto.app.domain.model.ContactItem

interface ContactsRepository {
    suspend fun loadPhoneContacts(): List<ContactItem>
}
