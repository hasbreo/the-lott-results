package com.hasbreo.lottresults;
import java.time.*;
import java.util.*;
public final class RulesTest {
    static void check(boolean yes){if(!yes)throw new AssertionError();}
    public static void main(String[] args){
        int[][][] want={
            {{0,0,0},{0,0,0},{0,0,0},{0,8,8},{7,6,6},{5,4,4},{3,2,0},{1,0,0}},
            {{0,0,0},{0,0,6},{0,0,6},{0,5,5},{4,4,4},{3,2,0},{1,0,0}}
        };
        int tested=0;
        for(int g=0;g<2;g++)for(int m=0;m<want[g].length;m++)for(int s=0;s<=2;s++){
            check(Rules.division(g,m,s)==want[g][m][s]);tested++;
        }
        check(Rules.canonical(0,"7,6, 5 4 3 02 1").equals("1 2 3 4 5 6 7"));
        check(Rules.canonical(1,"1 2 3 4 5 45\n 2 3 4 5 6 44").contains("45\n"));
        for(String bad:new String[]{"1 1 2 3 4 5","0 2 3 4 5 6","1 2 3 4 5 46","1 2 3","oops"}){
            try{Rules.canonical(1,bad);throw new AssertionError();}catch(IllegalArgumentException ok){}
        }
        LocalDate fri=LocalDate.of(2026,12,18);
        check(Rules.next(1,fri).equals(fri.plusDays(3)));
        check(Rules.next(0,fri).equals(fri.plusDays(1)));
        NavigableMap<LocalDate,String> sets=new TreeMap<>();
        sets.put(fri,"old");sets.put(fri.plusDays(3),"new");
        check(Rules.forDate(sets,fri.minusDays(1))==null);
        check(Rules.forDate(sets,fri.plusDays(2)).equals("old"));
        check(Rules.forDate(sets,fri.plusDays(3)).equals("new"));
        check(Rules.hits(Rules.numbers("1 3 7"),Arrays.asList(1,2,3))==2);
        System.out.println(tested+" division cases plus input, history and schedules passed");
    }
}
