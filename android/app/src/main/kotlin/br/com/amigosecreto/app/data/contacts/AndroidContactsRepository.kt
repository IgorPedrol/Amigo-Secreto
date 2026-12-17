package br.com.amigosecreto.app.data.contacts

import android.content.ContentResolver
import android.provider.ContactsContract
import br.com.amigosecreto.app.domain.model.ContactItem
import br.com.amigosecreto.app.domain.repository.ContactsRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Lê contatos da agenda nativa do Android em memória (Dispatchers.IO),
 * removendo duplicatas pelo número normalizado sem persistir nenhum dado.
 */
class AndroidContactsRepository(
    private val contentResolver: ContentResolver
) : ContactsRepository {

    companion object {
        private val NON_DIGITS = Regex("\\D")
    }

    override suspend fun loadPhoneContacts(): List<ContactItem> = withContext(Dispatchers.IO) {
        val projection = arrayOf(
            ContactsContract.CommonDataKinds.Phone._ID,
            ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME_PRIMARY,
            ContactsContract.CommonDataKinds.Phone.NUMBER
        )

        val sortOrder = "${ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME_PRIMARY} ASC"
        val uniqueByPhone = LinkedHashMap<String, ContactItem>()

        contentResolver.query(
            ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
            projection,
            null,
            null,
            sortOrder
        )?.use { cursor ->
            val idIdx = cursor.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Phone._ID)
            val nameIdx = cursor.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME_PRIMARY)
            val numberIdx = cursor.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Phone.NUMBER)

            while (cursor.moveToNext()) {
                val id = cursor.getString(idIdx) ?: continue
                val name = cursor.getString(nameIdx)?.trim().orEmpty()
                val rawPhone = cursor.getString(numberIdx)?.trim().orEmpty()
                val digits = rawPhone.replace(NON_DIGITS, "")

                if (name.isBlank() || digits.length < 8) continue

                val key = digits.takeLast(minOf(digits.length, 10))
                if (!uniqueByPhone.containsKey(key)) {
                    uniqueByPhone[key] = ContactItem(
                        id = id,
                        name = name,
                        phoneDisplay = rawPhone,
                        normalizedDigits = digits
                    )
                }
            }
        }

        uniqueByPhone.values.toList()
    }
}
