package br.com.amigosecreto.app.data.contacts

import android.content.ContentResolver
import android.provider.ContactsContract
import br.com.amigosecreto.app.domain.model.ContactItem
import br.com.amigosecreto.app.domain.repository.ContactsRepository
import br.com.amigosecreto.app.domain.util.PhoneCheckResult
import br.com.amigosecreto.app.domain.util.PhoneKeyUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Lê contatos da agenda nativa do Android em memória (Dispatchers.IO),
 * valida contra o padrão do país do aparelho via libphonenumber e sinaliza
 * contatos sem DDD ou de outro país para conferência visual.
 */
class AndroidContactsRepository(
    private val contentResolver: ContentResolver
) : ContactsRepository {

    override suspend fun loadPhoneContacts(): List<ContactItem> = withContext(Dispatchers.IO) {
        val defaultRegion = PhoneKeyUtils.defaultRegionCode()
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
                val digits = PhoneKeyUtils.digitsOnly(rawPhone)

                if (name.isBlank() || digits.length < 7) continue

                val key = PhoneKeyUtils.comparisonKey(rawPhone) ?: continue
                if (!uniqueByPhone.containsKey(key)) {
                    val check = PhoneKeyUtils.analyzePhone(rawPhone, defaultRegion)
                    val (needsReview, notice) = when (check) {
                        is PhoneCheckResult.ValidLocal -> false to null
                        is PhoneCheckResult.DifferentCountry -> true to "outro país (+${check.countryCode} ${check.regionCode})"
                        PhoneCheckResult.NeedsReview -> {
                            val label = if (defaultRegion == "BR" && digits.length in 8..9) {
                                "sem DDD"
                            } else {
                                "fora do padrão $defaultRegion"
                            }
                            true to label
                        }
                    }

                    uniqueByPhone[key] = ContactItem(
                        id = id,
                        name = name,
                        phoneDisplay = rawPhone,
                        normalizedDigits = digits,
                        needsPhoneReview = needsReview,
                        phoneNotice = notice
                    )
                }
            }
        }

        uniqueByPhone.values.toList()
    }
}
