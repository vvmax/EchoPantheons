package dev.echopantheons;

import dev.echopantheons.Archive.Profile;
import java.util.*;

/** A virtual personal chest, shared across the four physical entrances. The
 * client only sees names and button numbers. Native stacks remain server-side. */
final class Recovery {
    static final int PAGE=12;
    private static final String TITLE="recovery.name.",ICON="recovery.icon.",DATA="recovery.stack.";
    static boolean accepts(Hero p){
        return p.world().dimension()==1&&p.world().rules().recover&&!p.keep()&&!p.observer();
    }
    static int count(Profile d){return d.number("recovery.size");}
    /** Only call this for a native stack that round-tripped successfully.
     * A false result leaves the stack under the original drop handler. */
    static boolean deposit(Hero p,String id,String name,int quantity,String packed){
        if(!accepts(p)||quantity<=0||packed==null||packed.isEmpty())return false;
        Profile d=p.data();
        long next=d.time("recovery.next")+1;
        String label=clean(name);
        if(label.isEmpty())label=Content.ITEMS.containsKey(id)?Content.name(id):"Предмет";
        d.set("recovery.next",next);
        d.blob(DATA+next,packed);
        // A vanilla registry key is safe to show without transmitting a player's
        // NBT. Third-party item renderers may require additional data.
        boolean known=Content.ITEMS.containsKey(id)||id.startsWith("minecraft:")&&id.length()<140;
        d.set(ICON+next,known?id:"return_cache");
        d.set(TITLE+next,label+(quantity==1?"":" ×"+quantity));
        d.add("recovery.size",1);
        return true;
    }
    private static String clean(String name){
        if(name==null)return "";
        StringBuilder s=new StringBuilder();
        for(int i=0;i<name.length();){
            int c=name.codePointAt(i);i+=Character.charCount(c);
            if(c=='§'){if(i<name.length())i+=Character.charCount(name.codePointAt(i));continue;}
            if(Character.isISOControl(c)||Character.getType(c)==Character.FORMAT)continue;
            if(s.length()>=46){s.append('…');break;}
            s.appendCodePoint(c);
        }
        return s.toString().trim();
    }
    static List<Long> items(Profile d){
        List<Long> ids=new ArrayList<>();
        if(count(d)>0)for(String key:d.keys())
            if(key.startsWith(TITLE))ids.add(Long.parseLong(key.substring(TITLE.length())));
        Collections.sort(ids);
        return ids;
    }
    static String label(Profile d,long id){return d.get(TITLE+id);}
    static String icon(Profile d,long id){return d.get(ICON+id);}
    private static int vacancy(Pilgrim p){
        for(int i=0;i<36;i++)if(p.amount(i)==0)return i;
        return -1;
    }
    private static boolean deliver(Pilgrim p,long id,int slot){
        Profile d=p.data();
        if(slot<0||!d.has(TITLE+id)||d.retrieving||!p.alive()||p.observer())return false;
        d.retrieving=true;
        try{
            if(!p.recover(d.blob(DATA+id),slot))return false;
            d.set(TITLE+id,"");d.set(ICON+id,"");d.blob(DATA+id,"");
            d.add("recovery.size",-1);
            return true;
        }finally{d.retrieving=false;}
    }
    static String retrieve(Pilgrim p,long id){
        Profile d=p.data();
        if(count(d)==0)return "В сундуке больше нет вещей.";
        int n=0,checked=0;
        List<Long> ids=id==0?items(d):Collections.singletonList(id);
        for(long key:ids){
            int slot=vacancy(p);
            if(slot<0||++checked>48)break;
            if(deliver(p,key,slot))n++;
        }
        if(n>0)Chime.RECOVER.send(p);
        if(n>0)return "Возвращено стопок • "+n+". Осталось • "+count(d)+".";
        if(vacancy(p)<0)return "Освободите место. Вещи остаются в сундуке.";
        return "Стопка недоступна. Сохранённые данные оставлены в сундуке.";
    }
}
