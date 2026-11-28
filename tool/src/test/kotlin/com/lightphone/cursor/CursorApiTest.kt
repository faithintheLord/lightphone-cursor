package com.lightphone.cursor

import com.lightphone.cursor.data.CredentialClear
import com.lightphone.cursor.data.CursorApi
import com.lightphone.cursor.data.CursorAuth
import com.lightphone.cursor.model.AgentId
import com.lightphone.cursor.model.ApiKey
import com.lightphone.cursor.model.CreateAgentRequest
import com.lightphone.cursor.model.CursorError
import com.lightphone.cursor.model.Pairing
import com.lightphone.cursor.model.RunId
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class CursorApiTest {
    @Test
    fun listsAgentsAndReadsRunResult() = runBlocking {
        val engine = MockEngine { request ->
            when {
                request.url.encodedPath == "/v1/agents" ->
                    respond(
                        content = """{"items":[{"id":"bc-1","name":"Add README","status":"IDLE","latestRunId":"run-1"}]}""",
                        status = HttpStatusCode.OK,
                        headers = jsonHeaders,
                    )
                request.url.encodedPath == "/v1/agents/bc-1/runs/run-1" ->
                    respond(
                        content = """{"id":"run-1","agentId":"bc-1","status":"FINISHED","result":"Done."}""",
                        status = HttpStatusCode.OK,
                        headers = jsonHeaders,
                    )
                else -> error("Unexpected ${request.url}")
            }
        }
        val api = api(engine)
        val agents = api.listAgents()
        assertEquals(1, agents.size)
        assertEquals("Add README", agents[0].name)
        val run = api.getRun(AgentId("bc-1"), RunId("run-1"))
        assertEquals("Done.", run.result)
    }

    @Test
    fun createAndFollowUp() = runBlocking {
        val engine = MockEngine { request ->
            when {
                request.url.encodedPath == "/v1/agents" && request.method.value == "POST" ->
                    respond(
                        content = """
                          {"agent":{"id":"bc-2","name":"Fix bug","status":"ACTIVE","latestRunId":"run-2"},
                           "run":{"id":"run-2","agentId":"bc-2","status":"CREATING"}}
                        """.trimIndent(),
                        status = HttpStatusCode.OK,
                        headers = jsonHeaders,
                    )
                request.url.encodedPath == "/v1/agents/bc-2/runs" && request.method.value == "POST" ->
                    respond(
                        content = """{"run":{"id":"run-3","agentId":"bc-2","status":"CREATING"}}""",
                        status = HttpStatusCode.OK,
                        headers = jsonHeaders,
                    )
                else -> error("Unexpected ${request.url} ${request.method}")
            }
        }
        val api = api(engine)
        val created = api.createAgent(CreateAgentRequest(prompt = "Fix the bug", repoUrl = "https://github.com/o/r"))
        assertEquals("bc-2", created.agent.id.value)
        assertEquals("run-2", created.run?.id?.value)
        val follow = api.followUp(AgentId("bc-2"), "Also add tests")
        assertEquals("run-3", follow.id.value)
    }

    @Test
    fun createWithoutRunLeavesNull() = runBlocking {
        val engine = MockEngine { request ->
            when {
                request.url.encodedPath == "/v1/agents" && request.method.value == "POST" ->
                    respond(
                        content = """{"agent":{"id":"bc-9","name":"No run","status":"ACTIVE"}}""",
                        status = HttpStatusCode.OK,
                        headers = jsonHeaders,
                    )
                else -> error("Unexpected ${request.url}")
            }
        }
        val created = api(engine).createAgent(CreateAgentRequest(prompt = "x"))
        assertEquals("bc-9", created.agent.id.value)
        assertEquals(null, created.run)
    }

    @Test
    fun decodeFailureIsUnexpectedNotNetwork() = runBlocking {
        val engine = MockEngine {
            respond(
                content = """{"items":"not-a-list"}""",
                status = HttpStatusCode.OK,
                headers = jsonHeaders,
            )
        }
        val error = assertFailsWith<CursorError.Unexpected> { api(engine).listAgents() }
        assertEquals(0, error.status)
        assertEquals("decode", error.code)
    }

    @Test
    fun mapsBusyAndUnauthorized() = runBlocking {
        var cleared = false
        val auth = CursorAuth(
            pairing = MutableStateFlow(Pairing(ApiKey("cursor_test_key_123456"))),
            clearAction = CredentialClear { cleared = true },
        )

        val busyEngine = MockEngine {
            respond(
                content = """{"error":{"code":"agent_busy","message":"busy"}}""",
                status = HttpStatusCode.Conflict,
                headers = jsonHeaders,
            )
        }
        val busyApi = CursorApi(auth, client = client(busyEngine), baseUrl = "https://api.cursor.com")
        assertFailsWith<CursorError.AgentBusy> {
            busyApi.followUp(AgentId("bc-1"), "hi")
        }

        val unauthEngine = MockEngine {
            respond(
                content = """{"error":{"code":"unauthorized","message":"bad key"}}""",
                status = HttpStatusCode.Unauthorized,
                headers = jsonHeaders,
            )
        }
        val unauthApi = CursorApi(auth, client = client(unauthEngine), baseUrl = "https://api.cursor.com")
        assertFailsWith<CursorError.Unauthorized> { unauthApi.me() }
        assertTrue(cleared)
    }

    private fun api(engine: MockEngine): CursorApi {
        val auth = CursorAuth(
            pairing = MutableStateFlow(Pairing(ApiKey("cursor_test_key_123456"))),
            clearAction = CredentialClear { },
        )
        return CursorApi(auth, client = client(engine), baseUrl = "https://api.cursor.com")
    }

    private fun client(engine: MockEngine) = HttpClient(engine) {
        expectSuccess = false
        install(ContentNegotiation) {
            json(Json { ignoreUnknownKeys = true })
        }
    }

    private val jsonHeaders = headersOf(HttpHeaders.ContentType, "application/json")
}
