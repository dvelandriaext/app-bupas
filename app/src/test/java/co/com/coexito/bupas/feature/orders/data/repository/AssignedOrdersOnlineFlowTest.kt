package co.com.coexito.bupas.feature.orders.data.repository

import co.com.coexito.bupas.feature.collection.data.repository.OrderWorkflowRepositoryImpl

import co.com.coexito.bupas.core.config.AppEnvironment
import co.com.coexito.bupas.core.config.EnvironmentConfig
import co.com.coexito.bupas.core.network.ApiResultUnwrapInterceptor
import co.com.coexito.bupas.core.network.AuthHeaderInterceptor
import co.com.coexito.bupas.core.network.ClientHeadersInterceptor
import co.com.coexito.bupas.core.security.SessionTokenProvider
import co.com.coexito.bupas.feature.collection.data.local.InMemoryFieldCollectionLocalDataSource
import co.com.coexito.bupas.feature.auth.data.local.SessionLocalDataSource
import co.com.coexito.bupas.data.remote.api.OrderApiService
import co.com.coexito.bupas.domain.shared.BupasUserRole
import co.com.coexito.bupas.domain.shared.OrdenStatus
import co.com.coexito.bupas.domain.shared.UserSession
import co.com.coexito.bupas.feature.orders.domain.usecase.GetAssignedOrdersUseCase
import co.com.coexito.bupas.feature.orders.domain.usecase.ValidateDateRangeUseCase
import co.com.coexito.bupas.feature.orders.presentation.OrdersInboxUiEvent
import co.com.coexito.bupas.feature.orders.presentation.OrdersInboxViewModel
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory

@OptIn(ExperimentalCoroutinesApi::class)
class AssignedOrdersOnlineFlowTest {

