package app.sajapadaria.manuschat

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import java.util.UUID

data class Chat(val id: String, val title: String, val updated: Long)
data class Message(val id: Long, val chatId: String, val role: String, val body: String, val created: Long)

class ChatStore(context: Context) : SQLiteOpenHelper(context, "chats.db", null, 1) {
    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL("CREATE TABLE chats(id TEXT PRIMARY KEY,title TEXT NOT NULL,updated INTEGER NOT NULL)")
        db.execSQL("CREATE TABLE messages(id INTEGER PRIMARY KEY AUTOINCREMENT,chat_id TEXT NOT NULL,role TEXT NOT NULL,body TEXT NOT NULL,created INTEGER NOT NULL,FOREIGN KEY(chat_id) REFERENCES chats(id) ON DELETE CASCADE)")
    }
    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {}
    fun allChats(): List<Chat> = readableDatabase.rawQuery("SELECT id,title,updated FROM chats ORDER BY updated DESC", null).use { c -> buildList { while(c.moveToNext()) add(Chat(c.getString(0),c.getString(1),c.getLong(2))) } }
    fun createChat(title: String = "Nova conversa"): String {
        val id=UUID.randomUUID().toString(); writableDatabase.execSQL("INSERT INTO chats VALUES(?,?,?)", arrayOf(id,title,System.currentTimeMillis())); return id
    }
    fun rename(id: String, title: String) { writableDatabase.execSQL("UPDATE chats SET title=?,updated=? WHERE id=?",arrayOf(title,System.currentTimeMillis(),id)) }
    fun delete(ids: Collection<String>) { writableDatabase.beginTransaction(); try { ids.forEach { writableDatabase.delete("messages","chat_id=?", arrayOf(it)); writableDatabase.delete("chats","id=?",arrayOf(it)) }; writableDatabase.setTransactionSuccessful() } finally { writableDatabase.endTransaction() } }
    fun messages(chatId: String): List<Message> = readableDatabase.rawQuery("SELECT id,chat_id,role,body,created FROM messages WHERE chat_id=? ORDER BY id",arrayOf(chatId)).use { c -> buildList { while(c.moveToNext()) add(Message(c.getLong(0),c.getString(1),c.getString(2),c.getString(3),c.getLong(4))) } }
    fun addMessage(chatId: String, role: String, body: String) { writableDatabase.execSQL("INSERT INTO messages(chat_id,role,body,created) VALUES(?,?,?,?)",arrayOf(chatId,role,body,System.currentTimeMillis())); writableDatabase.execSQL("UPDATE chats SET updated=? WHERE id=?",arrayOf(System.currentTimeMillis(),chatId)) }
    fun count() = allChats().size
}
