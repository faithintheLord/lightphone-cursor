package com.lightphone.cursor.data

import com.lightphone.cursor.model.AgentDetail
import com.lightphone.cursor.model.AgentId
import com.lightphone.cursor.model.AgentSummary
import com.lightphone.cursor.model.CreateAgentRequest
import com.lightphone.cursor.model.CreatedAgent
import com.lightphone.cursor.model.CursorError
import com.lightphone.cursor.model.Me
import com.lightphone.cursor.model.RepoRef
import com.lightphone.cursor.model.RunDetail
import com.lightphone.cursor.model.RunId
import com.lightphone.cursor.model.RunSummary
import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.request.HttpRequestBuilder
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.parameter
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.contentType
import io.ktor.http.isSuccess
import io.ktor.serialization.kotlinx.json.json
import java.io.IOException
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.serialization.SerializationException
import kotlinx.serialization.encodeToString

class CursorApi(
    private val auth: CursorAuth,
    private val client: HttpClient = defaultClient(),
    private val baseUrl: String = API,
) {
    suspend fun me(): Me {
        val text = getText("/v1/me")
        return decode<MeDto>(text).toMe()
    }

    suspend fun listAgents(limit: Int = 20): List<AgentSummary> {
        val text = getText("/v1/agents", "limit" to limit.toString())
        return decode<AgentListDto>(text).items.map { it.toSummary() }
    }

    suspend fun getAgent(id: AgentId): AgentDetail {
        val text = getText("/v1/agents/${id.value}")
        return decode<AgentDto>(text).toDetail()
    }

    suspend fun listRuns(id: AgentId, limit: Int = 20): List<RunSummary> {
        val text = getText("/v1/agents/${id.value}/runs", "limit" to limit.toString())
        return decode<RunListDto>(text).items.map { it.toSummary(id.value) }
    }

    suspend fun getRun(agentId: AgentId, runId: RunId): RunDetail {
        val text = getText("/v1/agents/${agentId.value}/runs/${runId.value}")
        return decode<RunDto>(text).toDetail(agentId.value)
    }

    suspend fun createAgent(request: CreateAgentRequest): CreatedAgent {
        val body = CreateAgentBody(
            prompt = PromptBody(request.prompt),
            name = request.name,
            repos = request.repoUrl?.let { listOf(RepoBody(url = it)) },
            autoCreatePR = request.autoCreatePr,
        )
        val text = postText("/v1/agents", body)
        return decode<CreateAgentResponseDto>(text).toCreated()
    }

    suspend fun followUp(agentId: AgentId, prompt: String): RunSummary {
        val body = FollowUpBody(PromptBody(prompt))
        val text = postText("/v1/agents/${agentId.value}/runs", body)
        return decode<FollowUpResponseDto>(text).run.toSummary(agentId.value)
    }

    suspend fun listRepositories(): List<RepoRef> {
        val text = getText("/v1/repositories")
        return decode<RepoListDto>(text).items.map { it.toRepo() }
    }

    private suspend fun getText(path: String, vararg params: Pair<String, String>): String {
        val response = raw { key ->
            client.get("$baseUrl$path") {
                bearer(key)
                params.forEach { (name, value) -> parameter(name, value) }
            }
        }
        return readSuccess(response)
    }

    private suspend inline fun <reified T> postText(path: String, body: T): String {
        val response = raw { key ->
            client.post("$baseUrl$path") {
                bearer(key)
                contentType(ContentType.Application.Json)
                setBody(cursorJson.encodeToString(body))
            }
        }
        return readSuccess(response)
    }

    private suspend fun raw(block: suspend (String) -> HttpResponse): HttpResponse {
        val key = auth.requireApiKey().value
        return try {
            block(key)
        } catch (e: CancellationException) {
            throw e
        } catch (e: CursorError) {
            throw e
        } catch (_: IOException) {
            throw CursorError.Network
        } catch (_: Exception) {
            throw CursorError.Network
        }
    }

    private inline fun <reified T> decode(text: String): T = try {
        cursorJson.decodeFromString<T>(text)
    } catch (e: CancellationException) {
        throw e
    } catch (e: SerializationException) {
        throw CursorError.Unexpected(0, "decode")
    } catch (e: IllegalArgumentException) {
        throw CursorError.Unexpected(0, "decode")
    }

    private suspend fun readSuccess(response: HttpResponse): String {
        if (response.status.isSuccess()) return response.bodyAsText()
        throw mapError(response)
    }

    private suspend fun mapError(response: HttpResponse): CursorError {
        val bodyText = runCatching { response.bodyAsText() }.getOrDefault("")
        val code = runCatching {
            cursorJson.decodeFromString<ApiErrorBody>(bodyText).error?.code
        }.getOrNull()
        return when (response.status) {
            HttpStatusCode.Unauthorized -> {
                auth.clear()
                CursorError.Unauthorized
            }
            HttpStatusCode.Forbidden -> CursorError.Forbidden
            HttpStatusCode.NotFound -> CursorError.NotFound
            HttpStatusCode.Conflict -> CursorError.AgentBusy
            HttpStatusCode.TooManyRequests -> {
                val retry = response.headers[HttpHeaders.RetryAfter]?.toIntOrNull()
                CursorError.RateLimited(retry)
            }
            else -> CursorError.Unexpected(response.status.value, code)
        }
    }

    private fun HttpRequestBuilder.bearer(token: String) {
        header(HttpHeaders.Authorization, "Bearer $token")
        header(HttpHeaders.Accept, "application/json")
    }

    companion object {
        const val API = "https://api.cursor.com"

        fun defaultClient(): HttpClient = HttpClient(OkHttp) {
            expectSuccess = false
            install(ContentNegotiation) { json(cursorJson) }
            install(HttpTimeout) {
                requestTimeoutMillis = 60_000
                connectTimeoutMillis = 20_000
                socketTimeoutMillis = 60_000
            }
        }
    }
}
