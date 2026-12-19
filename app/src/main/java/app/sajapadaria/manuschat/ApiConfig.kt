package app.sajapadaria.manuschat

import android.content.Context
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey

class ApiConfig(context: Context) {
    private val prefs = EncryptedSharedPreferences.create(context, "secure_config",
        MasterKey.Builder(context).setKeyScheme(MasterKey.KeyScheme.AES256_GCM).build(),
        EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
        EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM)
    var baseUrl: String get() = prefs.getString("url", "https://api.openai.com/v1") ?: "https://api.openai.com/v1"; set(v) { prefs.edit().putString("url",v.trim().trimEnd('/')).apply() }
    var model: String get() = prefs.getString("model", "gpt-4o-mini") ?: "gpt-4o-mini"; set(v) { prefs.edit().putString("model",v.trim()).apply() }
    var apiKey: String get() = prefs.getString("key", "") ?: ""; set(v) { prefs.edit().putString("key",v.trim()).apply() }
    var maxChats: Int get() = prefs.getInt("max_chats",50); set(v) { prefs.edit().putInt("max_chats",RustCore.safeLimit(v)).apply() }
}