    private val testDispatcher = StandardTestDispatcher()
    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        encodeDefaults = true
    }

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `flujo online Mis ordenes envia Bearer token CDA y cabeceras de cliente hacia v1 ordenes-recoleccion asignadas`() =
        runTest(testDispatcher) {
            val capturedRequests = CopyOnWriteArrayList<Request>()
            val firstCallLatch = CountDownLatch(1)
            val secondCallLatch = CountDownLatch(2)
            val cdaToken = "cda.jwt.token.abc123"
            val sessionDataSource = InMemorySessionDataSource(
                UserSession(
                    userId = "100",
                    username = "CONDUCTOR.PRUEBA",
                    fullName = "Juan Carlos Pérez",
                    email = "conductor@coexito.com.co",
                    role = BupasUserRole.CONDUCTOR,
                    cedi = "CEDI Cali",
                    accessToken = cdaToken,
                    refreshToken = "refresh.token",
                    ssoAccessToken = cdaToken,
                    isTwoFactorVerified = true
                )
            )

            val okHttp = OkHttpClient.Builder()
                .addInterceptor(
                    ClientHeadersInterceptor(
                        deviceIdProvider = { "android-test-device" },
                        appVersion = "1.0.99"
                    )
                )
                .addInterceptor(authHeaderInterceptor(sessionDataSource, cdaToken))
                .addInterceptor(ApiResultUnwrapInterceptor(json))
                .addInterceptor { chain ->
                    capturedRequests.add(chain.request())
                    firstCallLatch.countDown()
                    secondCallLatch.countDown()
                    Response.Builder()
                        .request(chain.request())
                        .protocol(Protocol.HTTP_1_1)
                        .code(200)
                        .message("OK")
                        .body(
                            BACKEND_ASSIGNED_ORDERS_ENVELOPE.toResponseBody(
                                "application/json; charset=utf-8".toMediaType()
                            )
                        )
                        .build()
                }
                .build()

            val apiService = Retrofit.Builder()
                .baseUrl("https://api.test/api/")
                .client(okHttp)
                .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
                .build()
                .create(OrderApiService::class.java)

            val repository = OrderWorkflowRepositoryImpl(
                orderApiService = apiService,
                localDataSource = InMemoryFieldCollectionLocalDataSource(),
                ioDispatcher = testDispatcher,
                environmentConfig = EnvironmentConfig(
                    environment = AppEnvironment.DEV,
                    apiBaseUrl = "https://api.test/api/",
                    rsaPublicKey = "",
                    useFakeData = false,
                    isHttpLoggingEnabled = false
                ),
                json = json
            )

            val viewModel = OrdersInboxViewModel(
                getAssignedOrdersUseCase = GetAssignedOrdersUseCase(repository),
                validateDateRangeUseCase = ValidateDateRangeUseCase()
            )
            advanceUntilIdle()
            assertTrue(firstCallLatch.await(5, TimeUnit.SECONDS))
            viewModel.uiState.first { !it.isLoading }

            // Simula pulsar el botón "Mis órdenes" para refrescar contra backend
            viewModel.onEvent(OrdersInboxUiEvent.OnRefreshOrders)
            advanceUntilIdle()
            assertTrue(secondCallLatch.await(5, TimeUnit.SECONDS))
            val uiState = viewModel.uiState.first { !it.isLoading }

            assertEquals(2, capturedRequests.size)
            val request = capturedRequests.last()
            assertEquals("GET", request.method)
            assertEquals("/api/v1/ordenes-recoleccion/asignadas", request.url.encodedPath)
            assertEquals("Bearer $cdaToken", request.header("Authorization"))
            assertEquals("MOBILE_ANDROID", request.header("X-Client-Channel"))
            assertEquals("android-test-device", request.header("X-Device-Id"))
            assertEquals("1.0.99", request.header("X-App-Version"))

            assertFalse(uiState.isLoading)
            assertNull(uiState.errorMessage)
            assertEquals(1, uiState.totalCount)
            assertEquals(1, uiState.orders.size)

            val order = uiState.orders.first()
            assertEquals("19594", order.numeroSolicitud)
            assertEquals("OM-889450", order.identificadorOm)
            assertEquals("100 - CEDI CALI", order.cedi)
            assertEquals("2026-12-23", order.fechaRecoleccion)
            assertEquals("890300211-4", order.nitCliente)
            assertEquals("SERVITECA EL DORADO S.A.S.", order.razonSocialCliente)
            assertEquals("Av. 3N # 45-12", order.direccionRecogida)
            assertEquals("Cali", order.ciudad)
            assertEquals("Valle del Cauca", order.departamento)
            assertEquals(OrdenStatus.EN_ATENCION, order.estado)
            assertEquals("POS-Posconsumo", order.tipoDevolucion)
            assertEquals(2, order.articulos.size)
            assertEquals("04_001", order.articulos.first().codigoArticulo)
            assertEquals(10, order.articulos.first().cantidadInicial)
            assertEquals(8, order.articulos.first().cantidadActa)
            assertEquals(1, order.provenientes.size)
        }

    @Test
    fun `flujo online con respuesta 401 invalida la sesion y propaga mensaje del backend`() =
        runTest(testDispatcher) {
            val sessionDataSource = InMemorySessionDataSource(
                UserSession(
                    userId = "100",
                    username = "CONDUCTOR.PRUEBA",
                    fullName = "Juan Carlos Pérez",
                    email = "conductor@coexito.com.co",
                    role = BupasUserRole.CONDUCTOR,
                    cedi = "CEDI Cali",
                    accessToken = "expired.token",
                    refreshToken = "refresh.token",
                    ssoAccessToken = "expired.token",
                    isTwoFactorVerified = true
                )
            )

            val okHttp = OkHttpClient.Builder()
                .addInterceptor(authHeaderInterceptor(sessionDataSource, "expired.token"))
                .addInterceptor(ApiResultUnwrapInterceptor(json))
                .addInterceptor { chain ->
                    Response.Builder()
                        .request(chain.request())
                        .protocol(Protocol.HTTP_1_1)
                        .code(401)
                        .message("Unauthorized")
                        .body(
                            """{"code":"JWT-01","message":"Token de sesión expirado"}"""
                                .toResponseBody("application/json; charset=utf-8".toMediaType())
                        )
                        .build()
                }
                .build()

            val apiService = Retrofit.Builder()
                .baseUrl("https://api.test/api/")
                .client(okHttp)
                .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
                .build()
                .create(OrderApiService::class.java)

            val repository = OrderWorkflowRepositoryImpl(
                orderApiService = apiService,
                localDataSource = InMemoryFieldCollectionLocalDataSource(),
                ioDispatcher = testDispatcher,
                environmentConfig = EnvironmentConfig(
                    environment = AppEnvironment.DEV,
                    apiBaseUrl = "https://api.test/api/",
                    rsaPublicKey = "",
                    useFakeData = false,
                    isHttpLoggingEnabled = false
                ),
                json = json
            )

            val result = repository.getAssignedOrders()
            advanceUntilIdle()
            assertTrue(result.isFailure)
            assertEquals("Token de sesión expirado", result.exceptionOrNull()?.message)
            assertNull(sessionDataSource.sessionFlow.first())
        }

    private class InMemorySessionDataSource(
        initial: UserSession?
    ) : SessionLocalDataSource {
        private val state = MutableStateFlow(initial)
        override val sessionFlow: Flow<UserSession?> = state

        override suspend fun saveSession(session: UserSession) {
            state.value = session
        }

        override suspend fun clearSession() {
            state.value = null
        }
    }

    private fun authHeaderInterceptor(
        sessionDataSource: SessionLocalDataSource,
        token: String
    ): AuthHeaderInterceptor {
        val tokenProvider = SessionTokenProvider().apply { updateAccessToken(token) }
        val applicationScope = CoroutineScope(SupervisorJob() + testDispatcher)
        return AuthHeaderInterceptor(sessionDataSource, tokenProvider, applicationScope)
    }

    private companion object {
        val BACKEND_ASSIGNED_ORDERS_ENVELOPE = """
            {
              "success": true,
              "status": 200,
              "message": "Órdenes consultadas exitosamente.",
              "data": {
                "content": [
                  {
                    "solicitudId": 19594,
                    "recollectionOm": "OM-889450",
                    "orderDate": "2026-12-20T09:15:00-05:00",
                    "requestDate": "2026-12-20T09:15:00-05:00",
                    "devolutionTypeCode": "POS",
                    "devolutionTypeDescription": "Posconsumo",
                    "observations": "Portería solicita documento.",
                    "primaryEmail": "ambiental@eldorado.com",
                    "branch": {
                      "branchId": 1,
                      "code": "100",
                      "name": "CEDI CALI"
                    },
                    "seller": {
                      "sellerId": 10,
                      "code": "V01",
                      "fullName": "Carlos Pérez"
                    },
                    "customer": {
                      "customerErpId": 500,
                      "nit": "890300211-4",
                      "businessName": "SERVITECA EL DORADO S.A.S.",
                      "email": "cliente@eldorado.com"
                    },
                    "pickupAddress": {
                      "bupasAddressId": 77,
                      "address": "Av. 3N # 45-12",
                      "department": "Valle del Cauca",
                      "city": "Cali"
                    },
                    "planning": {
                      "planningId": 301,
                      "scheduledPickupDate": "2026-12-23T08:00:00-05:00",
                      "driverDocument": "1098765432",
                      "driverName": "Juan Carlos Pérez",
                      "vehiclePlate": "WXY482"
                    },
                    "fieldCollection": {
                      "fieldCollectionId": 401,
                      "status": "EN_ATENCION",
                      "attentionStartedAt": "2026-12-23T08:30:00-05:00",
                      "appliesProvenients": true
                    },
                    "items": [
                      {
                        "detailId": 1,
                        "referenceCode": "04_001",
                        "referenceDescription": "BATERIA AUTO 42R",
                        "requestedQuantity": 10,
                        "actaQuantity": 8,
                        "unitWeightKg": 14.5,
                        "purchaseUnitValue": 55000.0
                      },
                      {
                        "detailId": 2,
                        "referenceCode": "04_002",
                        "referenceDescription": "BATERIA MOTO 12V",
                        "requestedQuantity": 5,
                        "actaQuantity": 5,
                        "unitWeightKg": 4.0,
                        "purchaseUnitValue": 18000.0
                      }
                    ],
                    "provenients": [
                      {
                        "provenientId": 901,
                        "nit": "805019223-1",
                        "businessName": "Taller El Cruce",
                        "batteryType": "AUTO",
                        "batteryQuantity": 4,
                        "phone": "3154829011",
                        "email": "contacto@taller.com"
                      }
                    ]
                  }
                ],
                "page": 0,
                "size": 50,
                "totalElements": 1,
                "totalPages": 1,
                "first": true,
                "last": true
              },
              "timestamp": "2026-12-27T09:10:00-05:00"
            }
        """.trimIndent()
    }
}
