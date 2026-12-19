package app.sajapadaria.manuschat

import android.Manifest
import android.app.AlertDialog
import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.CheckBox
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import java.util.concurrent.Executors

class MainActivity : AppCompatActivity() {
    private val db by lazy { ChatStore(this) }
    private val config by lazy { ApiConfig(this) }
    private val executor = Executors.newSingleThreadExecutor()
    private val selected = mutableSetOf<String>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= 33 &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != android.content.pm.PackageManager.PERMISSION_GRANTED
        ) {
            requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 77)
        }
        showHome()
        if (intent.getBooleanExtra(ConnectorFlow.EXTRA_OPEN_CONNECTOR, false)) {
            intent.removeExtra(ConnectorFlow.EXTRA_OPEN_CONNECTOR)
            ConnectorFlow.show(this)
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (intent.getBooleanExtra(ConnectorFlow.EXTRA_OPEN_CONNECTOR, false)) {
            intent.removeExtra(ConnectorFlow.EXTRA_OPEN_CONNECTOR)
            ConnectorFlow.show(this)
        }
    }

    override fun onResume() {
        super.onResume()
        val prefs = getSharedPreferences("overlay_state", MODE_PRIVATE)
        if (prefs.getBoolean("pending_overlay_start", false)) {
            prefs.edit().putBoolean("pending_overlay_start", false).apply()
            if (Settings.canDrawOverlays(this)) {
                prefs.edit().putBoolean("enabled", true).apply()
                val serviceIntent = Intent(this, OverlayService::class.java)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) startForegroundService(serviceIntent)
                else startService(serviceIntent)
                Toast.makeText(this, "Botão flutuante ativado", Toast.LENGTH_SHORT).show()
            }
        }
    }

    override fun onDestroy() {
        executor.shutdownNow()
        super.onDestroy()
    }

    private fun base(title: String): LinearLayout = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(20, 18, 20, 12)
        setBackgroundColor(Color.rgb(248, 247, 252))
        addView(TextView(this@MainActivity).apply {
            text = title
            textSize = 24f
            setTextColor(Color.rgb(35, 30, 50))
            setPadding(0, 0, 0, 14)
        })
    }

    private fun button(label: String, action: () -> Unit): Button = Button(this).apply {
        text = label
        setOnClickListener { action() }
    }

    private fun showHome() {
        val root = base("Manus Chat")
        val rustInfo = runCatching { RustCore.nativeVersion() }.getOrDefault("Rust indisponível")
        root.addView(TextView(this).apply {
            text = "Chats salvos neste aparelho · $rustInfo"
            textSize = 14f
            setTextColor(Color.DKGRAY)
        })
        root.addView(button("＋ Nova conversa", ::newChat))
        root.addView(button("Configurar API", ::settings))
        root.addView(button("Ativar / abrir botão flutuante", ::enableOverlay))
        root.addView(button("Mini navegador", ::browser))
        root.addView(button("Selecionar todos / excluir selecionados", ::bulkDelete))

        val list = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val scroll = ScrollView(this).apply { addView(list) }
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))

        db.allChats().forEach { chat ->
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
            }
            val check = CheckBox(this).apply {
                isChecked = chat.id in selected
                setOnCheckedChangeListener { _, checked ->
                    if (checked) selected.add(chat.id) else selected.remove(chat.id)
                }
            }
            row.addView(check)
            val preview = db.messages(chat.id).lastOrNull()?.body.orEmpty().take(90)
            row.addView(TextView(this).apply {
                text = "${chat.title}\n$preview"
                textSize = 15f
                setTextColor(Color.DKGRAY)
                setPadding(4, 12, 4, 12)
                setOnClickListener { showChat(chat.id) }
            }, LinearLayout.LayoutParams(0, -2, 1f))
            row.addView(button("✎") { rename(chat.id, chat.title) })
            row.addView(button("×") {
                db.delete(listOf(chat.id))
                selected.remove(chat.id)
                showHome()
            })
            list.addView(row)
        }
        setContentView(root)
    }

    private fun newChat() {
        if (db.count() >= config.maxChats) {
            AlertDialog.Builder(this)
                .setMessage("Você atingiu o limite de ${config.maxChats} chats. Exclua algum ou altere o limite nas configurações.")
                .setPositiveButton("OK", null)
                .show()
            return
        }
        showChat(db.createChat())
    }

    private fun rename(id: String, currentTitle: String) {
        val edit = EditText(this).apply { setText(currentTitle) }
        AlertDialog.Builder(this)
            .setTitle("Renomear conversa")
            .setView(edit)
            .setPositiveButton("Salvar") { _, _ ->
                val title = edit.text.toString().trim()
                if (title.isNotEmpty()) db.rename(id, title)
                showHome()
            }
            .setNegativeButton("Cancelar", null)
            .show()
    }

    private fun bulkDelete() {
        if (selected.isEmpty()) {
            selected.addAll(db.allChats().map { it.id })
            showHome()
            Toast.makeText(this, "Chats selecionados. Toque novamente para excluir.", Toast.LENGTH_SHORT).show()
            return
        }
        AlertDialog.Builder(this)
            .setMessage("Excluir ${selected.size} conversas selecionadas?")
            .setNegativeButton("Cancelar", null)
            .setPositiveButton("Excluir") { _, _ ->
                db.delete(selected)
                selected.clear()
                showHome()
            }
            .show()
    }

    private fun showChat(id: String) {
        val title = db.allChats().firstOrNull { it.id == id }?.title ?: "Conversa"
        val root = base(title)
        root.addView(button("← Voltar", ::showHome))
        root.addView(button("Renomear") {
            val current = db.allChats().firstOrNull { it.id == id }?.title ?: ""
            rename(id, current)
        })
        root.addView(button("＋ Conectar MCP / conector") { ConnectorFlow.show(this) })

        val transcript = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val scroll = ScrollView(this).apply { addView(transcript) }
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))

        fun render() {
            transcript.removeAllViews()
            db.messages(id).forEach { message ->
                transcript.addView(TextView(this).apply {
                    text = "${if (message.role == "user") "Você" else "IA"}: ${message.body}"
                    textSize = 16f
                    setTextColor(Color.DKGRAY)
                    setPadding(6, 12, 6, 12)
                })
            }
            scroll.post { scroll.fullScroll(View.FOCUS_DOWN) }
        }
        render()

        val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        val input = EditText(this).apply {
            hint = "Escreva uma mensagem"
            maxLines = 4
        }
        row.addView(input, LinearLayout.LayoutParams(0, -2, 1f))
        val sendButton = Button(this).apply { text = "Enviar" }
        sendButton.setOnClickListener {
            val text = input.text.toString().trim()
            if (text.isEmpty() || !sendButton.isEnabled) return@setOnClickListener
            input.setText("")
            input.isEnabled = false
            sendButton.isEnabled = false
            db.addMessage(id, "user", text)
            if (ConnectorFlow.looksLikeConnectRequest(text)) {
                db.addMessage(id, "assistant", "Pedido de conexão detectado. Toque em “Conectar MCP / conector” para abrir a autorização sem encerrar esta conversa. A conexão MCP direta ainda depende do suporte ao protocolo do servidor.")
                render()
                input.isEnabled = true
                sendButton.isEnabled = true
                ConnectorFlow.show(this)
                return@setOnClickListener
            }
            render()
            executor.execute {
                try {
                    val answer = ChatClient.complete(config, db.messages(id), text)
                    db.addMessage(id, "assistant", answer)
                } catch (error: Exception) {
                    db.addMessage(id, "assistant", "Falha: ${error.message ?: "erro de rede"}")
                }
                runOnUiThread {
                    input.isEnabled = true
                    sendButton.isEnabled = true
                    render()
                }
            }
        }
        row.addView(sendButton)
        root.addView(row)
        setContentView(root)
    }

    private fun settings() {
        val root = base("Configurações da IA")
        root.addView(button("← Voltar", ::showHome))
        val url = field("Endpoint OpenAI-compatible", config.baseUrl)
        val model = field("Modelo", config.model)
        val key = field("API Key", config.apiKey, secret = true)
        val limit = field("Limite de chats (1–100)", config.maxChats.toString())
        root.addView(url)
        root.addView(model)
        root.addView(key)
        root.addView(limit)
        root.addView(button("Salvar configuração segura") {
            config.baseUrl = url.text.toString()
            config.model = model.text.toString()
            config.apiKey = key.text.toString()
            config.maxChats = limit.text.toString().toIntOrNull()?.coerceIn(1, 100) ?: 50
            Toast.makeText(this, "Configuração salva neste aparelho", Toast.LENGTH_SHORT).show()
            showHome()
        })
        root.addView(TextView(this).apply {
            text = "A chave é criptografada localmente. O endpoint e modelo devem ser compatíveis com /chat/completions."
            setTextColor(Color.DKGRAY)
        })
        setContentView(root)
    }

    private fun field(hintText: String, value: String, secret: Boolean = false): EditText = EditText(this).apply {
        hint = hintText
        setText(value)
        if (secret) inputType = android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD
        setSingleLine(true)
    }

    private fun enableOverlay() {
        if (!Settings.canDrawOverlays(this)) {
            getSharedPreferences("overlay_state", MODE_PRIVATE).edit()
                .putBoolean("pending_overlay_start", true).apply()
            startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName")))
            Toast.makeText(this, "Permita ‘exibir sobre outros apps’; o botão será ativado ao voltar.", Toast.LENGTH_LONG).show()
            return
        }
        getSharedPreferences("overlay_state", MODE_PRIVATE).edit().putBoolean("enabled", true).apply()
        val serviceIntent = Intent(this, OverlayService::class.java)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) startForegroundService(serviceIntent)
        else startService(serviceIntent)
        Toast.makeText(this, "Botão flutuante ativo. Desative pela notificação.", Toast.LENGTH_LONG).show()
    }

    private fun browser() {
        startActivity(MiniBrowserActivity.createIntent(this))
    }
}
