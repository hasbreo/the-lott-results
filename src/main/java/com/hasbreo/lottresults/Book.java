package com.hasbreo.lottresults;

import android.content.*;
import org.json.*;
import java.math.*;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;

final class Book {
    final SharedPreferences p;
    private final Map<Integer,NavigableMap<LocalDate,String>> sets=new HashMap<>();
    final List<Draw> all=new ArrayList<>();
    final Draw[] latest=new Draw[2];
    static final Locale AU=Locale.forLanguageTag("en-AU");
    static final String PREFIX="set/";
    static String format(LocalDate date,String pattern){
        return date.format(DateTimeFormatter.ofPattern(pattern,AU));
    }
    static LocalDate today(){return LocalDate.now(Rules.QLD);}
    static SharedPreferences prefs(Context c){return c.getSharedPreferences("draws",0);}
    static String current(SharedPreferences p,int g){return p.getString("lines"+g,"");}
    Book(Context context){
        p=prefs(context);
        for(int i=0;i<2;i++)sets.put(i,new TreeMap<>());
        for(Map.Entry<String,?> entry:p.getAll().entrySet()){
            String key=entry.getKey();
            if(key.startsWith("draw/")){
                try{
                    int g=Integer.parseInt(key.split("/")[1]);
                    Draw d=new Draw(g,new JSONObject((String)entry.getValue()));
                    all.add(d);
                    if(latest[g]==null || d.no>latest[g].no)latest[g]=d;
                }catch(Exception ignored){}
            }else if(key.startsWith(PREFIX)){
                try{String[] k=key.split("/");
                    sets.get(Integer.parseInt(k[1])).put(LocalDate.parse(k[2]),(String)entry.getValue());
                }catch(Exception ignored){}
            }
        }
        all.sort(Comparator.comparing((Draw d)->d.date).reversed().thenComparingInt(d->d.g));
        for(int i=0;i<2;i++){
            String old=current(p,i);
            if(sets.get(i).isEmpty() && !old.isEmpty()){
                // The old app cannot tell us when these selections started.
                LocalDate from=today();
                sets.get(i).put(from,old);
                p.edit().putString(PREFIX+i+"/"+from,old).apply();
            }
        }
    }
    Draw find(int game,int number){
        if(game<0||game>1)return null;
        for(Draw d:all)if(d.g==game&&d.no==number)return d;
        return null;
    }
    boolean seen(Draw d){return p.getBoolean("seen/"+d.g+"/"+d.no,false);}
    String lines(int g){return current(p,g);}
    String on(Draw d){
        String saved=Rules.forDate(sets.get(d.g),d.date);
        return saved==null?null:saved;
    }
    LocalDate effective(int g){
        LocalDate now=today();
        if(sets.get(g).isEmpty())return latest[g]==null?now:latest[g].date;
        if(latest[g]!=null && !latest[g].date.isBefore(now))now=latest[g].date;
        return Rules.next(g,now);
    }
    void save(int g,String text){
        String value=Rules.canonical(g,text);
        LocalDate date=effective(g);
        sets.get(g).put(date,value);
        p.edit().putString("lines"+g,value).putString(PREFIX+g+"/"+date,value).apply();
    }
    JSONObject backup()throws JSONException{
        JSONObject result=new JSONObject().put("format","HasbreoLines1");
        for(int g=0;g<2;g++)result.put("lines"+g,lines(g));
        return result;
    }
    static String[] readBackup(String json)throws Exception{
        JSONObject obj=new JSONObject(json);
        if(!"HasbreoLines1".equals(obj.getString("format")))throw new JSONException("Unknown format");
        String[] lines=new String[2];
        for(int g=0;g<2;g++){
            Object text=obj.get("lines"+g);
            if(!(text instanceof String))throw new JSONException("Invalid lines");
            lines[g]=Rules.canonical(g,(String)text);
        }
        return lines;
    }
    static final class Draw {
        final int g,no;
        final LocalDate date;
        final List<Integer> main,extra;
        final JSONObject[] prizes=new JSONObject[9];
        Draw(int game,JSONObject item)throws Exception{
            if(game<0||game>1)throw new JSONException("Bad product");
            g=game;no=item.getInt("DrawNumber");
            date=LocalDate.parse(item.getString("DrawDate").substring(0,10));
            if(no<=0||date.isAfter(today()))throw new JSONException("Bad draw");
            Set<Integer> used=new HashSet<>();
            main=decode(item.getJSONArray("PrimaryNumbers"),Rules.size(g),used);
            extra=decode(item.getJSONArray("SecondaryNumbers"),2,used);
            JSONArray dividends=item.optJSONArray("Dividends");
            if(dividends!=null)for(int i=0;i<dividends.length();i++){
                JSONObject row=dividends.optJSONObject(i);
                if(row==null)continue;
                int n=row.optInt("Division");
                if(n>=1 && n<=Rules.MAIN[g].length)prizes[n]=row;
            }
        }
        List<Integer> decode(JSONArray values,int count,Set<Integer> used)throws Exception{
            if(values.length()!=count)throw new JSONException("Incomplete draw");
            List<Integer> row=new ArrayList<>();
            for(int i=0;i<count;i++){
                int n=Integer.parseInt(String.valueOf(values.get(i)));
                if(n<1||n>Rules.max(g)||!used.add(n))throw new JSONException("Invalid ball");
                row.add(n);
            }
            Collections.sort(row);return row;
        }
        BigDecimal amount(int div){
            JSONObject prize=prizes[div];
            if(prize==null||prize.optInt("BlocNumberOfWinners",-1)<=0 ||
                prize.optDouble("InstalmentAmount",0)>0 || prize.optDouble("UpfrontDividend",0)>0 ||
                (g==0 && div<=2))return null;
            try{
                BigDecimal n=new BigDecimal(String.valueOf(prize.get("BlocDividend")));
                return n.signum()>0?n:null;
            }catch(Exception e){return null;}
        }
        String payment(int div){
            JSONObject prize=prizes[div];
            if(prize==null)return "Pending";
            if(prize.optInt("BlocNumberOfWinners",-1)==0)return "No winners";
            double up=prize.optDouble("UpfrontDividend",0),month=prize.optDouble("InstalmentAmount",0);
            if(up>0||month>0)return (up>0?money(up)+" upfront":"")+(up>0&&month>0?" + ":"")+(month>0?money(month)+" monthly":"");
            BigDecimal value=amount(div);
            if(value!=null)return money(value);
            return g==0&&div<=2?"Check instalments":"Pending";
        }
        List<Match> compare(String text){
            List<Match> result=new ArrayList<>();
            for(String row:Rules.rows(text))result.add(new Match(this,row,result.size()+1));
            return result;
        }
    }
    static String money(Number n){return java.text.NumberFormat.getCurrencyInstance(AU).format(n);}
    static final class Match {
        final List<Integer> line;
        final int main,extra,div,index;
        Match(Draw d,String row,int pos){
            line=Rules.numbers(row);index=pos;
            main=Rules.hits(line,d.main);extra=Rules.hits(line,d.extra);
            div=Rules.division(d.g,main,extra);
        }
    }
}
