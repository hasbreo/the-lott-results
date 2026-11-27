package com.hasbreo.lottresults;
import android.app.*;import android.app.job.*;import android.content.*;import android.os.Build;
import org.json.*;import java.net.*;import java.io.*;import java.util.*;
public class DrawJob extends JobService {
 static final String[] names={"Set for Life","Weekday Windfall"};
 static void schedule(Context c){JobScheduler s=c.getSystemService(JobScheduler.class);if(s.getPendingJob(11)==null)s.schedule(new JobInfo.Builder(11,new ComponentName(c,DrawJob.class)).setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY).setPeriodic(900000).setPersisted(true).build());}
 public boolean onStartJob(JobParameters p){new Thread(()->{boolean failed=false;try{refresh(this);}catch(Exception e){failed=true;}jobFinished(p,failed);}).start();return true;}
 public boolean onStopJob(JobParameters p){return true;}
 static synchronized void refresh(Context c)throws Exception{
 HttpURLConnection h=(HttpURLConnection)new URL("https://data.api.thelott.com/sales/vmax/web/data/lotto/latestresults").openConnection();
 JSONObject data;try{h.setConnectTimeout(12000);h.setReadTimeout(18000);h.setRequestMethod("POST");h.setDoOutput(true);h.setRequestProperty("Content-Type","application/json");try(OutputStream out=h.getOutputStream()){out.write("{\"CompanyId\":\"GoldenCasket\",\"MaxDrawCountPerProduct\":10}".getBytes("UTF-8"));}
 try(Scanner scan=new Scanner(h.getInputStream(),"UTF-8")){data=new JSONObject(scan.useDelimiter("\\A").next());}}finally{h.disconnect();}
 JSONArray rows=data.getJSONArray("DrawResults");SharedPreferences prefs=c.getSharedPreferences("draws",0);int[] latest={0,0};SharedPreferences.Editor edit=prefs.edit();
 for(int i=0;i<rows.length();i++){JSONObject d=rows.getJSONObject(i);String id=d.optString("ProductId").replace(" ","").toLowerCase(Locale.ROOT);int g=id.equals("setforlife744")?0:id.equals("mondaywednesdayfridaylotto")?1:-1;if(g<0)continue;JSONArray a=d.optJSONArray("PrimaryNumbers"),b=d.optJSONArray("SecondaryNumbers");int n=d.optInt("DrawNumber");if(n<=0||a==null||a.length()!=(g==0?7:6)||b==null||b.length()!=2)continue;edit.putString("draw/"+g+"/"+n,d.toString());latest[g]=Math.max(n,latest[g]);}
 for(int g=0;g<2;g++){int prev=prefs.getInt("last"+g,0);if(latest[g]>prev){edit.putInt("last"+g,latest[g]);if(prev>0)notifyDraw(c,g,latest[g]);}}edit.apply();if(latest[0]==0||latest[1]==0)throw new IOException("Missing game data");}
 static void notifyDraw(Context c,int g,int n){NotificationManager nm=c.getSystemService(NotificationManager.class);nm.createNotificationChannel(new NotificationChannel("draws","Draw results",3));if(!nm.areNotificationsEnabled())return;Intent intent=new Intent(c,Main.class).putExtra("game",g).putExtra("draw",n);PendingIntent tap=PendingIntent.getActivity(c,n*2+g,intent,PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT);nm.notify(n*2+g,new Notification.Builder(c,"draws").setSmallIcon(android.R.drawable.ic_dialog_info).setContentTitle(names[g]).setContentText("The numbers are in").setContentIntent(tap).setAutoCancel(true).build());}
}