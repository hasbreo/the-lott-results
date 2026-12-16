package com.hasbreo.lottresults;

import android.appwidget.*;
import android.content.*;
import android.widget.RemoteViews;

public final class DrawWidget extends AppWidgetProvider {
    @Override public void onUpdate(Context c,AppWidgetManager mgr,int[] ids){
        DrawJob.schedule(c);paint(c,mgr,ids);
    }
    static void updateAll(Context c){
        AppWidgetManager mgr=AppWidgetManager.getInstance(c);
        if(mgr!=null)paint(c,mgr,mgr.getAppWidgetIds(new ComponentName(c,DrawWidget.class)));
    }
    static void paint(Context c,AppWidgetManager mgr,int[] ids){
        if(ids.length==0)return;
        SharedPreferences p=Book.prefs(c);
        RemoteViews views=new RemoteViews(c.getPackageName(),R.layout.draw_widget);
        for(int g=0;g<2;g++){
            int n=p.getInt("last"+g,0),id=g==0?R.id.life:R.id.wind;
            String state=n==0?"Open to refresh":p.getBoolean("seen/"+g+"/"+n,false)?"Checked":"Ready to check";
            if(p.getBoolean("error",false))state="Saved · Refresh";
            views.setTextViewText(id,Rules.GAMES[g]+"\n"+(n>0?"#"+n+"   ·   ":"")+state);
            views.setOnClickPendingIntent(id,DrawJob.open(c,n==0?-1:g,n));
        }
        mgr.updateAppWidget(ids,views);
    }
}
