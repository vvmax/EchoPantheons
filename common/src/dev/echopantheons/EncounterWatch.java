package dev.echopantheons;

import dev.echopantheons.Archive.*;
import java.util.*;

/** A third-party removal may bypass death and despawn handlers. Only completed
 * reservations enter this queue. Never wake terrain to check a sleeping boss. */
final class EncounterWatch {
    private static final int STALE=200, CONFIRM=100;
    private static final class Entry {
        final Site site;
        final String token;
        long firstMiss=Long.MIN_VALUE;
        long checkedBeat=Long.MIN_VALUE;
        long next;
        Entry(Site s){site=s;token=s.get("active");}
    }
    private final Map<Point,Entry> active=new LinkedHashMap<>();
    void clear(){active.clear();}
    void add(Site s){
        active.put(s.pos,new Entry(s));
    }
    private static boolean current(Archive a,Entry e){
        return e.site==a.site(e.site.pos)&&e.token.equals(e.site.get("active"));
    }
    private static boolean ready(Land w,Point c,int r){
        for(int x=(c.x-r)>>4;x<=(c.x+r)>>4;x++)
            for(int z=(c.z-r)>>4;z<=(c.z+r)>>4;z++)
                if(!w.actorsReady(x*16+8,z*16+8))return false;
        return true;
    }
    void tick(Land w,long now){
        if(w.dimension()!=0||active.isEmpty()||now%5!=0)return;
        // Bound both the queue work and the number of native spatial queries.
        Archive a=w.archive();
        Iterator<Entry> it=active.values().iterator();
        Entry e=it.next();it.remove();
        if(!current(a,e))return;
        if(!check(w,a,e,now)&&current(a,e))active.putIfAbsent(e.site.pos,e);
    }
    private boolean check(Land w,Archive a,Entry e,long now){
        Site site=e.site;
        boolean finale=site.rite().finale();
        if(finale){
            // Passages owns both the lobby and the live fight. Only a dangling
            // altar restored without the corresponding reservation belongs here.
            Row hall=Passages.hall(a,site.number("arena")-1);
            if(hall!=null&&e.token.equals(hall.get("key"))&&!hall.has("closed"))return true;
        }
        Row row=a.existing("fight."+e.token);
        long beat=row==null?site.time("startedAt"):Math.max(row.time("beat"),row.time("born"));
        if(beat!=e.checkedBeat){
            e.checkedBeat=beat;e.firstMiss=Long.MIN_VALUE;
        }
        if(now<e.next)return false;
        e.next=now+20;
        if(now-beat<STALE||!w.ready(site.pos.x,site.pos.z)){
            e.firstMiss=Long.MIN_VALUE;return false;
        }
        int radius=Encounter.radius(site);
        if(!finale){
            // Last saved location can be outside the ring for one tick before recall.
            Point where=row!=null&&row.has("location")?Point.parse(row.get("location")):site.pos;
            if(!ready(w,site.pos,radius+4)||!ready(w,where,4)){
                e.firstMiss=Long.MIN_VALUE;return false;
            }
            if(e.firstMiss!=Long.MIN_VALUE&&now-e.firstMiss<CONFIRM)return false;
            String uid=row==null?"":row.get("actor");
            if(w.actorExists(site.pos,radius+2,e.token,uid)||
                    where.distanceSq(site.pos)>radius*radius&&w.actorExists(where,2,e.token,uid)){
                e.firstMiss=Long.MIN_VALUE;e.next=now+CONFIRM;return false;
            }
        }
        if(e.firstMiss==Long.MIN_VALUE){
            e.firstMiss=now;return false;
        }
        if(now-e.firstMiss<CONFIRM)return false;
        if(!current(a,e))return true;
        Encounter fight=finale?null:Encounter.resume(w,e.token);
        if(fight!=null)fight.finish(w,false);
        else{
            site.finish(now,false);
            Encounter.discard(a,e.token);
            Ritual.reset(w,site,true);
            if(finale&&site.scheme().controller.equals(w.at(site.pos)))w.place(site.pos,site.scheme().controller,5);
        }
        return true;
    }
}
