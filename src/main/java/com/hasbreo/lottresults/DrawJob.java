package com.hasbreo.lottresults;

import android.app.*;
import android.app.job.*;
import android.content.*;
import org.json.*;
import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.concurrent.*;

public final class DrawJob extends JobService {
    private static final int JOB=11;
    static final ExecutorService IO=Executors.newSingleThreadExecutor();
    private Future<?> work;
    static void schedule(Context c){
        JobScheduler scheduler=c.getSystemService(JobScheduler.class);
        if(scheduler.getPendingJob(JOB)==null)scheduler.schedule(new JobInfo.Builder(JOB,
            new ComponentName(c,DrawJob.class)).setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY)
            .setPeriodic(15*60_000L).setPersisted(true).build());
        channel(c);
    }
    @Override public boolean onStartJob(JobParameters params){
        work=IO.submit(()->{
            boolean failed=false;
            try{refresh(this,false);}catch(Exception e){failed=true;}
            if(!Thread.currentThread().isInterrupted())jobFinished(params,failed);
        });return true;
    }
    @Override public boolean onStopJob(JobParameters p){
        if(work!=null)work.cancel(true);
        return true;
    }
    private static JSONArray request(int count)throws Exception{
        HttpURLConnection h=(HttpURLConnection)new URL("https://data.api.thelott.com/sales/vmax/web/data/lotto/latestresults").openConnection();
        try{
            h.setConnectTimeout(12000);h.setReadTimeout(18000);
            h.setRequestMethod("POST");h.setDoOutput(true);
            h.setRequestProperty("Content-Type","application/json");
            String data="{\"CompanyId\":\"GoldenCasket\",\"MaxDrawCountPerProduct\":"+count+"}";
            try(OutputStream out=h.getOutputStream()){out.write(data.getBytes(StandardCharsets.UTF_8));}
            try(Scanner scan=new Scanner(h.getInputStream(),"UTF-8")){
                return new JSONObject(scan.useDelimiter("\\A").next()).getJSONArray("DrawResults");
            }
        }finally{h.disconnect();}
    }
    static synchronized void refresh(Context c,boolean archive)throws Exception{
        SharedPreferences p=Book.prefs(c);
        try{
            JSONArray rows=request(archive||p.getInt("last0",0)==0?50:10);
            int[] latest={0,0};
            SharedPreferences.Editor edit=p.edit();
            for(int i=0;i<rows.length();i++){
                JSONObject json=rows.optJSONObject(i);if(json==null)continue;
                String id=json.optString("ProductId").replace(" ","").toLowerCase(Locale.ROOT);
                int g=id.equals("setforlife744")?0:id.equals("mondaywednesdayfridaylotto")?1:-1;
                if(g<0)continue;
                try{
                    Book.Draw d=new Book.Draw(g,json);
                    String key="draw/"+g+"/"+d.no;
                    if(json.optJSONArray("Dividends")==null||json.optJSONArray("Dividends").length()==0){
                        String old=p.getString(key,null);
                        if(old!=null){
                            JSONArray prior=new JSONObject(old).optJSONArray("Dividends");
                            if(prior!=null)json.put("Dividends",prior);
                        }
                    }
                    edit.putString(key,json.toString());
                    latest[g]=Math.max(d.no,latest[g]);
                }catch(Exception incomplete){/* Await the complete draw. */}
            }
            boolean missing=false;
            for(int g=0;g<2;g++){
                int prev=p.getInt("last"+g,0);
                if(latest[g]==0||latest[g]<prev){missing=true;continue;}
                if(latest[g]>prev){
                    edit.putInt("last"+g,latest[g]);
                    if(prev>0 && p.getBoolean("alert"+g,true))edit.putInt("pending"+g,latest[g]);
                }
            }
            if(!missing)edit.putLong("checked",System.currentTimeMillis()).putBoolean("error",false);
            if(!edit.commit())throw new IOException("Storage failed");
            for(int g=0;g<2;g++){
                int n=p.getInt("pending"+g,0);
                if(n>0 && (!p.getBoolean("alert"+g,true)||p.getBoolean("seen/"+g+"/"+n,false)||notifyDraw(c,g,n,false)))
                    p.edit().remove("pending"+g).apply();
            }
            if(missing)throw new IOException("Missing results");
        }catch(Exception e){p.edit().putBoolean("error",true).apply();throw e;}
        finally{DrawWidget.updateAll(c);}
    }
    static void channel(Context c){
        c.getSystemService(NotificationManager.class).createNotificationChannel(
            new NotificationChannel("draws","Draw results",NotificationManager.IMPORTANCE_DEFAULT));
    }
    static boolean enabled(Context c){
        NotificationManager nm=c.getSystemService(NotificationManager.class);
        NotificationChannel ch=nm.getNotificationChannel("draws");
        return nm.areNotificationsEnabled() && ch!=null && ch.getImportance()!=NotificationManager.IMPORTANCE_NONE;
    }
    static PendingIntent open(Context c,int g,int n){
        Intent i=new Intent(c,Main.class).putExtra("game",g).putExtra("draw",n)
            .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP|Intent.FLAG_ACTIVITY_SINGLE_TOP);
        return PendingIntent.getActivity(c,n*2+g,i,PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT);
    }
    static boolean notifyDraw(Context c,int g,int n,boolean test){
        channel(c);if(!enabled(c))return false;
        try{
            Notification notice=new Notification.Builder(c,"draws").setSmallIcon(R.drawable.ic_draw)
                .setContentTitle(test?"Test draw alert":Rules.GAMES[g]).setContentText("The numbers are in")
                .setContentIntent(open(c,test?-1:g,test?0:n)).setAutoCancel(true).setOnlyAlertOnce(true).build();
            c.getSystemService(NotificationManager.class).notify(test?1:n*2+g,notice);
            return true;
        }catch(SecurityException denied){return false;}
    }
}
