package app.sajapadaria.manuschat

import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

object ChatClient {
    private val client = OkHttpClient.Builder().connectTimeout(20,TimeUnit.SECONDS).readTimeout(90,TimeUnit.SECONDS).build()
    fun complete(config: ApiConfig, history: List<Message>, prompt: String): String {
        require(config.apiKey.isNotBlank()) { "Configure a chave de API nas Configurações." }
        val priorHistory = if (history.lastOrNull()?.let { it.role == "user" && it.body == prompt } == true) history.dropLast(1) else history
        val msgs=JSONArray().apply {
            priorHistory.takeLast(19).forEach { put(JSONObject().put("role",it.role).put("content",it.body)) }
            put(JSONObject().put("role","user").put("content",prompt))
        }
        val payload=JSONObject().put("model",config.model).put("messages",msgs)
        val request=Request.Builder().url("${config.baseUrl}/chat/completions").addHeader("Authorization","Bearer ${config.apiKey}").post(payload.toString().toRequestBody("application/json".toMediaType())).build()
        client.newCall(request).execute().use { response ->
            val raw=response.body?.string().orEmpty()
            if(!response.isSuccessful) throw IllegalStateException("API ${response.code}: ${raw.take(350)}")
            return JSONObject(raw).getJSONArray("choices").getJSONObject(0).getJSONObject("message").getString("content")
        }
    }
}
