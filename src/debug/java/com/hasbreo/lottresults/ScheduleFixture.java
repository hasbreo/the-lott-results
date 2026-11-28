package com.hasbreo.lottresults;
import android.app.Activity;
import android.os.Bundle;
public class ScheduleFixture extends Activity {
 @Override public void onCreate(Bundle b){super.onCreate(b);
 getSharedPreferences("draws",0).edit().putInt("last0",1).putInt("last1",1).commit();
 DrawJob.schedule(this);finish();}
}