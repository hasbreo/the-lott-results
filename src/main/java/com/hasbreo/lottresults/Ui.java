package com.hasbreo.lottresults;

import android.app.*;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.view.*;
import android.widget.*;
import android.util.TypedValue;
import java.util.*;
import java.util.List;
import static android.view.ViewGroup.LayoutParams.*;

abstract class Ui extends Activity {
    static final int BG=0xff0e1018, PANEL=0xff1b1e2a, SOFT=0xff292d3c, INK=0xfff7f7fd,
        SUB=0xffb6bbcc, LINE=0xff343847, PEACH=0xffffb780;
    static final int[] ACC={0xff61e7ce,0xffc5abff}, AUX={0xffffab61,0xff7fee9e}, DARK={0xff103b38,0xff31234d};
    static final int[] RAINBOW={0xffff696f,0xffffac57,0xffffdf70,0xff50dfc0,0xff7ba4ff,0xffc18dff};
    LinearLayout root,body,bar,nav;
    ScrollView scroll;
    int dp(float n){return Math.round(n*getResources().getDisplayMetrics().density);}
    void pad(View v,int x,int y){v.setPadding(dp(x),dp(y),dp(x),dp(y));}
    GradientDrawable shape(int color,int radius){
        GradientDrawable bg=new GradientDrawable();bg.setColor(color);bg.setCornerRadius(dp(radius));return bg;
    }
    LinearLayout col(){
        LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.VERTICAL);return l;
    }
    LinearLayout stack(LinearLayout p){
        LinearLayout l=col();p.addView(l,MATCH_PARENT,WRAP_CONTENT);return l;
    }
    LinearLayout row(LinearLayout parent){
        LinearLayout l=new LinearLayout(this);l.setGravity(Gravity.CENTER_VERTICAL);
        parent.addView(l,MATCH_PARENT,WRAP_CONTENT);return l;
    }
    void grow(LinearLayout p,View v){p.addView(v,new LinearLayout.LayoutParams(0,WRAP_CONTENT,1));}
    void gap(LinearLayout p,int h){p.addView(new View(this),1,dp(h));}
    void space(LinearLayout p,int w){p.addView(new View(this),dp(w),1);}
    void divider(LinearLayout p){View v=new View(this);v.setBackgroundColor(LINE);p.addView(v,MATCH_PARENT,dp(1));}
    LinearLayout card(LinearLayout p,int color){
        LinearLayout l=stack(p);pad(l,15,14);l.setBackground(shape(color,19));return l;
    }
    TextView type(String s,int size,int color,boolean bold){
        TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(color);
        t.setTypeface(Typeface.create(bold?"sans-serif-medium":"sans-serif",size>=21?Typeface.BOLD:Typeface.NORMAL));
        t.setIncludeFontPadding(false);
        if(size>=21)t.setLetterSpacing(-.027f);
        return t;
    }
    TextView put(LinearLayout p,String s,int size,int color,boolean bold){
        TextView t=type(s,size,color,bold);p.addView(t);return t;
    }
    void label(LinearLayout p,String text,int color){
        TextView v=put(p,text,11,color,true);v.setLetterSpacing(.085f);
    }
    void note(LinearLayout p,String s){TextView v=put(p,s,13,SUB,false);v.setLineSpacing(dp(2),1);}
    void title(String s){put(body,s,31,INK,true);gap(body,7);}
    void press(View v,Runnable r){
        v.setFocusable(true);v.setOnClickListener(x->r.run());
        TypedValue attr=new TypedValue();getTheme().resolveAttribute(android.R.attr.selectableItemBackground,attr,true);
        v.setForeground(getDrawable(attr.resourceId));
    }
    TextView button(String s,int fill,int color,Runnable run){
        TextView t=type(s,14,color,true);pad(t,13,10);t.setGravity(Gravity.CENTER);
        t.setMinHeight(dp(48));t.setMinWidth(dp(48));t.setBackground(shape(fill,14));press(t,run);return t;
    }
    void full(LinearLayout parent,String name,int color,Runnable r){
        parent.addView(button(name,color,BG,r),MATCH_PARENT,WRAP_CONTENT);
    }
    void link(LinearLayout parent,String name,int color,Runnable r){
        parent.addView(button(name,0,color,r));
    }
    void toast(String message){Toast.makeText(this,message,Toast.LENGTH_SHORT).show();}
    void setup(){
        root=col();root.setBackgroundColor(BG);root.setOnApplyWindowInsetsListener((v,i)->{
            v.setPadding(i.getSystemWindowInsetLeft(),i.getSystemWindowInsetTop(),i.getSystemWindowInsetRight(),i.getSystemWindowInsetBottom());return i;
        });
        getWindow().setStatusBarColor(BG);getWindow().setNavigationBarColor(BG);
        bar=row(root);pad(bar,9,4);
        scroll=new ScrollView(this);scroll.setClipToPadding(false);
        root.addView(scroll,new LinearLayout.LayoutParams(MATCH_PARENT,0,1));
        body=col();pad(body,16,10);scroll.addView(body,MATCH_PARENT,WRAP_CONTENT);
        nav=row(root);nav.setBackgroundColor(0xff141721);
        setContentView(root);
    }
    View art(int mode){
        return new View(this){
            final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
            @Override protected void onDraw(Canvas c){
                c.translate(getWidth()/2f,getHeight()/2f);c.scale(dp(100)/100f,dp(100)/100f);
                if(mode==2){
                    for(int i=0;i<6;i++){
                        p.setColor(RAINBOW[i]);float x=i*5-15,y=Math.abs(i-2.5f)*3-11;
                        c.drawRoundRect(x,y,x+4,y+14,2,2,p);
                    }
                }else if(mode<2){
                    p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(.8f);p.setColor(mode==0?0xff2b6259:0xff58457b);
                    for(int i=0;i<4;i++)c.drawCircle(0,0,31+4*i,p);
                    p.setStyle(Paint.Style.FILL);
                    for(int i=0;i<3;i++){
                        int x=i==1?12:-12,y=i==0?-10:i==1?5:17,r=i==2?9:14;
                        p.setColor(i==1?AUX[mode]:ACC[mode]);if(i==2)p.setAlpha(140);c.drawCircle(x,y,r,p);
                        p.setColor(0x88ffffff);c.drawCircle(x-4,y-4,3,p);
                    }
                }else{
                    p.setColor(getTag() instanceof Integer?(Integer)getTag():SUB);
                    if(mode==3){
                        c.drawCircle(-5,4,4,p);c.drawCircle(5,4,4,p);c.drawCircle(0,-5,4,p);
                    }else{
                        p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(1.9f);p.setStrokeCap(Paint.Cap.ROUND);
                        if(mode==4){
                            c.drawCircle(0,0,8.5f,p);c.drawLine(0,-4,0,1,p);c.drawLine(0,1,4,3,p);
                        }else for(int y=-6;y<=6;y+=6){
                            c.drawPoint(-9,y,p);c.drawLine(-4,y,9,y,p);
                        }
                    }
                }
            }
        };
    }
    void tab(int i,String s,boolean active,Runnable click){
        LinearLayout v=col();grow(nav,v);v.setGravity(Gravity.CENTER);press(v,click);
        v.setContentDescription(s);v.setSelected(active);
        View mark=new View(this);mark.setBackground(shape(active?ACC[0]:0,2));v.addView(mark,dp(48),dp(3));
        gap(v,6);View symbol=art(i+3);symbol.setTag(active?ACC[0]:SUB);v.addView(symbol,dp(28),dp(23));gap(v,4);
        put(v,s,12,active?INK:SUB,true).setGravity(Gravity.CENTER);gap(v,9);
    }
    TextView ball(int n,int fill,int size,boolean extra){
        TextView t=type(Integer.toString(n),15,fill==SOFT?SUB:BG,true);t.setGravity(Gravity.CENTER);
        t.setBackground(shape(fill,80));t.setSingleLine();t.setPadding(dp(1),0,dp(1),0);
        t.setAutoSizeTextTypeUniformWithConfiguration(10,15,1,TypedValue.COMPLEX_UNIT_SP);
        if(extra)t.setPaintFlags(t.getPaintFlags()|Paint.UNDERLINE_TEXT_FLAG);
        t.setMinHeight(dp(size));return t;
    }
    void balls(LinearLayout parent,List<Integer> nums,int g,Book.Draw draw,boolean saved,int delay){
        LinearLayout strip=row(parent);strip.setGravity(Gravity.CENTER_VERTICAL|Gravity.START);
        int cols=Math.max(nums.size(),Rules.size(g));
        int size=Math.min(39,(Math.min(520,getResources().getConfiguration().screenWidthDp)-66)/cols-4);
        size=Math.max(20,size);
        for(int i=0;i<nums.size();i++){
            int n=nums.get(i);boolean main=draw==null||draw.main.contains(n),extra=draw!=null&&draw.extra.contains(n);
            TextView t=ball(n,main?ACC[g]:extra?AUX[g]:SOFT,size,extra&&saved);
            if(saved && draw!=null)t.setContentDescription(n+(main?", winning match":extra?", supplementary match":", no match"));
            LinearLayout.LayoutParams params=new LinearLayout.LayoutParams(dp(size),dp(size));
            if(nums.size()>2)params.weight=1;
            if(i>0)params.leftMargin=dp(4);
            FrameLayout frame=new FrameLayout(this);strip.addView(frame,params);
            frame.addView(t,new FrameLayout.LayoutParams(dp(size),dp(size),Gravity.CENTER));
            if(delay>=0){
                t.setAlpha(0);t.setTranslationY(dp(9));t.setScaleX(.8f);t.setScaleY(.8f);
                t.animate().alpha(1).translationY(0).scaleX(1).scaleY(1).setStartDelay(delay+i*145L).setDuration(210).start();
            }
        }
    }
}
