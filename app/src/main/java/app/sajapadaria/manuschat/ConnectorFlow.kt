package app.sajapadaria.manuschat

import android.app.AlertDialog
import android.content.Context
import android.content.Intent
import android.view.ViewGroup
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast

/**
 * Small, honest connector hand-off UI.
 * The app currently supports opening a connector's own HTTPS approval page.
 * A real MCP transport/client must be implemented for each server protocol.
 */
object ConnectorFlow {
    const val EXTRA_OPEN_CONNECTOR = "app.sajapadaria.manuschat.OPEN_CONNECTOR"

    fun request(context: Context) {
        val intent = Intent(context, MainActivity::class.java)
            .putExtra(EXTRA_OPEN_CONNECTOR, true)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        context.startActivity(intent)
    }

    fun show(context: Context) {
        val prefs = context.getSharedPreferences("connector_handoff", Context.MODE_PRIVATE)
        val url = EditText(context).apply {
            hint = "URL HTTPS de autorização do conector"
            setSingleLine(true)
            setText(prefs.getString("last_url", "").orEmpty())
        }
        val info = TextView(context).apply {
            text = "O Manus Chat mantém a conversa aberta enquanto você autoriza o serviço nesta janela. " +
                "Use a página oficial do conector para confirmar no jogo ou inserir o token. " +
                "Não cole tokens aqui: eles devem ser inseridos somente na página oficial."
            textSize = 13f
            setPadding(0, 10, 0, 4)
        }
        val content = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(22, 8, 22, 0)
            addView(url, ViewGroup.LayoutParams(-1, -2))
            addView(info, ViewGroup.LayoutParams(-1, -2))
        }
        AlertDialog.Builder(context)
            .setTitle("Conectar MCP / conector")
            .setView(content)
            .setNegativeButton("Cancelar", null)
            .setPositiveButton("Abrir autorização") { _, _ ->
                val value = url.text.toString().trim()
                val parsed = runCatching { android.net.Uri.parse(value) }.getOrNull()
                if (parsed?.scheme != "https" || parsed.host.isNullOrBlank()) {
                    Toast.makeText(context, "Informe uma URL HTTPS válida do serviço.", Toast.LENGTH_LONG).show()
                    return@setPositiveButton
                }
                prefs.edit().putString("last_url", value).apply()
                context.startActivity(MiniBrowserActivity.createIntent(context, value))
            }
            .show()
    }

    fun looksLikeConnectRequest(message: String): Boolean {
        val value = message.lowercase()
        val asksToConnect = listOf("conectar", "conecta", "connect", "autorizar", "authorize").any(value::contains)
        val namesConnector = listOf("mcp", "conector", "connector", "rustudio").any(value::contains)
        return asksToConnect && namesConnector
    }
}
