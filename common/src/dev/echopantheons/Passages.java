package dev.echopantheons;

import dev.echopantheons.Archive.*;
import java.util.*;
import static dev.echopantheons.Observatory.*;

/** Overworld-owned reservations. A group can only ever enter its own copy
 * of the hall. An offline traveler keeps the return address, never ownership
 * of a room that has since been assigned to a different encounter. */
final class Passages {
    static final int DELAY=100, TIMEOUT=1200, LOBBY=3600, DEPART=600;
    static final int WRITES=86, READS=520;
    private static final String[] KEYS={"hall.0","hall.1","hall.2","hall.3"};
    private final int[] cursor=new int[COUNT];
    private int turn;
    private boolean running;
    void reset(){Arrays.fill(cursor,0);turn=0;}
    static Row hall(Archive a,int i){return i>=0&&i<COUNT?a.existing(KEYS[i]):null;}
    static Row ticket(Pilgrim p){
        Profile d=p.data();
        Row r=hall(p.world().archive(),d.number("hall")-1);
        return r!=null&&r.get("key").equals(d.get("passage"))?r:null;
    }
    static boolean belongs(Pilgrim p,String token){
        return token.equals(p.data().get("passage"))&&ticket(p)!=null;
    }
    static int free(Realm w){
        for(int i=0;i<COUNT;i++)if(hall(w.archive(),i)==null)return i;
        return -1;
    }
    private static Site altar(Archive archive,Row row){
        Site site=archive.site(Point.parse(row.get("site")));
        return site!=null&&site.id().equals("nameless")&&row.get("key").equals(site.get("active"))?site:null;
    }
    Realm.Arrival open(Transit root,Site site,UUID key,Pilgrim owner){
        if(!root.rules().interworld||root.dimension()!=0||!key.toString().equals(site.get("active")))return null;
        int n=free(root);
        if(n<0)return null;
        Transit w=root.other(1,true);
        if(w==null||w.dimension()!=1||w.archive()!=root.archive())return null;
        Point c=origin(n);
        if(!w.border(c.offset(-22,-22))||!w.border(c.offset(22,22)))return null;
        if(!w.request(c,1))return null;
        Row row=root.archive().global(KEYS[n]);
        cursor[n]=0;
        row.set("key",key.toString());row.set("site",site.pos.toString());
        row.set("owner",owner.id().toString());row.set("start",root.now());
        if(!owner.creative())row.flag("paid",true);
        site.set("arena",n+1);
        return ()->{
            if(hall(root.archive(),n)!=row)return;
            root.archive().remove(KEYS[n]);site.set("arena",0);
            w.release(c,1);
        };
    }
    /** The five seals and lens are permanent attunement. Only the entrance
     * cost belongs to this reservation. Consume the receipt before delivery. */
    private static void refund(Archive a,Row row){
        if(row.has("paid")){
            row.flag("paid",false);
            a.profile(UUID.fromString(row.get("owner"))).owe("mythic_offering",5);
        }
    }
    private static void shut(Transit root,Row row,boolean failed,String reason,String en){
        Archive a=root.archive();
        Site s=altar(a,row);
        if(row.has("closed"))return;
        if(failed)refund(a,row);
        row.set("closed",Math.max(1,root.now()));
        String key=row.get("key");
        if(s!=null){
            s.finish(root.now(),false);
            if(failed)s.set("ready",0);
            if(root.loaded(s.pos)&&root.at(s.pos).equals(s.scheme().controller))root.place(s.pos,s.scheme().controller,5);
        }
        Encounter.discard(a,key);
        if(!reason.isEmpty()){
            Pilgrim owner=root.player(UUID.fromString(row.get("owner")));
            if(owner!=null)owner.notice(owner.tr(reason,en));
            Transit inter=root.other(1,false);
            if(inter!=null)for(Pilgrim p:inter.players())if(belongs(p,key))p.notice(p.tr(reason,en));
        }
    }
    static void ended(Realm w,Site s){
        Row row=hall(w.archive(),s.number("arena")-1);
        if(row!=null&&row.get("key").equals(s.get("active"))){
            row.set("closed",Math.max(1,w.now()));
            Transit root=((Transit)w).other(0,false);
            if(root!=null&&root.loaded(s.pos)&&root.at(s.pos).equals(s.scheme().controller))
                root.place(s.pos,s.scheme().controller,5);
        }
    }
    private static void invalid(Transit root,Row row){
        shut(root,row,true,"Не удалось подготовить Междумирье. Входной дар доступен в Летописи.",
            "Could not prepare the Interworld. Collect your offering in the Chronicle.");
    }
    private static void discard(Transit w,Archive a,int index){
        a.remove(KEYS[index]);
        if(w!=null)w.release(origin(index),1);
    }
    /** Only one builder runs per tick across all four halls. Recheck previously
     * written tiles after restart, since chunks and the ledger save separately. */
    private void build(Transit root,Transit w,int n,Row row){
        Observatory.Cell[] cells=plan();Point c=origin(n);
        long end=System.nanoTime()+2500000;
        int writes=0,reads=0;
        while(cursor[n]<cells.length&&writes<WRITES&&reads++<READS){
            if(reads>1&&System.nanoTime()>end)return;
            Observatory.Cell cell=cells[cursor[n]];
            Point p=cell.at(c);String current=w.at(p);
            if(!current.equals(cell.id)||w.mode(p)!=cell.mode){
                if(!current.equals("air")&&!current.equals(cell.id)){
                    invalid(root,row);return;
                }
                if(!w.place(p,cell.id,cell.mode)){invalid(root,row);return;}
                writes++;
            }
            cursor[n]++;
        }
        if(cursor[n]!=cells.length||root.now()-row.time("start")<DELAY)return;
        if(!safe(w,pad(c))||!w.at(gate(c)).equals("rift_gate")){invalid(root,row);return;}
        Site s=altar(root.archive(),row);
        if(s==null){invalid(root,row);return;}
        if(root.loaded(s.pos)){
            if(!root.at(s.pos).equals(s.scheme().controller)){invalid(root,row);return;}
            root.place(s.pos,s.scheme().controller,6);
        }
        row.set("open",Math.max(1,root.now()));
        Pilgrim owner=root.player(UUID.fromString(row.get("owner")));
        if(owner!=null)Chime.GATE.send(owner);
        if(owner!=null)owner.notice(owner.tr("§bВрата открыты. Нажмите на алтарь, затем на знак в центре Междумирья.","§bThe gate is open. Use the altar, then the central sign in the Interworld."));
    }
    static void end(Transit root){
        root.archive().gates.tick(root);
        Transit rift=root.other(1,false);
        if(rift!=null)for(Pilgrim p:rift.players())traveler(p);
    }
    /** Called by the overworld even if a vacant arena is no longer ticking. */
    void tick(Transit root){
        if(running||root.dimension()!=0)return;
        Archive a=root.archive();
        int builder=-1;
        running=true;
        try{
            for(int j=0;j<COUNT;j++){
                int n=(j+turn)%COUNT;
                Row row=hall(a,n);if(row==null)continue;
                Transit w=root.other(1,!row.has("closed"));
                Point c=origin(n);
                long now=root.now();
                if(row.has("closed")){
                    if(w==null){discard(null,a,n);continue;}
                    if(now%10!=0)continue;
                    boolean occupied=false;
                    for(Pilgrim p:w.players())if(ticket(p)==row){occupied=true;break;}
                    if(!occupied)discard(w,a,n);
                    continue;
                }
                if(w==null||altar(a,row)==null||root.difficulty()==0||!root.rules().enabled("nameless")){
                    if(row.has("battle"))shut(root,row,false,"Испытание закрыто.","Trial closed.");
                    else invalid(root,row);
                    continue;
                }
                boolean loaded=ready(w,c);
                if(!loaded||now-row.time("start")<12||now%80==0){
                    if(!w.request(c,1)&&!row.has("battle")){invalid(root,row);continue;}
                }
                if(row.has("battle")){
                    Row battle=a.existing("fight."+row.get("key"));
                    if(battle==null||now-Math.max(row.time("battle"),battle.time("beat"))>=TIMEOUT)
                        shut(root,row,false,"Бой завершён без награды.","The fight ended without rewards.");
                }else if(!row.has("open")){
                    if(now-row.time("start")>TIMEOUT){invalid(root,row);continue;}
                    if(loaded&&builder<0)builder=n;
                }else if(now%20==0){
                    for(Pilgrim p:w.players())if(ticket(p)==row&&p.eligible()){
                        row.set("last",now);break;
                    }
                    if(row.has("last")?now-row.time("last")>=TIMEOUT:now-row.time("open")>=LOBBY)
                        shut(root,row,false,"Открытые врата закрылись.","The gate has closed.");
                }
            }
            if(builder>=0){
                Row row=hall(a,builder);
                Transit realm=root.other(1,false);
                if(row!=null&&realm!=null)build(root,realm,builder,row);
                turn=(builder+1)%COUNT;
            }
        }finally{running=false;}
    }
    static boolean safe(Transit w,Point p){
        if(!w.border(p)||!w.ready(p.x,p.z)||!w.at(p).equals("air")||!w.at(p.plus(0,1,0)).equals("air"))return false;
        Point below=p.plus(0,-1,0);
        if(!w.solid(below))return false;
        switch(w.at(below)){
            case "magma_block":case "cactus":case "campfire":case "soul_campfire":return false;
            default:return true;
        }
    }
    static Point beside(Transit w,Point origin){
        for(int i=1;i<=3;i++)for(int x=-i;x<=i;x++)for(int z=-i;z<=i;z++){
            if(Math.max(Math.abs(x),Math.abs(z))!=i)continue;
            Point p=origin.offset(x,z);
            if(safe(w,p))return p;
        }
        return null;
    }
    private static Point respawn(Transit w,Point origin){
        if(safe(w,origin))return origin;
        for(int i=0;i<=7;i++)for(int x=-i;x<=i;x++)for(int z=-i;z<=i;z++){
            if(Math.max(Math.abs(x),Math.abs(z))!=i)continue;
            int y=w.surface(origin.x+x,origin.z+z);
            if(y==Land.UNLOADED)continue;
            Point p=new Point(origin.x+x,y,origin.z+z);
            if(safe(w,p))return p;
        }
        return null;
    }
    static String enter(Pilgrim p,Site s){
        if(!p.eligible()||!(p.world() instanceof Transit)||!Ritual.usable(p,s))return p.tr("Войти можно в режиме выживания.","Only survival players can enter.");
        Transit root=(Transit)p.world();
        int n=s.number("arena")-1;
        Row row=hall(root.archive(),n);
        if(row==null||!row.get("key").equals(s.get("active"))||row.has("closed"))return p.tr("Врата уже закрыты.","The gate has closed.");
        if(!row.has("open")){
            int progress=root.archive().gates.cursor[n]*100/plan().length;
            return p.tr("Постройка арены • ","Building the arena • ")+Math.min(progress,99)+"%";
        }
        Transit w=root.other(1,true);
        if(w==null)return p.tr("Междумирье недоступно.","The Interworld is unavailable.");
        Point c=origin(n);
        if(!ready(w,c)){w.request(c,1);return p.tr("Врата ещё открываются.","The gate is still opening.");}
        Profile d=p.data();
        d.set("passage",row.get("key"));d.set("hall",n+1);d.set("return",s.pos.toString());d.set("leaving",0);
        d.session=null;
        if(!safe(w,pad(c))||!w.cross(p,pad(c),180)){
            clear(d);return p.tr("Не удалось пересечь порог.","Could not cross the threshold.");
        }
        row.set("last",p.now());
        return row.has("battle")?p.tr("Войдите в круг и помогите группе.","Enter the circle to help your group."):p.tr("Знак в центре начинает бой. Врата и сундук находятся у южной стены.","Use the central sign to start. The gate and chest are by the south wall.");
    }
    static void clear(Profile d){
        // Leaving changes the current HUD, not the saved contribution or death grace.
        if(d.has("passage")&&d.get("passage").equals(d.get("encounter")))d.set("encounter","");
        d.set("passage","");d.set("hall",0);d.set("return","");d.set("leaving",0);d.set("lost",0);
    }
    /** Respawn and other mods can move a traveler without using the gate. */
    static void reconcile(Pilgrim p){
        Profile d=p.data();
        if(d.has("passage")&&p.world().dimension()!=1)clear(d);
        if(d.has("encounter")&&p.world().archive().existing("fight."+d.get("encounter"))==null)
            d.set("encounter","");
    }
    static void exit(Pilgrim p){
        Profile d=p.data();
        if(!d.has("leaving")){
            d.set("leaving",Math.max(1,p.now()));d.session=null;
            p.notice(p.tr("Возвращение в обычный мир…","Returning to the Overworld…"));
        }
    }
    private static boolean request(Transit w,Point p,long elapsed){
        if(w.ready(p.x,p.z))return true;
        if(elapsed%10==0)w.request(p,0);
        return false;
    }
    private static void depart(Pilgrim p,Transit w,Profile d){
        long elapsed=Math.max(0,p.now()-d.time("leaving"));
        Point to=null;
        if(d.has("return")&&elapsed<100&&p.y()>=LEVEL-14){
            Point home=Point.parse(d.get("return"));
            if(w.border(home)){
                if(!request(w,home,elapsed))return;
                Site s=w.archive().site(home);
                if(s!=null&&s.id().equals("nameless")&&w.at(home).equals(s.scheme().controller))to=beside(w,home);
            }
        }
        if(to==null){
            Point spawn=w.spawnPoint();
            if(!request(w,spawn,elapsed))return;
            to=respawn(w,spawn);
        }
        if(to!=null&&w.cross(p,to,0)){
            clear(d);
            p.notice(p.tr("Вы вернулись в обычный мир.","You have returned to the Overworld."));
        }else if(elapsed%100==0)p.notice(p.tr("Безопасный выход временно недоступен. Повторяю поиск.","No safe exit yet. Searching again."));
    }
    static void traveler(Pilgrim p){
        if(!(p.world() instanceof Transit)||p.world().dimension()!=1||!p.alive())return;
        Transit w=(Transit)p.world();Profile d=p.data();
        Row room=ticket(p);
        if(room==null){
            if(!d.has("passage")&&(p.creative()||p.observer()))return;
            exit(p);
        }else{
            Point c=origin(d.number("hall")-1);
            if(room.has("closed")&&p.now()-room.time("closed")>=DEPART)exit(p);
            Point here=p.pos();
            if(!inside(c,here)){
                // Do not wait out the rescue cooldown in the void. If a
                // second fall happens that quickly, take the safe exit.
                if(p.now()>=d.time("lost")){
                    if(safe(w,pad(c))&&w.cross(p,pad(c),180))d.set("lost",p.now()+100);
                    else exit(p);
                }else if(here.y<c.y-1)exit(p);
            }
        }
        if(d.has("leaving")){
            Transit home=w.other(0,true);
            if(home!=null)depart(p,home,d);
        }
    }
    static String start(Pilgrim p,Row row){
        if(!p.eligible()||row==null||row.has("closed"))return p.tr("Врата уже закрыты.","The gate has closed.");
        if(row.has("battle"))return p.tr("Испытание уже идёт.","The trial is underway.");
        Transit w=(Transit)p.world();
        Point c=origin(p.data().number("hall")-1);
        if(!p.reach(c)||!w.at(c).equals("rift_heart")||ticket(p)!=row)return Ritual.invalid(p);
        Site s=altar(w.archive(),row);
        if(s==null||!ready(w,c)||w.difficulty()==0||!w.rules().enabled(s.id()))return Ritual.invalid(p);
        Point spawn=Ritual.landing(w,s.rite().kind,c,3,false);
        if(spawn==null)return p.tr("Освободите место вокруг знака и попробуйте снова.",
                                   "Make room around the central sign and try again.");
        UUID token=UUID.fromString(row.get("key"));
        row.set("battle",Math.max(1,w.now()));
        Realm.Arrival created=null;
        boolean committed=false;
        try{
            created=w.summon(s,spawn,token,p);
            if(created==null)return p.tr("Появление заблокировано. Подношение возвращено.","Spawn blocked. Your offering has been returned.");
            Encounter fight=Encounter.open(w,s,c,token);
            fight.bind(created.uid());
            for(Pilgrim ally:w.players())if(belongs(ally,row.get("key")))fight.join(ally);
            committed=true;return p.tr("Пять венцов • Безымянный","Five crowns • Nameless");
        }finally{
            if(!committed){
                if(created!=null)created.cancel();
                invalid(w.other(0,true),row);
            }
        }
    }
    static boolean interact(Pilgrim p,Point pos,String id){
        if(!p.alive()||p.observer()||p.distance(pos)>36)return false;
        Row r=ticket(p);
        if(id.equals("rift_gate")){exit(p);return true;}
        if(r==null)return false;
        Point c=origin(p.data().number("hall")-1);
        if(id.equals(PYLON)){Finale.use(p,r,pos);return true;}
        if(pos.equals(cache(c))&&id.equals("return_cache")){
            Journal.open(p,"recovery:0",pos);return true;
        }
        if(pos.equals(c)&&id.equals("rift_heart")){
            if(!r.has("battle"))p.notice(start(p,r));
            return true;
        }
        return false;
    }
}
