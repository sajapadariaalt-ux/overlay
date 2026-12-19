package app.sajapadaria.manuschat

import android.app.*
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.os.Build
import android.os.IBinder
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.*

class OverlayService : Service() {
    private lateinit var wm: WindowManager
    private var bubble: View?=null; private var panel: View?=null; private var expanded=false
    private val channel="chat_overlay"
    override fun onCreate() { super.onCreate(); createChannel(); startForeground(42,notification()); wm=getSystemService(WINDOW_SERVICE) as WindowManager; showBubble() }
    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int { if(intent?.action=="STOP"){getSharedPreferences("overlay_state",0).edit().putBoolean("enabled",false).apply();stopForeground(STOP_FOREGROUND_REMOVE);stopSelf();return START_NOT_STICKY}; if(!Settings.canDrawOverlays(this)){stopSelf();return START_NOT_STICKY}; if(bubble==null)showBubble(); return START_STICKY }
    override fun onBind(intent: Intent?): IBinder?=null
    override fun onDestroy(){ remove(panel); remove(bubble); super.onDestroy() }
    private fun createChannel(){ if(Build.VERSION.SDK_INT>=26){ val c=NotificationChannel(channel,"Chat flutuante",NotificationManager.IMPORTANCE_LOW); c.description="Mantém o painel flutuante ativo enquanto habilitado"; getSystemService(NotificationManager::class.java).createNotificationChannel(c) } }
    private fun notification(): Notification { val open=PendingIntent.getActivity(this,0,Intent(this,MainActivity::class.java),PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT); val stop=PendingIntent.getService(this,1,Intent(this,OverlayService::class.java).setAction("STOP"),PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT); return Notification.Builder(this,channel).setSmallIcon(android.R.drawable.ic_dialog_info).setContentTitle("Chat flutuante ativo").setContentText("Toque para abrir configurações; use Parar para desativar").setContentIntent(open).addAction(0,"Parar",stop).setOngoing(true).build() }
    private fun params(w:Int,h:Int): WindowManager.LayoutParams { val type=if(Build.VERSION.SDK_INT>=26) WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY else WindowManager.LayoutParams.TYPE_PHONE; return WindowManager.LayoutParams(w,h,type,WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,PixelFormat.TRANSLUCENT).apply { gravity=Gravity.TOP or Gravity.START; x=20;y=240 } }
    private fun showBubble(){ if(!Settings.canDrawOverlays(this))return; val b=TextView(this).apply{ text="✦"; textSize=24f; gravity=Gravity.CENTER; setTextColor(Color.WHITE); setBackgroundColor(Color.rgb(92,75,210)); elevation=12f; setOnClickListener{ if(expanded)closePanel() else openPanel() }; setOnTouchListener(object:View.OnTouchListener{ var sx=0f;var sy=0f;var ox=0;var oy=0;var moved=false; override fun onTouch(v:View,e:MotionEvent):Boolean{ val p=bubble?.layoutParams as? WindowManager.LayoutParams ?: return false; when(e.action){MotionEvent.ACTION_DOWN->{sx=e.rawX;sy=e.rawY;ox=p.x;oy=p.y;moved=false;return true};MotionEvent.ACTION_MOVE->{if(kotlin.math.abs(e.rawX-sx)>8||kotlin.math.abs(e.rawY-sy)>8)moved=true;p.x=ox+(e.rawX-sx).toInt();p.y=oy+(e.rawY-sy).toInt();wm.updateViewLayout(v,p);return true};MotionEvent.ACTION_UP->{if(!moved)if(expanded)closePanel() else openPanel();return true}};return false }}) }; bubble=b; wm.addView(b,params(58,58)) }
    private fun openPanel(){ if(panel!=null)return; expanded=true; panel=buildPanel(); val p=params((resources.displayMetrics.widthPixels*.88).toInt(),(resources.displayMetrics.heightPixels*.68).toInt()).apply{ x=24;y=150; flags=WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN }; wm.addView(panel,p); bubble?.bringToFront() }
    private fun closePanel(){ expanded=false;remove(panel);panel=null }
    private fun buildPanel():View { val root=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;setPadding(14,12,14,12);setBackgroundColor(Color.rgb(250,249,255));elevation=18f}; val head=LinearLayout(this).apply{orientation=LinearLayout.HORIZONTAL;gravity=Gravity.CENTER_VERTICAL}; head.addView(TextView(this).apply{text="Manus Chat";textSize=18f;setTypeface(null,Typeface.BOLD);setTextColor(Color.rgb(30,27,45))},LinearLayout.LayoutParams(0,-2,1f)); head.addView(Button(this).apply{text="Minimizar";setOnClickListener{closePanel()} }); root.addView(head); val resize=LinearLayout(this).apply{orientation=LinearLayout.HORIZONTAL;gravity=Gravity.END}; resize.addView(Button(this).apply{text="−";setOnClickListener{resizePanel(.90f)}}); resize.addView(Button(this).apply{text="＋";setOnClickListener{resizePanel(1.10f)}}); root.addView(resize)
        val chats=ChatStore(this); var current=chats.allChats().firstOrNull()?.id ?: chats.createChat(); val picker=Spinner(this); fun refresh(){val all=chats.allChats();picker.adapter=ArrayAdapter(this,android.R.layout.simple_spinner_dropdown_item,all.map{it.title}); if(all.isNotEmpty())current=all.first().id}; refresh(); picker.onItemSelectedListener=object:android.widget.AdapterView.OnItemSelectedListener{override fun onNothingSelected(p:android.widget.AdapterView<*>?){};override fun onItemSelected(p:android.widget.AdapterView<*>?,v:View?,position:Int,id:Long){current=chats.allChats().getOrNull(position)?.id?:current}}; root.addView(picker)
        val scroll=ScrollView(this);val transcript=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL};scroll.addView(transcript);root.addView(scroll,LinearLayout.LayoutParams(-1,0,1f)); fun render(){transcript.removeAllViews();chats.messages(current).forEach{m->transcript.addView(TextView(this).apply{text=(if(m.role=="user")"Você: " else "IA: ")+m.body;setTextColor(Color.DKGRAY);textSize=14f;setPadding(8,5,8,5)})};scroll.post{scroll.fullScroll(View.FOCUS_DOWN)}};render()
        val row=LinearLayout(this).apply{orientation=LinearLayout.HORIZONTAL};val input=EditText(this).apply{hint="Mensagem…";maxLines=3};row.addView(input,LinearLayout.LayoutParams(0,-2,1f));row.addView(Button(this).apply{text="Enviar";setOnClickListener{val text=input.text.toString().trim();if(text.isEmpty())return@setOnClickListener;input.setText("");chats.addMessage(current,"user",text);if(ConnectorFlow.looksLikeConnectRequest(text)){chats.addMessage(current,"assistant","Pedido de conexão detectado. Use “Conectar MCP / conector” para abrir a autorização sem encerrar esta conversa. A conexão MCP direta depende do suporte ao protocolo do servidor.");render();ConnectorFlow.request(this@OverlayService);return@setOnClickListener};render();Thread{try{val answer=ChatClient.complete(ApiConfig(this@OverlayService),chats.messages(current),text);chats.addMessage(current,"assistant",answer)}catch(e:Exception){chats.addMessage(current,"assistant","Erro: ${e.message}")};Handler(Looper.getMainLooper()).post{render()} }.start()} });root.addView(row)
        root.addView(Button(this).apply{text="＋ Conectar MCP / conector";setOnClickListener{ConnectorFlow.request(this@OverlayService)}})
        val new=Button(this).apply{text="＋ Nova conversa";setOnClickListener{val cfg=ApiConfig(this@OverlayService);if(chats.count()>=cfg.maxChats)Toast.makeText(this@OverlayService,"Limite de ${cfg.maxChats} conversas. Apague ou aumente nas configurações.",Toast.LENGTH_LONG).show() else {current=chats.createChat();refresh();render()}}};root.addView(new);return root }
    private fun resizePanel(scale:Float){ val v=panel?:return; val p=v.layoutParams as? WindowManager.LayoutParams?:return; p.width=(p.width*scale).toInt().coerceIn(260,resources.displayMetrics.widthPixels); p.height=(p.height*scale).toInt().coerceIn(300,resources.displayMetrics.heightPixels); runCatching{wm.updateViewLayout(v,p)} }
    private fun remove(v:View?){ if(v!=null)runCatching{wm.removeView(v)} }
}
