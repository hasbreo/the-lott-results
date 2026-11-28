package com.hasbreo.lottresults;
import android.app.*;import android.os.*;import android.content.*;import android.graphics.Color;import android.graphics.drawable.GradientDrawable;import android.view.*;import android.widget.*;import org.json.*;import java.util.*;
public class Main extends Activity{
 LinearLayout body;SharedPreferences prefs;int game=-1,draw;boolean busy;String status="";int[] main={0xff007f80,0xff694199},supp={0xffae5000,0xff23714c};
 public void onCreate(Bundle state){super.onCreate(state);prefs=getSharedPreferences("draws",0);game=getIntent().getIntExtra("game",-1);draw=getIntent().getIntExtra("draw",0);if(Build.VERSION.SDK_INT>=33&&checkSelfPermission("android.permission.POST_NOTIFICATIONS")!=0)requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"},1);DrawJob.schedule(this);show();refresh();if(state==null)Updates.check(this,false);}
 int dp(int x){return Math.round(getResources().getDisplayMetrics().density*x);}
 void refresh(){if(busy)return;busy=true;new Thread(()->{String msg;try{DrawJob.refresh(this);msg="";}catch(Exception e){msg="Couldn’t load all results. Pull up your saved draws or retry.";}final String result=msg;runOnUiThread(()->{busy=false;status=result;if(!isDestroyed()&&!isFinishing())show();});}).start();}
 static final int BG=0xff10121b, PANEL=0xff1c202c, INK=0xfff5f4f0, MUTED=0xffb4baca;
 static final int[] ACC={0xff70e2cc,0xffceb0ff}, DARK={0xff10483f,0xff39264e}, SECOND={0xffffab68,0xff87dfad};
 LinearLayout column(){LinearLayout l=new LinearLayout(this);l.setOrientation(1);return l;}
 void pad(View v,int x,int y){v.setPadding(dp(x),dp(y),dp(x),dp(y));}
 GradientDrawable surface(int a,int b,int radius){GradientDrawable d=new GradientDrawable(GradientDrawable.Orientation.TL_BR,new int[]{a,b});d.setCornerRadius(dp(radius));return d;}
 TextView type(String s,int size,int color,boolean bold){TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(color);t.setTypeface(android.graphics.Typeface.create(bold?"sans-serif-medium":"sans-serif",0));return t;}
 void gap(LinearLayout parent,int h){parent.addView(new View(this),1,dp(h));}
 void press(View v,Runnable action){v.setFocusable(true);v.setOnClickListener(q->action.run());android.util.TypedValue attr=new android.util.TypedValue();getTheme().resolveAttribute(android.R.attr.selectableItemBackground,attr,true);v.setForeground(getDrawable(attr.resourceId));}
 LinearLayout row(LinearLayout parent){LinearLayout l=new LinearLayout(this);l.setGravity(Gravity.CENTER_VERTICAL);parent.addView(l,-1,-2);return l;}
 void grow(LinearLayout l,View v){l.addView(v,new LinearLayout.LayoutParams(0,-2,1));}
 TextView action(LinearLayout l,String s,Runnable run){TextView t=type(s,15,INK,true);pad(t,12,8);t.setGravity(17);t.setMinHeight(dp(48));press(t,run);l.addView(t);return t;}
 void caption(LinearLayout l,String s){TextView t=type(s,12,MUTED,true);t.setLetterSpacing(.09f);l.addView(t);}
 LinearLayout panel(LinearLayout parent,int a,int b){LinearLayout l=column();pad(l,16,16);l.setBackground(surface(a,b,20));parent.addView(l,-1,-2);return l;}
 String date(JSONObject d,String pattern){try{return java.time.LocalDate.parse(d.getString("DrawDate").substring(0,10)).format(java.time.format.DateTimeFormatter.ofPattern(pattern,Locale.forLanguageTag("en-AU")));}catch(Exception e){return "";}}
 JSONObject record(int g,int n){try{return new JSONObject(prefs.getString("draw/"+g+"/"+n,""));}catch(Exception e){return new JSONObject();}}
 TreeSet<Integer> history(int g){TreeSet<Integer> ns=new TreeSet<>(Collections.reverseOrder());for(String k:prefs.getAll().keySet())if(k.startsWith("draw/"+g+"/"))ns.add(Integer.valueOf(k.substring(k.lastIndexOf('/')+1)));return ns;}
 void open(int g,int n){game=g;draw=n;show();}
 void hero(int g,int n,boolean home){JSONObject d=record(g,n);LinearLayout l=new LinearLayout(this){
 protected void onDraw(android.graphics.Canvas c){super.onDraw(c);android.graphics.Paint p=new android.graphics.Paint(1);float scale=dp(100)/100f;c.save();c.translate(getWidth()-dp(39),dp(31));c.scale(scale,scale);c.rotate(-16);for(int i=0;i<3;i++){float x=i==0?-19:i==1?12:0,y=i==0?0:i==1?7:28;p.setColor(i==1?SECOND[g]:ACC[g]);p.setAlpha(i==2?130:215);c.drawCircle(x,y,16,p);p.setColor(0x80ffffff);c.drawCircle(x-5,y-5,3,p);}c.restore();}};
 l.setOrientation(1);l.setWillNotDraw(false);l.setBackground(surface(DARK[g],g==0?0xff163239:0xff2e253e,20));pad(l,18,14);body.addView(l,-1,-2);TextView over=type(home?(g==0?"NIGHTLY DRAW":"MON  /  WED  /  FRI"):"LATEST DRAW",12,ACC[g],true);over.setLetterSpacing(.12f);l.addView(over);gap(l,12);TextView heading=type(home?DrawJob.names[g]:date(d,"EEEE d MMMM"),home?27:23,INK,true);heading.setPadding(0,0,dp(55),0);l.addView(heading);gap(l,8);l.addView(type(n==0?"Awaiting results":(home?date(d,"EEE d MMM")+"   ·   ":"")+"Draw "+n,15,0xffd6dbe1,false));gap(l,5);LinearLayout links=row(l);action(links,n==0?"Draw history":"View result  ›",()->open(g,n));if(home&&n>0)action(links,"History",()->open(g,0));}
 void show(){ScrollView scroll=new ScrollView(this);scroll.setFillViewport(false);scroll.setBackgroundColor(BG);body=column();pad(body,18,12);scroll.addView(body);setContentView(scroll);scroll.setOnApplyWindowInsetsListener((v,in)->{v.setPadding(0,in.getSystemWindowInsetTop(),0,in.getSystemWindowInsetBottom());return in;});
 LinearLayout top=row(body);if(game>=0)action(top,"‹  Back",this::onBackPressed);grow(top,type(game<0?"The Lott Results":"",17,INK,true));action(top,"Options",()->options(top));gap(body,18);
 if(game<0){View rainbow=new View(this);rainbow.setBackground(new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT,new int[]{0xffef7577,0xffefb466,0xff70ddba,0xff73a4ee,0xffbf89ec}));body.addView(rainbow,dp(60),dp(4));gap(body,12);body.addView(type("Your draws",36,INK,true));gap(body,16);for(int g=0;g<2;g++){TreeSet<Integer> ns=history(g);hero(g,ns.isEmpty()?0:ns.first(),true);gap(body,12);}caption(body,"SAVED LINES");gap(body,8);LinearLayout library=panel(body,PANEL,PANEL);for(int g=0;g<2;g++){final int pick=g;String saved=prefs.getString("lines"+g,"");LinearLayout item=row(library);grow(item,type(DrawJob.names[g],16,INK,true));action(item,saved.isEmpty()?"Add lines":saved.split("\\n").length+" lines",()->{int previous=game;game=pick;edit();game=previous;});if(g==0)rule(library);}}
 else{caption(body,game==0?"NIGHTLY DRAW":"MONDAY · WEDNESDAY · FRIDAY");gap(body,5);body.addView(type(DrawJob.names[game],32,INK,true));gap(body,14);if(draw==0)archive();else detail();}
 if(!status.isEmpty())body.addView(type(status,14,MUTED,false));gap(body,24);}
 void options(View anchor){PopupMenu menu=new PopupMenu(this,anchor,Gravity.END);for(String s:new String[]{"Refresh results","Draw notifications","Check for updates"})menu.getMenu().add(s);menu.setOnMenuItemClickListener(i->{String s=i.getTitle().toString();if(s.startsWith("Refresh"))refresh();else if(s.startsWith("Check"))Updates.check(this,true);else startActivity(new Intent(android.provider.Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(android.provider.Settings.EXTRA_APP_PACKAGE,getPackageName()));return true;});menu.show();}
 void archive(){int g=game;TreeSet<Integer> ns=history(g);if(!ns.isEmpty())hero(g,ns.pollFirst(),false);LinearLayout head=row(body);grow(head,type("Draw history",21,INK,true));action(head,"Saved lines",this::edit);String month="";LinearLayout list=null;for(int n:ns){JSONObject d=record(g,n);String m=date(d,"MMMM yyyy");if(list==null||!month.equals(m)){gap(body,12);caption(body,m.toUpperCase(Locale.ROOT));gap(body,7);list=panel(body,PANEL,PANEL);month=m;}LinearLayout item=row(list);item.setMinimumHeight(dp(52));grow(item,type(date(d,"EEE d MMM"),17,INK,true));item.addView(type("#"+n+"    ›",15,MUTED,false));press(item,()->open(g,n));rule(list);}}
 void rule(LinearLayout l){View v=new View(this);v.setBackgroundColor(0xff363b49);l.addView(v,-1,dp(1));}
 void balls(LinearLayout parent, JSONArray numbers, JSONArray wins, JSONArray supplements) {
  renderBalls(parent, numbers, wins, supplements, false);
 }

 void renderBalls(LinearLayout parent, JSONArray numbers, JSONArray wins, JSONArray supplements,
                  boolean savedLine) {
  if (numbers == null) return;
  LinearLayout strip = row(parent);
  int width = Math.min(dp(39), (getResources().getDisplayMetrics().widthPixels - dp(85)) / 7);
  for (int i = 0; i < numbers.length(); i++) {
   int number = numbers.optInt(i);
   boolean winning = contains(wins, number);
   boolean supplementary = contains(supplements, number);
   int fill = winning ? ACC[game] : supplementary ? SECOND[game] : 0xff373d4b;
   TextView ball = type(String.valueOf(number), 16, winning || supplementary ? BG : INK, true);
   ball.setGravity(Gravity.CENTER);
   ball.setBackground(surface(fill, fill, 50));
   if (savedLine && (winning || supplementary)) {
    ball.setContentDescription(number + (winning ? ", winning match" : ", supplementary match"));
   }
   LinearLayout.LayoutParams size = new LinearLayout.LayoutParams(width, width);
   size.rightMargin = dp(3);
   strip.addView(ball, size);
  }
 }

 void showSavedLines(LinearLayout panel, JSONArray winning, JSONArray supplementaries) {
  LinearLayout header = row(panel);
  grow(header, type("Your lines", 21, INK, true));
  action(header, "Edit", this::edit);
  String saved = prefs.getString("lines" + game, "");
  if (saved.isEmpty()) {
   panel.addView(type("Add your recurring lines to compare them here.", 15, MUTED, false));
   return;
  }
  int index = 0;
  for (String line : saved.split("\n")) {
   JSONArray numbers = new JSONArray();
   int mainMatches = 0;
   int suppMatches = 0;
   for (String value : line.split(" ")) {
    int number = Integer.parseInt(value);
    numbers.put(number);
    if (contains(winning, number)) mainMatches++;
    else if (contains(supplementaries, number)) suppMatches++;
   }
   if (index > 0) { gap(panel, 12); rule(panel); gap(panel, 12); }
   LinearLayout lineHeader = row(panel);
   grow(lineHeader, type("Line " + (++index), 14, INK, true));
   if (winning != null && supplementaries != null) {
    String summary = mainMatches + " main · " + suppMatches + " supp";
    lineHeader.addView(type(summary, 13, MUTED, false));
   }
   gap(panel, 6);
   renderBalls(panel, numbers, winning, supplementaries, true);
  }
 }
 JSONArray sorted(JSONArray a){if(a==null)return null;ArrayList<Integer> ns=new ArrayList<>();for(int i=0;i<a.length();i++)ns.add(a.optInt(i));Collections.sort(ns);return new JSONArray(ns);}
 void detail(){JSONObject d=record(game,draw);JSONArray a=d.optJSONArray("PrimaryNumbers"),b=d.optJSONArray("SecondaryNumbers");body.addView(type(date(d,"EEEE d MMMM yyyy")+"   ·   #"+draw,15,MUTED,false));gap(body,16);LinearLayout result=panel(body,DARK[game],PANEL);caption(result,"WINNING NUMBERS");gap(result,10);balls(result,sorted(a),a,null);gap(result,16);caption(result,"SUPPLEMENTARIES");gap(result,8);balls(result,sorted(b),null,b);gap(body,14);
 showSavedLines(panel(body, PANEL, PANEL), a, b);
 showDivisions(d.optJSONArray("Dividends"));
 }

 private static final int[][] MAIN_REQUIRED = {
  {7, 6, 6, 5, 5, 4, 4, 3},
  {6, 5, 5, 4, 3, 1}
 };
 private static final int[][] SUPP_REQUIRED = {
  {0, 1, 0, 1, 0, 1, 0, 1},
  {0, 1, 0, 0, 1, 2}
 };

 void showDivisions(JSONArray dividends) {
  gap(body, 22);
  body.addView(type("Prize divisions", 23, INK, true));
  gap(body, 10);
  LinearLayout divisions = panel(body, PANEL, PANEL);
  if (dividends == null || dividends.length() == 0) {
   divisions.addView(type("Dividends pending", 16, MUTED, false));
   return;
  }

  LinearLayout legend = row(divisions);
  drawDots(legend, 1, ACC[game]);
  legend.addView(type("Main", 13, MUTED, false));
  legend.addView(new View(this), dp(14), 1);
  drawDots(legend, 1, SECOND[game]);
  legend.addView(type("Supplementary", 13, MUTED, false));
  gap(divisions, 12);

  java.text.NumberFormat money = java.text.NumberFormat.getCurrencyInstance(Locale.forLanguageTag("en-AU"));
  for (int i = 0; i < dividends.length(); i++) {
   JSONObject prize = dividends.optJSONObject(i);
   if (prize == null) continue;
   int division = prize.optInt("Division");
   int winners = prize.optInt("BlocNumberOfWinners");
   if (i > 0) { gap(divisions, 12); rule(divisions); gap(divisions, 12); }
   LinearLayout heading = row(divisions);
   grow(heading, type("Div " + division, 16, ACC[game], true));
   heading.addView(type(winners == 0 ? "No winners" : money.format(prize.optDouble("BlocDividend", 0)), 20, INK, true));

   gap(divisions, 6);
   LinearLayout info = row(divisions);
   LinearLayout marks = new LinearLayout(this);
   marks.setGravity(Gravity.CENTER_VERTICAL);
   grow(info, marks);
   showCombination(marks, division);
   if (winners > 0) {
    info.addView(type(String.format(Locale.US, "%,d", winners) + (winners == 1 ? " winner" : " winners"),
                     14, MUTED, false));
   }
   double boost = prize.optDouble("PrizeBoostValue", 0);
   if (boost > 0) divisions.addView(type("Includes " + money.format(boost) + " boost", 14, MUTED, false));
   double upfront = prize.optDouble("UpfrontDividend", 0);
   double instalment = prize.optDouble("InstalmentAmount", 0);
   if (upfront > 0 || instalment > 0) {
    divisions.addView(type(money.format(upfront) + " upfront + " + money.format(instalment) + " monthly",
                           14, MUTED, false));
   }
  }
 }

 void showCombination(LinearLayout marks, int division) {
  int index = division - 1;
  if (index < 0 || index >= MAIN_REQUIRED[game].length) return;
  int main = MAIN_REQUIRED[game][index];
  int supplements = SUPP_REQUIRED[game][index];
  boolean alternate = game == 1 && division == 6;
  drawCombination(marks, main, supplements);
  if (alternate) {
   TextView or = type("or", 13, MUTED, true);
   or.setPaddingRelative(dp(3), 0, dp(6), 0);
   marks.addView(or);
   drawCombination(marks, 2, supplements);
  }
  String mainText = alternate ? "1 or 2 main numbers" : main + " main numbers";
  String suppText = supplements == 0 ? "" : " plus " + supplements
      + (supplements == 1 ? " supplementary number" : " supplementary numbers");
  marks.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_YES);
  marks.setFocusable(true);
  marks.setContentDescription("Division " + division + " requires " + mainText + suppText);
  for (int i = 0; i < marks.getChildCount(); i++) {
   marks.getChildAt(i).setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
  }
 }

