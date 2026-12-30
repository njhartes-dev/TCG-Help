package de.gizmo.tcg;
import android.app.*;import android.content.*;import android.os.*;import android.provider.Settings;import android.widget.*;
public class MainActivity extends Activity {
 private TextView status,detail;
 @Override public void onCreate(Bundle b){
  super.onCreate(b);ScrollView scroll=new ScrollView(this);scroll.setFillViewport(true);scroll.setBackgroundColor(Ui.BG);
  LinearLayout l=Ui.col(this);l.setPadding(Ui.dp(this,24),Ui.dp(this,24),Ui.dp(this,24),Ui.dp(this,32));scroll.addView(l);
  Ui.put(l,Ui.text(this,"TCG Help 8.1",32,Ui.WHITE,true),6);
  Ui.put(l,Ui.text(this,"Alle Aufgaben sind beim Start AUS. Wähle im Spiel die gewünschten Schalter und drücke Start.",16,Ui.MUTED,false),18);
  status=Ui.text(this,"Bedienungshilfe aus",16,Ui.TEAL,true);Ui.put(l,status,10);
  Button enable=Ui.button(this,"Bedienungshilfe aktivieren",true);enable.setOnClickListener(v->startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)));Ui.put(l,enable,8);
  Button open=Ui.button(this,"Pokémon TCG Pocket öffnen",false);open.setOnClickListener(v->{Intent i=getPackageManager().getLaunchIntentForPackage(Policy.TARGET);if(i!=null)startActivity(i);else new AlertDialog.Builder(this).setMessage("TCG Pocket wurde nicht gefunden.").setPositiveButton("OK",null).show();});Ui.put(l,open,6);
  detail=Ui.text(this,"",13,Ui.MUTED,false);Ui.put(l,detail,18);
  TextView result=Ui.text(this,"Lokaler Test mit fünf Beispielmenüs. Keine Eingaben im Spiel.",14,Ui.MUTED,false);
  Button test=Ui.button(this,"Erkennung testen",false);Ui.put(l,test,6);Ui.put(l,result,12);
  test.setOnClickListener(v->{
   test.setEnabled(false);result.setText("Lese fünf Testbilder …");
   new Thread(()->{
    String report=DeviceCheck.run(getApplicationContext());
    getSharedPreferences("pilot_status",0).edit().putString("testReport",report).apply();
    runOnUiThread(()->{if(!isDestroyed()){result.setText(report);test.setEnabled(true);}});
   }).start();
  });
  Button debug=Ui.button(this,"Letzte Diagnose kopieren",false);debug.setOnClickListener(v->{android.content.SharedPreferences p=getSharedPreferences("pilot_status",0);ClipboardManager cm=(ClipboardManager)getSystemService(CLIPBOARD_SERVICE);if(cm!=null){cm.setPrimaryClip(ClipData.newPlainText("TCG Help Diagnose",p.getString("testReport","")+"\n"+p.getString("diagnostic","")+"\n"+p.getString("ocr_summary","")+"\n"+p.getString("history","")));Toast.makeText(this,"Kopiert",Toast.LENGTH_SHORT).show();}});Ui.put(l,debug,8);
  Ui.put(l,Ui.text(this,"Kein Pokémon-Gold, keine Käufe oder Sanduhren-Nachfüllung vorgesehen. 2×/4×/6× verkürzen Bot-Pausen; die Spielanimationen bleiben gleich. Automation kann zur Kontosperre führen.",13,Ui.WARN,false),15);
  setContentView(scroll);
 }
 @Override public void onResume(){super.onResume();status.setText(PilotService.instance==null?"Bedienungshilfe aus":"Bedienungshilfe aktiv");android.content.SharedPreferences p=getSharedPreferences("pilot_status",0);detail.setText(p.getString("last","Noch keine Ausführung")+"\n"+p.getString("diagnostic",""));}
}
