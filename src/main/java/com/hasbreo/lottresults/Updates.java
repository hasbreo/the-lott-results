package com.hasbreo.lottresults;

import android.app.*;
import android.content.*;
import android.content.pm.*;
import android.net.Uri;
import android.provider.Settings;
import android.widget.Toast;
import java.io.*;
import java.net.*;
import java.security.MessageDigest;
import java.util.*;
import java.util.concurrent.*;
import org.json.*;

final class Updates {
    private static final String REPO="hasbreo/the-lott-results";
    private static final ExecutorService WORK=Executors.newSingleThreadExecutor();
    static void message(Activity a,String s){a.runOnUiThread(()->{
        if(!a.isDestroyed()&&!a.isFinishing())Toast.makeText(a,s,Toast.LENGTH_LONG).show();
    });}
    static void fetch(String url,OutputStream out,int limit)throws Exception{
        HttpURLConnection h=(HttpURLConnection)new URL(url).openConnection();
        h.setConnectTimeout(12000);h.setReadTimeout(30000);h.setRequestProperty("User-Agent","Hasbreo-Results");
        try{
            if(h.getResponseCode()!=200||!"https".equals(h.getURL().getProtocol()))throw new IOException();
            try(InputStream in=h.getInputStream()){
                byte[] b=new byte[16384];int n;
                while((n=in.read(b))!=-1){
                    limit-=n;if(limit<0)throw new IOException();out.write(b,0,n);
                }
            }
        }finally{h.disconnect();}
    }
    static String text(String url)throws Exception{
        ByteArrayOutputStream out=new ByteArrayOutputStream();
        fetch(url,out,1024*1024);return out.toString("UTF-8");
    }
    static void check(Activity a,boolean manual){
        SharedPreferences p=Book.prefs(a);
        if(!manual && System.currentTimeMillis()-p.getLong("updateTime",0)<12*3600000L)return;
        WORK.execute(()->{
            try{
                JSONObject release=new JSONObject(text("https://api.github.com/repos/"+REPO+"/releases/latest"));
                String tag=release.getString("tag_name");if(!tag.matches("build-[0-9]+"))throw new IOException();
                int code=Integer.parseInt(tag.substring(6));
                int installed=a.getPackageManager().getPackageInfo(a.getPackageName(),0).versionCode;
                p.edit().putLong("updateTime",System.currentTimeMillis()).apply();
                if(code<=installed){if(manual)message(a,"You have the latest version.");return;}
                if(installed<=1){if(manual)message(a,"Update checks require a release build.");return;}
                String base="https://github.com/"+REPO+"/releases/download/"+tag+"/";
                a.runOnUiThread(()->{
                    if(!a.isFinishing()&&!a.isDestroyed())new AlertDialog.Builder(a).setTitle("Update available")
                      .setMessage("Build "+code+" is ready. Your saved lines stay on this phone.")
                      .setNegativeButton("Later",null).setPositiveButton("Download",(d,w)->download(a,code,base)).show();
                });
            }catch(Exception e){if(manual)message(a,"Couldn’t check for updates. Try again later.");}
        });
    }
    static void download(Activity a,int code,String base){
        message(a,"Downloading and checking update…");
        WORK.execute(()->{
            File temp=new File(a.getCacheDir(),"checking.apk");
            try{
                String expected=text(base+"SHA256SUMS").trim().split("\\s+")[0];
                MessageDigest hash=MessageDigest.getInstance("SHA-256");
                try(OutputStream out=new java.security.DigestOutputStream(new FileOutputStream(temp),hash)){
                    fetch(base+"The-Lott-Results.apk",out,32*1024*1024);
                }
                StringBuilder digest=new StringBuilder();
                for(byte b:hash.digest())digest.append(String.format(Locale.ROOT,"%02x",b&255));
                if(!expected.equalsIgnoreCase(digest.toString()))throw new IOException();
                PackageManager pm=a.getPackageManager();
                PackageInfo old=pm.getPackageInfo(a.getPackageName(),PackageManager.GET_SIGNATURES);
                PackageInfo next=pm.getPackageArchiveInfo(temp.getPath(),PackageManager.GET_SIGNATURES);
                if(next==null||!old.packageName.equals(next.packageName)||next.versionCode!=code||code<=old.versionCode||
                    old.signatures==null||old.signatures.length==0||!Arrays.equals(old.signatures,next.signatures))throw new IOException();
                if(!temp.renameTo(ApkProvider.file(a)))throw new IOException();
                a.runOnUiThread(()->install(a));
            }catch(Exception e){message(a,"Update failed to download or verify. Your current app is unchanged.");}
            finally{temp.delete();}
        });
    }
    static void install(Activity a){
        if(a.isFinishing()||a.isDestroyed())return;
        try{
            if(!a.getPackageManager().canRequestPackageInstalls()){
                new AlertDialog.Builder(a).setTitle("Allow app updates")
                 .setMessage("Android needs permission to install updates from The Lott Results. Return here after allowing it.")
                 .setNegativeButton("Cancel",null).setPositiveButton("Open settings",(d,w)->{
                    try{a.startActivityForResult(new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                      Uri.parse("package:"+a.getPackageName())),71);}catch(Exception e){message(a,"Open Android’s Install unknown apps settings.");}
                 }).show();return;
            }
            a.startActivity(new Intent(Intent.ACTION_VIEW).setDataAndType(ApkProvider.URI,"application/vnd.android.package-archive")
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION));
        }catch(Exception e){message(a,"Couldn’t open the Android installer.");}
    }
}
