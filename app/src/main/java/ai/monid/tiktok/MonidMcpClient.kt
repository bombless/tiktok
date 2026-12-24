package ai.monid.tiktok

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.util.concurrent.TimeUnit

data class McpTool(
    val name: String,
    val description: String,
    val inputSchema: JSONObject
)

class MonidMcpClient(
    private val endpoint: String = "https://mcp.monid.ai/v1",
    private val http: OkHttpClient = OkHttpClient.Builder()
        .callTimeout(90, TimeUnit.SECONDS)
        .build()
) {
    private var requestId = 0
    private var sessionId: String? = null
    private var initialized = false

    suspend fun listTools(accessToken: String): List<McpTool> = withContext(Dispatchers.IO) {
        ensureInitialized(accessToken)
        val result = rpc("tools/list", JSONObject(), accessToken)
        val tools = result.optJSONArray("tools") ?: JSONArray()
        buildList {
            for (index in 0 until tools.length()) {
                val item = tools.optJSONObject(index) ?: continue
                add(
                    McpTool(
                        name = item.optString("name"),
                        description = item.optString("description"),
                        inputSchema = item.optJSONObject("inputSchema") ?: JSONObject()
                    )
                )
            }
        }
    }

    suspend fun callTool(accessToken: String, name: String, arguments: JSONObject): JSONObject =
        withContext(Dispatchers.IO) {
            ensureInitialized(accessToken)
            rpc(
                "tools/call",
                JSONObject().put("name", name).put("arguments", arguments),
                accessToken
            )
        }

    private fun ensureInitialized(token: String) {
        if (initialized) return
        val params = JSONObject()
            .put("protocolVersion", "2025-03-26")
            .put("capabilities", JSONObject())
            .put("clientInfo", JSONObject().put("name", "tiktok-android").put("version", "1.0.0"))
        rpc("initialize", params, token)
        postNotification("notifications/initialized", token)
        initialized = true
    }

    private fun rpc(method: String, params: JSONObject, token: String): JSONObject {
        val id = ++requestId
        val payload = JSONObject()
            .put("jsonrpc", "2.0")
            .put("id", id)
            .put("method", method)
            .put("params", params)
        val response = execute(payload, token)
        val error = response.optJSONObject("error")
        if (error != null) {
            throw IOException("Monid MCP error: ${error.optString("message", "Unknown error")}")
        }
        return response.optJSONObject("result") ?: JSONObject()
    }

    private fun postNotification(method: String, token: String) {
        val payload = JSONObject()
            .put("jsonrpc", "2.0")
            .put("method", method)
        execute(payload, token, expectJson = false)
    }

    private fun execute(
        payload: JSONObject,
        token: String,
        expectJson: Boolean = true
    ): JSONObject {
        val body = payload.toString().toRequestBody("application/json".toMediaType())
        val builder = Request.Builder()
            .url(endpoint)
            .post(body)
            .header("Authorization", "Bearer $token")
            .header("Content-Type", "application/json")
            .header("Accept", "application/json, text/event-stream")
        sessionId?.let { builder.header("Mcp-Session-Id", it) }
        val request = builder.build()

        http.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                throw IOException("Monid returned HTTP ${response.code}: ${response.body?.string().orEmpty()}")
            }
            response.header("Mcp-Session-Id")?.let { sessionId = it }
            if (!expectJson || response.code == 202) return JSONObject()
            val text = response.body?.string().orEmpty()
            val jsonText = if (text.trimStart().startsWith("data:")) {
                text.lineSequence()
                    .filter { it.startsWith("data:") }
                    .map { it.removePrefix("data:").trim() }
                    .lastOrNull { it.isNotBlank() }
                    ?: throw IOException("Empty MCP event stream")
            } else text
            return JSONObject(jsonText)
        }
    }
}
