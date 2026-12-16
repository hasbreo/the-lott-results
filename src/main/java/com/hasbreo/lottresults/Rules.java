package com.hasbreo.lottresults;

import java.time.*;
import java.util.*;

final class Rules {
    static final String[] GAMES={"Set for Life","Weekday Windfall"};
    static final ZoneId QLD=ZoneId.of("Australia/Brisbane");
    static final int[][] MAIN={{7,6,6,5,5,4,4,3},{6,5,5,4,3,1}};
    static final int[][] EXTRA={{0,1,0,1,0,1,0,1},{0,1,0,0,1,2}};

    static int size(int g){return 7-g;}
    static int max(int g){return 44+g;}
    static boolean scheduled(int g, LocalDate d){
        int wd=d.getDayOfWeek().getValue();
        return g==0 || wd==1 || wd==3 || wd==5;
    }
    static LocalDate next(int g, LocalDate after){
        do {after=after.plusDays(1);} while(!scheduled(g,after));
        return after;
    }
    static int division(int g,int main,int extra){
        if(main<0||extra<0||extra>2||main+extra>size(g))return 0;
        for(int i=0;i<MAIN[g].length;i++)
            if(main>=MAIN[g][i] && extra>=EXTRA[g][i])return i+1;
        return 0;
    }
    static String requirement(int g,int d){
        int m=MAIN[g][d-1],s=EXTRA[g][d-1];
        return (g==1 && d==6?"1 or 2":String.valueOf(m))+" main"+(s>0?" + "+s+" supp":"");
    }
    static String canonical(int g,String text){
        StringJoiner lines=new StringJoiner("\n");
        int n=0;
        for(String row:text.split("\\R")){
            if(row.trim().isEmpty())continue;
            if(++n>200)throw new IllegalArgumentException("Maximum 200 lines per game");
            SortedSet<Integer> set=new TreeSet<>();
            String error="Line "+n+" needs "+size(g)+" different numbers from 1 to "+max(g);
            for(String token:row.trim().split("[,\\s]+")){
                int v;
                try{v=Integer.parseInt(token);}catch(NumberFormatException e){throw new IllegalArgumentException(error);}
                if(v<1||v>max(g)||!set.add(v))throw new IllegalArgumentException(error);
            }
            if(set.size()!=size(g))throw new IllegalArgumentException(error);
            lines.add(join(set));
        }
        return lines.toString();
    }
    static String join(Collection<Integer> nums){
        StringJoiner s=new StringJoiner(" ");
        for(int i:nums)s.add(Integer.toString(i));
        return s.toString();
    }
    static List<String> rows(String text){
        List<String> result=new ArrayList<>();
        if(!text.isEmpty())Collections.addAll(result,text.split("\n"));
        return result;
    }
    static List<Integer> numbers(String row){
        List<Integer> values=new ArrayList<>();
        for(String n:row.split(" "))if(!n.isEmpty())values.add(Integer.parseInt(n));
        return values;
    }
    static int hits(List<Integer> line,Collection<Integer> drawn){
        int n=0;for(int i:line)if(drawn.contains(i))n++;
        return n;
    }
    static String forDate(NavigableMap<LocalDate,String> sets, LocalDate d){
        Map.Entry<LocalDate,String> entry=sets.floorEntry(d);
        return entry==null?null:entry.getValue();
    }
}
