package com.mechastra.app.data.remote

import com.mechastra.app.data.model.*
import okhttp3.MultipartBody
import okhttp3.RequestBody
import okhttp3.ResponseBody
import retrofit2.Response
import retrofit2.http.*

interface MechastraApiService {

    // Health
    @GET("health")
    suspend fun healthCheck(): Response<Map<String, Any>>

    // Authentication & User Management
    @FormUrlEncoded
    @POST("auth/token")
    suspend fun login(
        @Field("username") username: String,
        @Field("password") password: String
    ): Response<LoginResponse>

    @GET("auth/me")
    suspend fun getCurrentUser(): Response<UserAccount>

    @POST("auth/forgot-password")
    suspend fun forgotPassword(@Body request: ForgotPasswordRequest): Response<Map<String, Any>>

    @POST("auth/change-password")
    suspend fun changePassword(@Body request: ChangePasswordRequest): Response<Map<String, Any>>

    @GET("auth/users")
    suspend fun listUsers(): Response<List<UserAccount>>

    @POST("auth/users")
    suspend fun createUser(@Body request: UserCreateRequest): Response<UserAccount>

    @PATCH("auth/users/{userId}")
    suspend fun updateUser(
        @Path("userId") userId: String,
        @Body updates: Map<String, Any>
    ): Response<UserAccount>

    // Machines (Search, CRUD, QR Verification, QR Generation, Components, Spares)
    @GET("machines")
    suspend fun getMachines(
        @Query("q") query: String? = null,
        @Query("include_inactive") includeInactive: Boolean = false
    ): Response<List<MachineListItem>>

    @GET("machines/{id}")
    suspend fun getMachineById(@Path("id") id: String): Response<Machine>

    @POST("machines/qr/verify")
    suspend fun verifyMachineQr(@Body payload: Map<String, String>): Response<Machine>

    @POST("machines")
    suspend fun createMachine(@Body machine: MachineCreateRequest): Response<Machine>

    @PUT("machines/{id}")
    suspend fun updateMachine(
        @Path("id") id: String,
        @Body update: MachineUpdateRequest
    ): Response<Machine>

    @POST("machines/{id}/deactivate")
    suspend fun deactivateMachine(@Path("id") id: String): Response<Map<String, Any>>

    @DELETE("machines/{id}")
    suspend fun deleteMachine(@Path("id") id: String): Response<Map<String, Any>>

    @POST("machines/{id}/qr/regenerate")
    suspend fun regenerateQr(@Path("id") id: String): Response<Machine>

    @POST("machines/{id}/qr/deactivate")
    suspend fun deactivateQr(@Path("id") id: String): Response<Machine>

    @Streaming
    @GET("machines/{id}/qr-image")
    suspend fun downloadQrImage(@Path("id") id: String): Response<ResponseBody>

    @POST("machines/{id}/components")
    suspend fun addComponent(
        @Path("id") id: String,
        @Body component: ComponentCreateRequest
    ): Response<MachineComponent>

    @GET("machines/{id}/spare-parts")
    suspend fun getSpareParts(@Path("id") id: String): Response<List<SparePart>>

    @POST("machines/{id}/spare-parts")
    suspend fun addSparePart(
        @Path("id") id: String,
        @Body sparePart: SparePartCreateRequest
    ): Response<SparePart>

    // Documents & PDF Downloads / Uploads
    @GET("documents/machine/{id}")
    suspend fun getMachineDocuments(
        @Path("id") machineId: String,
        @Query("category") category: String? = null,
        @Query("current_only") currentOnly: Boolean = true
    ): Response<List<TechnicalDocument>>

    @Multipart
    @POST("documents/upload")
    suspend fun uploadDocument(
        @Part("machine_id") machineId: RequestBody,
        @Part("title") title: RequestBody,
        @Part("category") category: RequestBody,
        @Part("version") version: RequestBody,
        @Part file: MultipartBody.Part,
        @Part("extracted_text") extractedText: RequestBody? = null
    ): Response<TechnicalDocument>

    @Streaming
    @GET("documents/{docId}/download")
    suspend fun downloadDocument(@Path("docId") docId: String): Response<ResponseBody>

    // AI RAG Assistant & Chat History Sessions
    @POST("ai/ask")
    suspend fun askAiAssistant(@Body request: AiAskRequest): Response<AiAskResponse>

    @GET("ai/languages")
    suspend fun getSupportedLanguages(): Response<List<SupportedLanguage>>

    @GET("ai/sessions/{machineId}")
    suspend fun getChatSessions(@Path("machineId") machineId: String): Response<List<ChatSessionDto>>

    @POST("ai/sessions")
    suspend fun createChatSession(
        @Query("machine_id") machineId: String,
        @Query("title") title: String = "New Consultation",
        @Query("language") language: String = "en"
    ): Response<ChatSessionDto>

    @GET("ai/sessions/messages/{sessionId}")
    suspend fun getSessionMessages(@Path("sessionId") sessionId: String): Response<List<ChatMessageDto>>

    @DELETE("ai/sessions/{sessionId}")
    suspend fun clearChatSession(@Path("sessionId") sessionId: String): Response<Map<String, Any>>

    // Troubleshooting & Maintenance Records
    @GET("troubleshooting/machine/{id}")
    suspend fun getTroubleshootingGuides(@Path("id") machineId: String): Response<List<TroubleshootingGuide>>

    @POST("troubleshooting")
    suspend fun createTroubleshootingGuide(@Body guide: TroubleshootingGuideCreate): Response<TroubleshootingGuide>

    @GET("maintenance/machine/{id}")
    suspend fun getMaintenanceRecords(@Path("id") machineId: String): Response<List<MaintenanceRecord>>

    @POST("maintenance")
    suspend fun createMaintenanceRecord(@Body record: MaintenanceRecordCreate): Response<MaintenanceRecord>
}
