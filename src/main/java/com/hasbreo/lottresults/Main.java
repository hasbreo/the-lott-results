package com.hasbreo.lottresults;

import android.animation.ValueAnimator;
import android.app.*;
import android.content.*;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.*;
import android.provider.Settings;
import android.view.*;
import android.widget.*;
import java.io.*;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.List;
import static android.view.ViewGroup.LayoutParams.*;
import static com.hasbreo.lottresults.Rules.*;
import static com.hasbreo.lottresults.Book.*;

public final class Main extends Ui {
    static final int HOME=0,HISTORY=1,LINES=2,RESULT=3,SETTINGS=4,PRIZES=5,WINNINGS=6,EDIT=7;
    int screen=HOME,g,no,editing,limit=30,historyFilter=-1;
    int[] positions=new int[8];
    Book book;
    SharedPreferences p;
    TreeSet<Integer> chosen=new TreeSet<>(),before=new TreeSet<>();
    final ArrayDeque<Integer> path=new ArrayDeque<>();
    boolean busy,initial=true,animateDraw,comparison;
    float startX,startY;
    String status="";
    long loaded;
    @Override public void onCreate(Bundle bundle){
        super.onCreate(bundle);p=prefs(this);book=new Book(this);setup();DrawJob.schedule(this);
        if(bundle!=null){
            returnGame=bundle.getInt("returnGame");screen=bundle.getInt("screen");g=bundle.getInt("g");no=bundle.getInt("no");
            editing=bundle.getInt("editing");limit=bundle.getInt("limit",30);historyFilter=bundle.getInt("filter",-1);
            positions=bundle.getIntArray("positions");
            chosen.addAll(numbers(bundle.getString("chosen","")));before.addAll(numbers(bundle.getString("before","")));
            path.addAll(bundle.getIntegerArrayList("path"));comparison=bundle.getBoolean("compare");render(true);
        }else receive(getIntent());
        refresh(false);
        if(bundle==null)Updates.check(this,false);
        if(Build.VERSION.SDK_INT>=33&&!p.getBoolean("asked",false)&&checkSelfPermission("android.permission.POST_NOTIFICATIONS")!=PackageManager.PERMISSION_GRANTED){
            p.edit().putBoolean("asked",true).apply();
            requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"},15);
        }
    }
    @Override protected void onSaveInstanceState(Bundle out){
        super.onSaveInstanceState(out);
        positions[screen]=scroll.getScrollY();
        out.putInt("returnGame",returnGame);out.putInt("screen",screen);out.putInt("g",g);out.putInt("no",no);out.putInt("editing",editing);
        out.putString("chosen",join(chosen));out.putString("before",join(before));out.putInt("limit",limit);
        out.putInt("filter",historyFilter);out.putIntArray("positions",positions);out.putBoolean("compare",comparison);
        out.putIntegerArrayList("path",new ArrayList<>(path));
    }
    @Override protected void onNewIntent(Intent i){
        super.onNewIntent(i);setIntent(i);book=new Book(this);receive(i);refresh(false);
    }
    void receive(Intent i){
        path.clear();screen=HOME;positions[HOME]=0;
        Draw d=book.find(i.getIntExtra("game",-1),i.getIntExtra("draw",0));
        if(d!=null)open(d);else render(false);
    }
    private final SharedPreferences.OnSharedPreferenceChangeListener onResults=(prefs,key)->{
        if("checked".equals(key)&&!busy&&!isFinishing()&&!isDestroyed()){
            book=new Book(this);
            if(screen==HOME||screen==HISTORY||screen==WINNINGS||screen==PRIZES||
                (screen==RESULT&&System.currentTimeMillis()-loaded>2300))renderKeep();
        }
    };
    @Override protected void onPause(){
        p.unregisterOnSharedPreferenceChangeListener(onResults);super.onPause();
    }
    @Override protected void onResume(){
        super.onResume();p.registerOnSharedPreferenceChangeListener(onResults);
        if(initial){initial=false;return;}
        book=new Book(this);
        if(screen!=EDIT)renderKeep();
        if(System.currentTimeMillis()-p.getLong("checked",0)>180000)refresh(false);
    }
    @Override public void onRequestPermissionsResult(int request,String[] names,int[] grants){
        super.onRequestPermissionsResult(request,names,grants);
        if(screen==SETTINGS||screen==HOME)renderKeep();
        if(DrawJob.enabled(this))refresh(false);
    }
    void refresh(boolean archive){
        if(busy){if(archive)toast("A check is already running");return;}
        busy=true;status="";
        if(screen==HOME||screen==HISTORY)renderKeep();
        Context context=getApplicationContext();
        DrawJob.IO.execute(()->{
            String msg="";
            int prior=book.all.size();
            try{DrawJob.refresh(context,archive);}
            catch(Exception e){msg=archive?"Couldn’t load older draws. Saved results are still here.":"Couldn’t refresh. Showing saved results.";}
            Book updated=new Book(context);
            final String message=msg;
            runOnUiThread(()->{
                if(isDestroyed()||isFinishing())return;
                busy=false;status=message;book=updated;
                if(archive&&message.isEmpty()){
                    limit+=50;int added=updated.all.size()-prior;
                    toast(added>0?added+" draws added":"You have all draws currently available in the feed.");
                }
                if(screen!=EDIT && screen!=RESULT && screen!=PRIZES)renderKeep();
                else if((screen==RESULT||screen==PRIZES) && !animateDraw && System.currentTimeMillis()-loaded>2200)renderKeep();
                else if(screen==RESULT||screen==PRIZES)scroll.postDelayed(()->{
                    if(!isDestroyed()&&(screen==RESULT||screen==PRIZES))renderKeep();
                },2300);
            });
        });
    }
    void move(int next){
        positions[screen]=scroll.getScrollY();
        if(next<=LINES && screen<=LINES)path.clear();else path.push(screen);
        screen=next;if(next>LINES)positions[next]=0;
        render(true);
    }
    void back(){
        if(screen==EDIT&&!chosen.equals(before)){
            new AlertDialog.Builder(this).setTitle("Discard changes?").setNegativeButton("Keep editing",null)
                .setPositiveButton("Discard",(d,w)->leave()).show();
        }else leave();
    }
    void leave(){
        if(screen==EDIT)g=returnGame;
        if(!path.isEmpty())screen=path.pop();
        else if(screen!=HOME)screen=HOME;
        else {finish();return;}
        render(true);
    }
    @Override public void onBackPressed(){back();}
    void open(Draw d){
        comparison=book.latest[d.g]==d && book.on(d)==null;g=d.g;no=d.no;
        animateDraw=!book.seen(d)&&p.getBoolean("reveal",false)&&ValueAnimator.areAnimatorsEnabled();
        loaded=System.currentTimeMillis();
        p.edit().putBoolean("seen/"+g+"/"+no,true).apply();
        getSystemService(NotificationManager.class).cancel(no*2+g);DrawWidget.updateAll(this);
        if(screen==RESULT){positions[RESULT]=0;render(true);}else move(RESULT);
    }
    Draw adjacent(int direction){
        Draw current=book.find(g,no);
        if(current!=null)for(int i=book.all.indexOf(current)+direction;i>=0&&i<book.all.size();i+=direction)
            if(book.all.get(i).g==g)return book.all.get(i);
        return null;
    }
    @Override public boolean dispatchTouchEvent(android.view.MotionEvent ev){
        if(screen==RESULT){
            if(ev.getActionMasked()==MotionEvent.ACTION_DOWN){startX=ev.getX();startY=ev.getY();}
            if(ev.getActionMasked()==MotionEvent.ACTION_UP){
                float dx=ev.getX()-startX;
                if(Math.abs(dx)>dp(78)&&Math.abs(dx)>2*Math.abs(ev.getY()-startY)){
                    Draw target=adjacent(dx>0?1:-1);
                    if(target!=null){
                        MotionEvent cancel=MotionEvent.obtain(ev);cancel.setAction(MotionEvent.ACTION_CANCEL);
                        super.dispatchTouchEvent(cancel);cancel.recycle();open(target);return true;
                    }
                }
            }
        }
        return super.dispatchTouchEvent(ev);
    }
    void renderKeep(){positions[screen]=scroll.getScrollY();render(false);}
    void render(boolean transition){
        bar.removeAllViews();body.removeAllViews();nav.removeAllViews();
        nav.setVisibility(screen<=LINES?View.VISIBLE:View.GONE);
        if(screen<=LINES){
            space(bar,8);bar.addView(art(2),dp(32),dp(30));space(bar,8);
            grow(bar,type("The Lott Results",17,INK,true));
            if(screen==HOME){
                TextView check=button(busy?"Checking…":"Refresh",0,ACC[0],()->refresh(false));pad(check,6,8);bar.addView(check);
            }
            link(bar,"Options",SUB,()->move(SETTINGS));
            tab(0,"Draws",screen==HOME,()->move(HOME));
            tab(1,"History",screen==HISTORY,()->move(HISTORY));
            tab(2,"My lines",screen==LINES,()->move(LINES));
        }else{
            link(bar,"‹  Back",INK,this::back);
            grow(bar,type(screen==SETTINGS?"Options":screen==WINNINGS?"My winnings":GAMES[g],16,INK,true));
            if(screen==RESULT)link(bar,"Refresh",ACC[g],()->refresh(false));
        }
        if(!status.isEmpty() && screen!=EDIT){
            put(body,status,13,PEACH,false);gap(body,10);
        }
        switch(screen){
            case HOME: home();break;
            case HISTORY: history();break;
            case LINES: myLines();break;
            case RESULT: result();break;
            case EDIT: editor();break;
            case SETTINGS: settings();break;
            case WINNINGS: winnings();break;
            case PRIZES: prizes();break;
        }
        gap(body,20);
        int y=positions[screen];
        scroll.post(()->scroll.scrollTo(0,y));
        if(transition&&ValueAnimator.areAnimatorsEnabled()){
            body.animate().cancel();body.setAlpha(.45f);body.setTranslationY(dp(9));
            body.animate().translationY(0).alpha(1f).setDuration(175).start();
        }
    }
    String checked(){
        long last=p.getLong("checked",0);
        if(last==0)return "Waiting for the first check";
        return "Last checked "+Instant.ofEpochMilli(last).atZone(QLD).format(DateTimeFormatter.ofPattern("d MMM, h:mm a",AU))+" AEST";
    }
    boolean compact(){return getResources().getConfiguration().screenHeightDp<760;}
    void home(){
        if(compact()){
            LinearLayout h=row(body);grow(h,type("Your draws",25,INK,true));put(h,format(today(),"EEE d MMM"),13,SUB,false);gap(body,12);
        }else{title("Your draws");note(body,format(today(),"EEEE d MMMM"));gap(body,18);}
        gameCard(0);gameCard(1);
        LinearLayout info=card(body,PANEL);
        boolean alerts=DrawJob.enabled(this);
        int count=alerts?((p.getBoolean("alert0",true)?1:0)+(p.getBoolean("alert1",true)?1:0)):0;
        put(info,count==0?"Draw alerts are off":count==2?"Draw alerts are on":"Alerts on for one game",15,count==0?PEACH:INK,true);
        if(!compact()){gap(info,6);note(info,count==0?"Tap to manage notifications.":"Notifications keep the numbers hidden.");}
        gap(info,4);note(info,checked());press(info,()->move(SETTINGS));
    }
    void gameCard(int game){
        Draw d=book.latest[game];
        boolean fresh=d!=null&&!book.seen(d);
        LinearLayout card=card(body,DARK[game]),top=row(card),copy=col();grow(top,copy);
        if(compact())pad(card,15,10);
        label(copy,game==0?"NIGHTLY":"MON  /  WED  /  FRI",ACC[game]);gap(copy,9);
        put(copy,GAMES[game],23,INK,true);gap(copy,6);
        note(copy,d==null?"Waiting for results":format(d.date,"EEE d MMM")+"   ·   Draw "+d.no);
        int w=getResources().getConfiguration().screenWidthDp;
        if(w>=342 && getResources().getConfiguration().fontScale<1.3f)top.addView(art(game),dp(w<380?68:87),dp(compact()?76:90));
        gap(card,compact()?8:14);divider(card);gap(card,compact()?8:11);
        LinearLayout actions=row(card);
        LocalDate next=d==null?today():next(game,d.date);
        String state=fresh?"Ready to check":d==null?"Awaiting results":"Checked";
        TextView text=type(state,14,INK,true);grow(actions,text);
        actions.addView(button(d==null?"Retry":fresh?"Check draw":"View result",ACC[game],BG,()->{
            if(d!=null)open(d);else refresh(false);
        }));
        if(d!=null){
            press(top,()->open(d));
            if(!next.isAfter(today())){gap(card,6);note(card,next.isEqual(today())?"Today’s draw is pending":"Waiting for updated results");}
            else if(!fresh){gap(card,6);note(card,"Next draw "+format(next,"EEE d MMM"));}
        }
        gap(body,compact()?10:13);
    }
    void history(){
        title("Draw history");
        LinearLayout filters=row(body);
        for(int i=-1;i<2;i++){
            final int filter=i;
            if(i!=-1)space(filters,5);
            TextView btn=button(i<0?"All":i==0?"Set for Life":"Windfall",historyFilter==i?INK:PANEL,historyFilter==i?BG:SUB,()->{
                historyFilter=filter;limit=30;positions[HISTORY]=0;render(false);
            });
            pad(btn,3,8);grow(filters,btn);
        }
        gap(body,10);
        full(body,"My winnings",ACC[0],()->move(WINNINGS));
        String month="";int count=0;
        for(Draw d:book.all){
            if(historyFilter>=0&&d.g!=historyFilter)continue;
            if(++count>limit)break;
            String m=format(d.date,"MMMM yyyy");
            if(!month.equals(m)){gap(body,18);label(body,m.toUpperCase(AU),SUB);month=m;gap(body,5);}
            LinearLayout r=row(body);pad(r,9,12);
            if(count%2==1)r.setBackground(shape(PANEL,13));
            View accent=new View(this);accent.setBackground(shape(ACC[d.g],4));r.addView(accent,dp(3),dp(32));space(r,10);
            LinearLayout copy=col();grow(r,copy);put(copy,GAMES[d.g],15,INK,true);
            gap(copy,5);note(copy,format(d.date,"EEE d MMM")+"   ·   #"+d.no);
            boolean seen=book.seen(d);
            put(r,seen?"Checked   ›":"New   ›",13,seen?SUB:ACC[d.g],true);
            press(r,()->open(d));
        }
        if(count==0)note(body,"No draws saved yet.");
        if(count>limit)link(body,"Show more",INK,()->{limit+=30;renderKeep();});
        else link(body,busy?"Checking…":"Sync available history",INK,()->refresh(true));
        note(body,"The archive keeps results on your phone. Older draws depend on availability from The Lott.");
    }
    void result(){
        Draw d=book.find(g,no);if(d==null){note(body,"This result is unavailable.");return;}
        boolean reveal=animateDraw;animateDraw=false;
        put(body,format(d.date,"EEEE d MMMM yyyy"),22,INK,true);gap(body,5);
        String historical=book.on(d);
        boolean provisional=historical==null;
        String text=provisional?book.lines(g):historical;
        List<Match> matches=d.compare(text);
        note(body,"Draw "+no+"   /   "+(provisional?(book.latest[g]==d?"Latest draw":"Earlier draw"):matches.size()==1?"1 saved line":matches.size()+" saved lines"));
        gap(body,16);
        LinearLayout draw=card(body,DARK[g]);
        label(draw,"WINNING NUMBERS",ACC[g]);gap(draw,10);
        balls(draw,d.main,g,d,false,reveal?70:-1);gap(draw,14);
        LinearLayout extras=row(draw);grow(extras,type("SUPPLEMENTARIES",11,AUX[g],true));
        LinearLayout right=col();extras.addView(right,dp(95),WRAP_CONTENT);
        balls(right,d.extra,g,d,false,reveal?1100:-1);gap(body,12);
        LinearLayout content=stack(body);
        if(reveal){
            content.setVisibility(View.INVISIBLE);
            content.postDelayed(()->{
                content.setAlpha(0);content.setVisibility(View.VISIBLE);content.animate().alpha(1).setDuration(240).start();
            },1500);
        }
        LinearLayout head=row(content);grow(head,type(provisional?"Compare lines":"Your lines",21,INK,true));
        link(head,"Manage",ACC[g],()->move(LINES));
        if(provisional&&!matches.isEmpty()){
            note(content,"No lines were recorded for this date. A comparison uses your current numbers and stays out of My winnings.");
            if(!comparison)link(content,"Compare current lines",ACC[g],()->{comparison=true;renderKeep();});
        }
        if(matches.isEmpty()){
            gap(content,7);note(content,"No lines saved for this draw.");
            if(book.lines(g).isEmpty())link(content,"Add a line",ACC[g],()->startEdit(g,-1));
        }
        int wins=0;
        if(!provisional||comparison)for(Match m:matches){
            LinearLayout ticket=card(content,PANEL),r=row(ticket);
            put(r,"Line "+m.index,14,INK,true);
            if(m.div>0){
                wins++;space(r,8);TextView badge=put(r,"Div "+m.div,12,ACC[g],true);
                badge.setBackground(shape(DARK[g],12));pad(badge,8,3);
            }
            TextView summary=type(m.main+" main · "+m.extra+" supp",13,m.div>0?INK:SUB,m.div>0);
            summary.setGravity(Gravity.END);grow(r,summary);
            gap(ticket,9);balls(ticket,m.line,g,d,true,-1);
            if(m.div>0){
                gap(ticket,10);
                String cash=d.payment(m.div);
                put(ticket,cash.equals("Pending")?"Prize amount pending":cash.equals("No winners")?"No winners reported · Check entry":cash,15,ACC[g],true);
                press(ticket,()->move(PRIZES));
            }
            gap(content,9);
        }
        if(!matches.isEmpty()&&(!provisional||comparison)){
            String result=wins==0?"No division matches":wins==1?"1 line matches a division":wins+" lines match divisions";
            put(content,result,16,INK,true);gap(content,5);
            note(content,provisional?"Comparison only. Entry for this date is unknown.":"Based on saved lines. Verify against your official entry.");
        }
        if(provisional&&comparison&&!matches.isEmpty()){
            link(content,"Confirm these lines for this draw",ACC[g],()->new AlertDialog.Builder(this)
                .setTitle("Use these lines for draw "+d.no+"?")
                .setMessage("Confirm only if these were the numbers you entered. This records a comparison for this draw in My winnings.")
                .setNegativeButton("Cancel",null).setPositiveButton("Confirm",(dialog,w)->{
                    p.edit().putString("entry/"+d.g+"/"+d.no,text).apply();renderKeep();
                }).show());
        }
        gap(content,12);full(content,"Prize divisions",ACC[g],()->move(PRIZES));
        Draw other=book.latest[1-g];
        if(other!=null && !book.seen(other))link(content,"Check "+GAMES[other.g],ACC[other.g],()->open(other));
        LinearLayout pager=row(content);Draw old=adjacent(1),recent=adjacent(-1);
        if(old!=null)link(pager,"‹  Older draw",INK,()->open(old));
        grow(pager,new View(this));
        if(recent!=null)link(pager,"Newer draw  ›",INK,()->open(recent));
    }
    void prizes(){
        Draw d=book.find(g,no);if(d==null)return;
        title("Prize divisions");note(body,format(d.date,"EEE d MMM yyyy")+"   /   Draw "+no);gap(body,14);
        String lines=book.on(d);List<Match> matches=d.compare(lines!=null?lines:comparison?book.lines(g):"");
        for(int i=1;i<=MAIN[g].length;i++){
            StringJoiner which=new StringJoiner(", ");
            for(Match m:matches)if(m.div==i)which.add("Line "+m.index);
            LinearLayout item=card(body,which.length()>0?DARK[g]:PANEL),h=row(item);
            grow(h,type("Div "+i,16,ACC[g],true));
            if(which.length()>0)put(item,which.toString(),14,ACC[g],true);
            String payment=d.payment(i);
            if(payment.length()<20)put(h,payment,17,INK,true);else put(item,payment,15,INK,true);
            gap(item,7);
            LinearLayout marks=row(item);int count=MAIN[g][i-1],extra=EXTRA[g][i-1];
            dots(marks,count,ACC[g]);dots(marks,extra,AUX[g]);
            if(g==1&&i==6){put(marks," or  ",12,SUB,false);dots(marks,2,ACC[g]);dots(marks,2,AUX[g]);}
            gap(item,6);note(item,requirement(g,i));
            if(d.prizes[i]!=null){
                int total=d.prizes[i].optInt("BlocNumberOfWinners",-1);
                double boost=d.prizes[i].optDouble("PrizeBoostValue",0);
                if(total>0)note(item,String.format(AU,"%,d",total)+(total==1?" winner":" winners"));
                if(boost>0)note(item,"Includes "+money(boost)+" boost");
            }
            gap(body,9);
        }
        note(body,"Prize amounts appear when published. Always check your official entry.");
    }
    void dots(LinearLayout row,int n,int color){
        for(int j=0;j<n;j++){View dot=new View(this);dot.setBackground(shape(color,8));row.addView(dot,dp(11),dp(11));space(row,4);}
    }
    void winnings(){
        title("My winnings");note(body,"Estimated from checked draws and the lines saved for each date. No ticket or account verification.");
        gap(body,13);
        LinearLayout summary=card(body,DARK[0]);
        BigDecimal total=BigDecimal.ZERO;int count=0,pending=0;
        for(Draw d:book.all){
            if(!book.seen(d)||book.on(d)==null)continue;
            for(Match m:d.compare(book.on(d))){
                if(m.div==0)continue;
                count++;BigDecimal cash=d.amount(m.div);
                if(cash==null)pending++;else total=total.add(cash);
                gap(body,10);LinearLayout l=card(body,PANEL);
                put(l,GAMES[d.g]+"   ·   Div "+m.div,16,ACC[d.g],true);gap(l,5);
                note(l,format(d.date,"d MMM yyyy")+"   ·   Line "+m.index+"   ·   #"+d.no);
                gap(l,7);put(l,d.payment(m.div),17,INK,true);
                press(l,()->open(d));
            }
        }
        label(summary,"PUBLISHED CASH DIVIDENDS",ACC[0]);gap(summary,6);
        put(summary,money(total),29,INK,true);gap(summary,8);
        note(summary,count+" matching "+(count==1?"line":"lines")+"  ·  "+pending+" excluded from total");
        if(pending>0)note(summary,"Pending, unconfirmed and instalment prizes are shown separately.");
        if(count==0){gap(body,14);note(body,"Matches will appear here after you check a draw.");}
    }
    void myLines(){
        title("My lines");note(body,"Recurring entries on this phone");
        for(int game=0;game<2;game++){
            int pick=game;gap(body,15);
            LinearLayout top=row(body);grow(top,type(GAMES[game],20,ACC[game],true));
            link(top,"+ Add",ACC[game],()->startEdit(pick,-1));
            List<String> list=rows(book.lines(game));
            for(int i=0;i<list.size();i++){
                int index=i;
                LinearLayout item=card(body,PANEL);LinearLayout h=row(item);
                grow(h,type("Line "+(i+1),14,INK,true));put(h,"Edit   ›",13,SUB,true);gap(item,8);
                balls(item,numbers(list.get(i)),game,null,false,-1);
                press(item,()->startEdit(pick,index));gap(body,7);
            }
            if(list.isEmpty())note(body,"No lines saved");
            link(body,"Paste or edit multiple lines",SUB,()->paste(pick));
        }
        gap(body,11);note(body,"Changes apply to future draws. Earlier draws keep their saved lines.");
        gap(body,8);backupActions(body);
    }
    int returnGame;
    void startEdit(int game,int index){
        if(index<0&&rows(book.lines(game)).size()>=200){toast("Maximum 200 lines");return;}
        returnGame=g;g=game;editing=index;chosen.clear();
        if(index>=0)chosen.addAll(numbers(rows(book.lines(g)).get(index)));
        before=new TreeSet<>(chosen);move(EDIT);
    }
    void editor(){
        title(editing<0?"Add a line":"Edit line "+(editing+1));
        note(body,"Choose "+size(g)+" different numbers from 1 to "+max(g)+".");gap(body,14);
        LinearLayout selected=card(body,DARK[g]),header=row(selected);
        grow(header,type("YOUR SELECTION",11,ACC[g],true));
        put(header,chosen.size()+" of "+size(g),14,INK,true);gap(selected,9);
        if(chosen.isEmpty())note(selected,"Tap a number below to begin.");
        else balls(selected,new ArrayList<>(chosen),g,null,false,-1);
        gap(body,13);
        int columns=Math.min(8,Math.max(5,(getResources().getConfiguration().screenWidthDp-32)/44));
        LinearLayout strip=null;
        for(int i=1;i<=max(g);i++){
            if((i-1)%columns==0)strip=row(body);
            int value=i;boolean on=chosen.contains(i);
            FrameLayout cell=new FrameLayout(this);grow(strip,cell);cell.setMinimumHeight(dp(48));
            TextView t=ball(i,on?ACC[g]:SOFT,38,false);
            cell.addView(t,new FrameLayout.LayoutParams(dp(38),dp(38),Gravity.CENTER));
            cell.setSelected(on);cell.setContentDescription(i+(on?", selected":", available"));
            press(cell,()->{
                if(!chosen.remove(value)){
                    if(chosen.size()==size(g)){toast("Deselect a number first");return;}
                    chosen.add(value);
                }
                renderKeep();
            });
        }
        for(int i=max(g)%columns;i>0&&i<columns;i++)grow(strip,new View(this));
        gap(body,10);note(body,"Applies from "+format(book.effective(g),"EEE d MMM yyyy"));gap(body,13);
        boolean ready=chosen.size()==size(g);
        TextView save=button("Save line",ready?ACC[g]:SOFT,ready?BG:SUB,()->{
            List<String> lines=rows(book.lines(g));
            if(editing<0)lines.add(join(chosen));else lines.set(editing,join(chosen));
            book.save(g,String.join("\n",lines));toast("Line saved");leave();
        });
        save.setEnabled(ready);body.addView(save,MATCH_PARENT,WRAP_CONTENT);
        LinearLayout options=row(body);
        link(options,"Clear",SUB,()->{chosen.clear();renderKeep();});
        if(editing>=0)link(options,"Delete line",PEACH,()->new AlertDialog.Builder(this)
              .setTitle("Delete line "+(editing+1)+"?").setMessage("Earlier draws will keep this line.")
              .setNegativeButton("Cancel",null).setPositiveButton("Delete",(d,w)->{
                    List<String> list=rows(book.lines(g));list.remove(editing);
                    book.save(g,String.join("\n",list));leave();
              }).show());
    }
    void paste(int game){
        EditText edit=new EditText(this);edit.setMinLines(3);edit.setMaxLines(10);
        edit.setText(book.lines(game));edit.setHint("One line per row");pad(edit,20,12);
        AlertDialog dialog=new AlertDialog.Builder(this).setTitle(GAMES[game])
            .setMessage("Enter "+size(game)+" numbers per line, separated by spaces or commas. Applies from "+format(book.effective(game),"d MMM yyyy")+".")
            .setView(edit).setNegativeButton("Cancel",null).setPositiveButton("Save",null).create();
        dialog.show();dialog.getButton(-1).setOnClickListener(v->{
            try{
                String text=canonical(game,edit.getText().toString());
                if(text.isEmpty()&&!book.lines(game).isEmpty()){
                    new AlertDialog.Builder(this).setTitle("Remove all lines for "+GAMES[game]+"?")
                        .setNegativeButton("Cancel",null).setPositiveButton("Remove",(d,w)->{
                            book.save(game,"");dialog.dismiss();renderKeep();
                        }).show();
                }else{book.save(game,text);dialog.dismiss();renderKeep();}
            }catch(IllegalArgumentException invalid){edit.setError(invalid.getMessage());}
        });
    }
    void toggle(LinearLayout parent,String name,String key,boolean initial){
        Switch option=new Switch(this);option.setText(name);option.setTextSize(15);option.setTextColor(INK);
        option.setChecked(p.getBoolean(key,initial));option.setMinHeight(dp(52));option.setSwitchPadding(dp(12));
        option.setOnCheckedChangeListener((v,checked)->{
            SharedPreferences.Editor edit=p.edit().putBoolean(key,checked);
            if(!checked&&key.startsWith("alert"))edit.remove("pending"+key.substring(5));
            edit.apply();
        });
        parent.addView(option,MATCH_PARENT,WRAP_CONTENT);
    }
    void settings(){
        title("Options");gap(body,9);
        LinearLayout alerts=card(body,PANEL);label(alerts,"DRAW ALERTS",ACC[0]);
        toggle(alerts,GAMES[0],"alert0",true);divider(alerts);toggle(alerts,GAMES[1],"alert1",true);
        note(alerts,DrawJob.enabled(this)?"Alerts say “The numbers are in”. Android may delay background checks.":"Notifications are off in Android.");
        link(alerts,"Send test notification",ACC[0],()->{
            if(!DrawJob.notifyDraw(this,0,0,true))notificationSettings();else toast("Test notification sent");
        });
        link(alerts,"Android notification settings",INK,this::notificationSettings);
        gap(body,12);LinearLayout general=card(body,PANEL);
        toggle(general,"Animated draw reveal","reveal",false);
        note(general,"Reveal each ball in turn the first time you open a draw.");gap(general,10);
        note(general,"Swipe right for older draws and left for newer draws.");
        if(android.appwidget.AppWidgetManager.getInstance(this).isRequestPinAppWidgetSupported())
            link(general,"Add home screen widget",ACC[0],()->android.appwidget.AppWidgetManager.getInstance(this)
                .requestPinAppWidget(new ComponentName(this,DrawWidget.class),null,null));
        gap(body,12);backupActions(body);gap(body,14);
        LinearLayout app=card(body,PANEL);
        try{
            android.content.pm.PackageInfo info=getPackageManager().getPackageInfo(getPackageName(),0);
            put(app,"The Lott Results  "+info.versionName+"  ·  Build "+info.versionCode,15,INK,true);
        }catch(Exception ignored){}
        gap(app,6);note(app,checked());link(app,"Check for updates",ACC[0],()->Updates.check(this,true));
        note(app,"Independent results checker by Hasbreo. Your saved numbers stay on this device unless you export them.");
    }
    void notificationSettings(){
        startActivity(new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE,getPackageName()));
    }
    void backupActions(LinearLayout parent){
        LinearLayout box=card(parent,PANEL);label(box,"LINE BACKUP",ACC[0]);gap(box,8);
        note(box,"Export both games’ current lines as a readable JSON file. Store it somewhere private.");
        LinearLayout r=row(box);
        link(r,"Export lines",INK,()->selectFile(true));link(r,"Restore lines",INK,()->selectFile(false));
    }
    void selectFile(boolean write){
        Intent i=new Intent(write?Intent.ACTION_CREATE_DOCUMENT:Intent.ACTION_OPEN_DOCUMENT)
           .addCategory(Intent.CATEGORY_OPENABLE).setType(write?"application/json":"*/*");
        if(write)i.putExtra(Intent.EXTRA_TITLE,"My-Lott-lines-"+today()+".json");
        try{startActivityForResult(i,write?51:52);}catch(ActivityNotFoundException e){toast("No file picker available");}
    }
    @Override protected void onActivityResult(int code,int result,Intent data){
        super.onActivityResult(code,result,data);
        if(code==71){
            if(getPackageManager().canRequestPackageInstalls())Updates.install(this);else toast("Installation cancelled");
            return;
        }
        if(result!=RESULT_OK||data==null||data.getData()==null||(code!=51&&code!=52))return;
        Uri uri=data.getData();Book source=book;
        new Thread(()->{
            try{
                if(code==51){
                    try(OutputStream out=getContentResolver().openOutputStream(uri,"wt")){
                        out.write(source.backup().toString(2).getBytes(StandardCharsets.UTF_8));
                    }
                    Updates.message(this,"Lines exported");return;
                }
                ByteArrayOutputStream bytes=new ByteArrayOutputStream();
                try(InputStream in=getContentResolver().openInputStream(uri)){
                    byte[] buffer=new byte[2048];int n;
                    while((n=in.read(buffer))!=-1){
                        if(bytes.size()+n>65536)throw new IOException();
                        bytes.write(buffer,0,n);
                    }
                }
                String[] lines=Book.readBackup(bytes.toString("UTF-8"));
                runOnUiThread(()->{
                    if(isFinishing()||isDestroyed())return;
                    new AlertDialog.Builder(this).setTitle("Replace current lines?")
                        .setMessage("Set for Life · "+rows(lines[0]).size()+" lines\nWeekday Windfall · "+rows(lines[1]).size()+
                          " lines\n\nBoth games will be replaced, including empty lists. Earlier saved entries remain in history.")
                        .setNegativeButton("Cancel",null).setPositiveButton("Restore",(dialog,w)->{
                            for(int game=0;game<2;game++)book.save(game,lines[game]);
                            renderKeep();toast("Lines restored");
                        }).show();
                });
            }catch(Exception e){Updates.message(this,code==51?"Couldn’t export lines":"Invalid or unreadable backup. No changes made.");}
        }).start();
    }
}
