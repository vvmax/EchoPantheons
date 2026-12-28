package dev.echopantheons;

import dev.echopantheons.Roster.Kind;
import dev.echopantheons.Roster.Move;
import java.io.*;
import java.util.StringJoiner;

/** Share phase restrictions, names, summons and timings with the in-game book. */
public final class Guide {
    private static final Language ru=Language.RU;

    private static String contact(Kind k,int action){
        return ru.extra(k,action)+" ("+ru.timing(k,action)+")";
    }

    private static String moves(Kind k){
        if(k.moves.length==0)return "Без атак";
        StringJoiner rows=new StringJoiner("<br>");
        for(int i=0;i<k.moves.length;i++){
            Move m=k.moves[i];
            String phases=ru.phases(k,i+1);
            String name=ru.move(k,i);
            if(!phases.isEmpty())name=phases+" • "+name;
            if(m.shape.equals("call"))name+=" `"+m.effect+"`";
            rows.add(name+" ("+ru.timing(k,i+1)+")");
        }
        if(k.elite)rows.add(contact(k,Cue.MELEE));
        if(k.decoys())rows.add(contact(k,Cue.KNIFE));
        return rows.toString();
    }

    public static void main(String[] args)throws IOException{
        Writer out=new OutputStreamWriter(System.out,"UTF-8");
        for(Kind k:Roster.ALL.values()){
            StringJoiner gates=new StringJoiner(" → ");
            for(int i=2;i<=k.phase(0);i++)gates.add(k.threshold(i)+"%");
            out.write(String.join("\t",k.id,ru.mob(k),Integer.toString(k.group),k.rank,k.temper,
                Integer.toString(k.hp),gates.toString(),moves(k))+"\n");
        }
        out.flush();
    }
}
