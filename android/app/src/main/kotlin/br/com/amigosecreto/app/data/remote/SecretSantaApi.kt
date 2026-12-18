package br.com.amigosecreto.app.data.remote

import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.POST
import retrofit2.http.Url

interface SecretSantaApi {

    @POST
    suspend fun prepareDraw(
        @Url fullUrl: String,
        @Body request: SorteioRequestDto
    ): Response<SorteioPreparadoResponseDto>

    @POST
    suspend fun dispatchDraw(
        @Url fullUrl: String,
        @Body request: SorteioRequestDto
    ): Response<SorteioResponseDto>

    @POST
    suspend fun fetchProfile(
        @Url fullUrl: String,
        @Body request: ContatoPerfilRequestDto
    ): Response<ContatoPerfilResponseDto>
}
