package com.hasbreo.lottresults;
import android.app.*;import android.content.*;import android.net.Uri;import org.json.*;import java.net.*;import java.util.*;
final class Updates {
 static final String REPO="https://github.com/hasbreo/the-lott-results";
 static void check(Activity a,boolean manual){
 new Thread(()->{HttpURLConnection h=null;try{
 h=(HttpURLConnection)new URL("https://api.github.com/repos/hasbreo/the-lott-results/releases/latest").openConnection();h.setConnectTimeout(10000);h.setReadTimeout(10000);
 if(h.getResponseCode()==404){if(manual)message(a,"No published update yet.");return;}
 JSONObject release;try(Scanner s=new Scanner(h.getInputStream(),"UTF-8")){release=new JSONObject(s.useDelimiter("\\A").next());}
 String tag=release.getString("tag_name");if(!tag.matches("build-[0-9]+"))throw new Exception();long code=Long.parseLong(tag.substring(6));int installed=a.getPackageManager().getPackageInfo(a.getPackageName(),0).versionCode;
 if(code<=installed){if(manual)message(a,"You have the latest version.");return;}
 JSONArray assets=release.getJSONArray("assets");String link=REPO+"/releases/download/"+tag+"/The-Lott-Results.apk";
 for(int i=0;i<assets.length();i++)if(link.equals(assets.getJSONObject(i).optString("browser_download_url"))){a.runOnUiThread(()->{if(!a.isFinishing()&&!a.isDestroyed())new AlertDialog.Builder(a).setTitle("Update available").setMessage("Download release "+code+"? Android will ask you to confirm installation.").setNegativeButton("Later",null).setPositiveButton("Download update",(d,w)->a.startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse(link)))).show();});return;}
 throw new Exception();
 }catch(Exception e){if(manual)message(a,"Update check unavailable. Try again later.");}finally{if(h!=null)h.disconnect();}}).start();}
 static void message(Activity a,String s){a.runOnUiThread(()->android.widget.Toast.makeText(a,s,android.widget.Toast.LENGTH_LONG).show());}
}