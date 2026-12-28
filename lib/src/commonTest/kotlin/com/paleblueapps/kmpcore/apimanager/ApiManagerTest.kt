package com.paleblueapps.kmpcore.apimanager

import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.statement.HttpResponse
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.utils.io.ByteReadChannel
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.yield
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ApiManagerTest {

    @Test
    fun `cancelling the caller does not come back as a failed request`() = runTest {
        val serverReply = CompletableDeferred<Unit>()
        val apiManager = ApiManager(
            baseUrl = "https://api.example.com",
            client = HttpClient(MockEngine {
                serverReply.await()
                respond(ByteReadChannel("{}"), HttpStatusCode.OK)
            }),
        )

        var result: Result<HttpResponse>? = null
        val job = launch {
            result = apiManager.request(Endpoint("users", HttpMethod.Get))
        }
        yield()
        job.cancel()
        serverReply.complete(Unit)
        job.join()

        assertNull(result, "Cancelling the caller must not resume it with a result")
    }

    @Test
    fun `a failing request comes back as a failure`() = runTest {
        val apiManager = ApiManager(
            baseUrl = "https://api.example.com",
            client = HttpClient(MockEngine { throw IllegalStateException("no network") }),
        )

        val result = apiManager.request(Endpoint("users", HttpMethod.Get))

        assertTrue(result.isFailure)
        assertEquals("no network", result.exceptionOrNull()?.message)
    }

    @Test
    fun `a timeout inside the client does not cancel a live caller`() = runTest {
        val apiManager = ApiManager(
            baseUrl = "https://api.example.com",
            client = HttpClient(MockEngine { withTimeout(1) { awaitCancellation() } }),
        )

        var result: Result<HttpResponse>? = null
        launch { result = apiManager.request(Endpoint("users", HttpMethod.Get)) }.join()

        assertTrue(result?.isFailure == true, "A live caller must get the failure, got $result")
    }

    @Test
    fun `a request on a closed client comes back as a failure`() = runTest {
        val client = HttpClient(MockEngine { respond("{}") })
        val apiManager = ApiManager(baseUrl = "https://api.example.com", client = client)
        client.close()

        var result: Result<HttpResponse>? = null
        launch { result = apiManager.request(Endpoint("users", HttpMethod.Get)) }.join()

        assertTrue(result?.isFailure == true, "A live caller must get the failure, got $result")
    }
}
