package br.com.amigosecreto.app

import android.app.Application
import android.content.Context
import br.com.amigosecreto.app.data.contacts.AndroidContactsRepository
import br.com.amigosecreto.app.data.remote.RemoteDrawRepository
import br.com.amigosecreto.app.data.remote.SecretSantaApi
import br.com.amigosecreto.app.domain.repository.ContactsRepository
import br.com.amigosecreto.app.domain.repository.DrawRepository
import com.google.gson.Gson
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

/**
 * Container leve de Injeção de Dependência (Manual DI recomendada pela documentação oficial Android).
 * Sem banco local e sem logging de payloads HTTP (privacidade by design).
 */
class AppContainer(context: Context) {

    private val gson = Gson()

    private val okHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(120, TimeUnit.SECONDS) // Sorteios maiores levam ~2s por participante (anti-spam)
        .writeTimeout(30, TimeUnit.SECONDS)
        .build()

    private val retrofit = Retrofit.Builder()
        .baseUrl(BuildConfig.DEFAULT_API_BASE_URL)
        .client(okHttpClient)
        .addConverterFactory(GsonConverterFactory.create(gson))
        .build()

    private val api: SecretSantaApi = retrofit.create(SecretSantaApi::class.java)

    val contactsRepository: ContactsRepository = AndroidContactsRepository(context.contentResolver)
    val drawRepository: DrawRepository = RemoteDrawRepository(api, gson)
}

class AmigoSecretoApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
