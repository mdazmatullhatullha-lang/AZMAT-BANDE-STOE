package com.example.data.remote

import okhttp3.ResponseBody
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

interface StoreApiService {

    @GET(".")
    suspend fun checkRootReachability(): Response<ResponseBody>

    @GET("{endpoint}")
    suspend fun probeEndpoint(
        @Header("Authorization") authHeader: String?,
        @Path(value = "endpoint", encoded = true) endpoint: String
    ): Response<ResponseBody>

    @GET("api/store/config")
    suspend fun getStoreConfig(): Response<StoreConfigDto>

    @GET("api/catalog")
    suspend fun getCatalog(): Response<CatalogResponseDto>

    @POST("api/customers/login")
    suspend fun loginCustomer(
        @Body request: CustomerAuthRequestDto
    ): Response<CustomerAuthResponseDto>

    @POST("api/customers/register")
    suspend fun registerCustomer(
        @Body request: CustomerAuthRequestDto
    ): Response<CustomerAuthResponseDto>

    @POST("api/orders")
    suspend fun submitOrder(
        @Header("Authorization") authHeader: String?,
        @Body request: OrderSubmissionDto
    ): Response<OrderResponseDto>

    @GET("api/orders/{orderId}")
    suspend fun getOrderStatus(
        @Header("Authorization") authHeader: String?,
        @Path("orderId") orderId: String
    ): Response<OrderResponseDto>

    @POST("api/demands")
    suspend fun submitDemand(
        @Header("Authorization") authHeader: String?,
        @Body request: DemandSubmissionDto
    ): Response<DemandResponseDto>

    @GET("api/rewards")
    suspend fun getRewards(
        @Header("Authorization") authHeader: String?,
        @Query("customerId") customerId: String
    ): Response<RewardsSummaryDto>
}
