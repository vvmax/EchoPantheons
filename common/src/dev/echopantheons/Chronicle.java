package dev.echopantheons;

import dev.echopantheons.Archive.Profile;
import dev.echopantheons.Roster.Kind;

/** Each story and tactic has an explicit discovery condition. Index moves by the roster, never by translated text. */
final class Chronicle {
    private static final Chronicle[][] pages=new Chronicle[Language.values().length][Roster.ALL.size()];
    final String likeness,advice,story;
    private final String[] tactics;
    static{
        for(Language lang:Language.values()){
            Chronicle[] book=pages[lang.ordinal()];
            String name=lang==Language.RU?"chronicle_ru":"chronicle_en";
            Content.rows(name,v->{
                Kind k=Roster.ALL.get(v[0]);
                if(k==null||book[k.number]!=null||v.length!=4+k.moves.length)
                    throw new IllegalStateException(name+" invalid entry "+v[0]+" ("+(v.length-4)+" tactics)");
                for(String s:v)if(s.trim().isEmpty())throw new IllegalStateException(name+" missing text "+v[0]);
                book[k.number]=new Chronicle(v);
            });
            for(Kind k:Roster.ALL.values())if(book[k.number]==null)throw new IllegalStateException(name+" missing "+k.id);
        }
    }
    private Chronicle(String[] row){
        likeness=row[1];advice=row[2];story=row[3];
        tactics=java.util.Arrays.copyOfRange(row,4,row.length);
    }
    static Chronicle page(Kind k,Language lang){return pages[lang.ordinal()][k.number];}
    String tactic(int move){return tactics[move];}
    static boolean revealed(Kind k,Profile d,int i){
        return d.defeated(k.id)||d.observed(k.id,i+1)||i==0&&k.rank.equals("mini")&&d.has("hint."+k.id);
    }
}
