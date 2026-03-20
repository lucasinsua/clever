package com.clever.api

import com.clever.data.model.OrdersResponse
import com.clever.data.model.PaymentsResponse
import com.clever.data.model.RefundsResponse
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.Path
import retrofit2.http.Query

interface CloverApiService {

    @GET("v3/merchants/{mId}/orders")
    suspend fun getOrders(
        @Path("mId") merchantId: String,
        @Header("Authorization") token: String,
        @Query("limit") limit: Int = 100,
        @Query("expand") expand: String = "lineItems,payments"
    ): OrdersResponse

    @GET("v3/merchants/{mId}/payments")
    suspend fun getPayments(
        @Path("mId") merchantId: String,
        @Header("Authorization") token: String,
        @Query("limit") limit: Int = 100,
        @Query("expand") expand: String = "order,tender,cardTransaction"
    ): PaymentsResponse

    @GET("v3/merchants/{mId}/refunds")
    suspend fun getRefunds(
        @Path("mId") merchantId: String,
        @Header("Authorization") token: String,
        @Query("limit") limit: Int = 100
    ): RefundsResponse
}