 void drawCombination(LinearLayout marks, int main, int supplements) {
  drawDots(marks, main, ACC[game]);
  if (supplements > 0) {
   TextView plus = type("+", 13, MUTED, true);
   plus.setPaddingRelative(dp(1), 0, dp(5), 0);
   marks.addView(plus);
   drawDots(marks, supplements, SECOND[game]);
  }
 }

 void drawDots(LinearLayout group, int count, int color) {
  for (int i = 0; i < count; i++) {
   View dot = new View(this);
   GradientDrawable shape = new GradientDrawable();
   shape.setShape(GradientDrawable.OVAL);
   shape.setColor(color);
   dot.setBackground(shape);
   LinearLayout.LayoutParams size = new LinearLayout.LayoutParams(dp(10), dp(10));
   size.setMarginEnd(dp(4));
   group.addView(dot, size);
  }
 }
 boolean contains(JSONArray a,int n){if(a!=null)for(int i=0;i<a.length();i++)if(a.optInt(i)==n)return true;return false;}
 void edit(){final int editingGame=game;EditText input=new EditText(this);input.setHint("One line of numbers per row");input.setText(prefs.getString("lines"+editingGame,""));AlertDialog dlg=new AlertDialog.Builder(this).setTitle("Saved lines").setView(input).setNegativeButton("Cancel",null).setPositiveButton("Save",null).create();dlg.show();dlg.getButton(-1).setOnClickListener(v->{ArrayList<String> lines=new ArrayList<>();try{for(String line:input.getText().toString().split("\n")){if(line.trim().isEmpty())continue;TreeSet<Integer> nums=new TreeSet<>();for(String part:line.trim().split("[ ,]+")){int n=Integer.parseInt(part);if(n<1||n>(editingGame==0?44:45)||!nums.add(n))throw new Exception();}if(nums.size()!=(editingGame==0?7:6))throw new Exception();lines.add(android.text.TextUtils.join(" ",nums));}}catch(Exception e){input.setError("Enter "+(editingGame==0?7:6)+" distinct numbers per line, from 1 to "+(editingGame==0?44:45));return;}prefs.edit().putString("lines"+editingGame,android.text.TextUtils.join("\n",lines)).apply();dlg.dismiss();show();});}
 protected void onResume(){super.onResume();if(prefs!=null)show();}
 public void onBackPressed(){if(draw!=0){draw=0;}else if(game>=0)game=-1;else{super.onBackPressed();return;}show();}
}