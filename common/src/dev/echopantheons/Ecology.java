package dev.echopantheons;

import dev.echopantheons.Archive.*;
import dev.echopantheons.Roster.Kind;
import java.util.*;
import static java.lang.Math.*;

/** Each resident has a single numbered room. A ticket prevents two copies of
 * a chunk, or two nearby player scans, from duplicating that resident. */
public final class Ecology {
    static final int RAIDER=2, ROOMS=8;
    private static final String[] ROOM=new String[ROOMS],UNTIL=new String[ROOMS],VISIT=new String[ROOMS];
    private static final List<List<String>> HOSTILES=new ArrayList<>();
    private final Deque<Point> queue=new ArrayDeque<>();
    private final Set<Point> queued=new HashSet<>();
    private static final int CENSUS=32, BACKLOG=256, TRAIL_CHECKS=4;
    private static final class Visit {
        long first,last;
        Visit(long now){first=last=now;}
    }
    private final Map<Point,Visit> loaded=new HashMap<>();
    private final Deque<Point> trails=new ArrayDeque<>();
    private int playerCursor,censusCursor,resumeAt;
    private UUID resumePlayer;
    void reset(){
        queue.clear();queued.clear();loaded.clear();trails.clear();
        playerCursor=censusCursor=resumeAt=0;resumePlayer=null;
    }
    static{
        for(int i=0;i<5;i++)HOSTILES.add(new ArrayList<>());
        for(int i=0;i<ROOMS;i++){ROOM[i]="room."+i;UNTIL[i]="reopen."+i;VISIT[i]="last."+i;}
        for(Kind k:Roster.ALL.values())if(k.rank.equals("mob")&&k.temper.equals("hostile"))
            HOSTILES.get(k.group).add(k.id);
    }
    private static boolean present(Site s,int slot){return s.has(ROOM[slot]);}
    static boolean occupied(Realm w,Point p,int room,String tag){
        if(p==null||room<0||room>=ROOMS||tag.isEmpty())return false;
        Site s=w.archive().site(p);
        return s!=null&&s.get(ROOM[room]).equals(tag);
    }
    static boolean checkIn(Realm w,Life life){
        if(life.home==null)return true;
        if(w.dimension()!=0||!occupied(w,life.home,life.room,life.ticket))return false;
        Site s=w.archive().site(life.home);
        if(w.now()-s.time(VISIT[life.room])>=200)s.set(VISIT[life.room],w.now());
        if(s.has("house")&&w.loaded(s.pos)&&!w.at(s.pos).equals("slavic_marker")){
            w.archive().forget(s.pos);return false;
        }
        return true;
    }
    static void release(Realm w,Life life){
        if(life.home==null||!occupied(w,life.home,life.room,life.ticket))return;
        Site s=w.archive().site(life.home);
        clear(s,life.room,w.now()+24000);
        if(life.room>=RAIDER)s.set("cleared",w.now()+24000);
    }
    private static void clear(Site s,int room,long time){
        s.set(ROOM[room],"");s.set(UNTIL[room],time);s.set(VISIT[room],0);
    }
    static int hostiles(Site s){
        int count=0;
        for(int n=RAIDER;n<ROOMS;n++)if(present(s,n))count++;
        return count;
    }
    private static boolean space(Land w,Point q){
        return w.loaded(q)&&w.solid(q.plus(0,-1,0))&&w.at(q).equals("air")&&w.at(q.plus(0,1,0)).equals("air");
    }
    private static boolean spawn(Land w,Site s,int room,String id,Point at){
        if(!w.rules().enabled(id)||present(s,room)||w.now()<s.time(UNTIL[room])||!space(w,at))return false;
        String ticket=UUID.randomUUID().toString();
        s.set(ROOM[room],ticket);s.set(VISIT[room],w.now());
        boolean accepted=false;
        try{
            accepted=w.resident(s.pos,room,ticket,id,at);
            if(accepted)return true;
        }finally{
            if(!accepted&&s.get(ROOM[room]).equals(ticket))clear(s,room,0);
        }
        return false;
    }
    public static String invite(Pilgrim p,Point q){
        if(!(p.world() instanceof Land)||!p.reach(q)||p.world().dimension()!=0)return Ritual.invalid(p);
        Land w=(Land)p.world();
        if(!p.hand().equals("home_token")||!w.at(q).equals("slavic_marker")||Ritual.associated(w,q)!=null)
            return p.tr("Для дома нужен отдельный дубовый идол.","Place a separate Oak Idol for your home.");
        if(w.archive().site(q)!=null)return p.tr("Здесь уже есть хранитель.","This home already has a guardian.");
        for(Site other:w.archive().near(q,32))if(other.has("house"))return p.tr("Поблизости уже живёт домовой.","A Domovoy already lives nearby.");
        Point safe=null;
        for(int d=1;d<=3&&safe==null;d++)for(int[] a:Blueprint.CARDINAL){
            Point to=q.offset(a[0]*d,a[1]*d);
            if(space(w,to)&&p.allowed(to)&&p.distance(to)>1.1){safe=to;break;}
        }
        if(safe==null)return p.tr("Дайте домовому свободное место рядом со знаком.","Make room for the Domovoy beside the sign.");
        Site site=w.archive().register(q);
        site.flag("house",true);site.set("school",2);site.set("guide","domovoy");
        site.set("home",safe.toString());site.set("owner",p.id().toString());
        if(!spawn(w,site,0,"domovoy",safe)||!p.consume("home_token")){
            w.archive().forget(q);return p.tr("Домовой пока не смог прийти.","The Domovoy could not arrive.");
        }
        return p.tr("Домовой поселился у вашего знака.","The Domovoy moved in by your sign.");
    }
    /** Optional wandering parties. Never convert a player's build into a
     * permanent camp, never retain a transient anchor in the next save. */
    private void retireTrails(Land w,List<Pilgrim> players){
        // A traveler can stay at the oldest camp indefinitely. Keep checking
        // later camps without despawning anything next to a player.
        int n=min(TRAIL_CHECKS,trails.size());
        for(int i=0;i<n;i++){
            Point p=trails.removeFirst();
            Site s=w.archive().site(p);
            if(s==null||!s.has("trail"))continue;
            if(w.now()<s.time("trail")||close(players,p,48))trails.addLast(p);
            else w.archive().forget(p);
        }
    }
    private void scout(Land w,List<Pilgrim> players){
        if(!w.rules().wandering||w.difficulty()==0||!w.wildlife()||players.isEmpty()||trails.size()>=64)return;
        Pilgrim player=players.get(Math.floorMod(playerCursor++,players.size()));
        if(!player.eligible())return;
        Random r=new Random(w.seed()^player.id().getLeastSignificantBits()^w.now());
        double angle=r.nextDouble()*2*PI;
        int x=(int)floor(player.x()+cos(angle)*54),z=(int)floor(player.z()+sin(angle)*54);
        if(!w.ready(x,z))return;
        int top=w.surface(x,z);
        if(top<w.bottom()+1||top>=w.ceiling()-2)return;
        Point q=new Point(x,top,z);
        if(w.light(q)>7||!space(w,q)||close(players,q,32)||!w.archive().near(q,92).isEmpty())return;
        String ground=w.at(q.plus(0,-1,0));
        if(!ground.equals("grass_block")&&!ground.equals("sand")&&!ground.equals("gravel")&&!ground.equals("podzol")
            &&!ground.equals("stone")&&!ground.equals("snow_block"))return;
        int possible=Regions.climates(w.climate(q));
        if(possible==0)return;
        for(int i=0,offset=r.nextInt(5);i<5;i++){
            int group=(offset+i)%5;
            if((possible&(1<<group))==0||HOSTILES.get(group).stream().noneMatch(w.rules()::enabled))continue;
            Site site=w.archive().register(q);
            site.set("trail",w.now()+6000);site.set("school",group+1);trails.addLast(q);
            return;
        }
    }
    /** Rotate through a bounded number of neighborhoods per second, then
     * at most two sites and one new hostile per site per tick. */
    public void tick(Land w){
        if(w.dimension()!=0)return;
        long now=w.now();
        w.archive().watch.tick(w,now);
        List<Pilgrim> players=null;
        if(now%20==0){
            players=w.players();
            retireTrails(w,players);
            if(players.isEmpty()){queue.clear();queued.clear();loaded.clear();censusCursor=0;resumePlayer=null;return;}
            if(now%200==0)scout(w,players);
            int n=min(CENSUS,players.size());
            for(int i=0;i<n&&queue.size()<BACKLOG;i++){
                if(censusCursor>=players.size())censusCursor=0;
                Pilgrim player=players.get(censusCursor++);
                int start=player.id().equals(resumePlayer)?resumeAt:0;
                resumePlayer=null;
                if(player.observer())continue;
                List<Site> nearby=w.archive().near(player.pos(),128);
                for(int j=start;j<nearby.size();j++){
                    Site s=nearby.get(j);
                    if(!s.found()&&!s.has("house")&&!s.has("trail"))continue;
                    if(!w.loaded(s.pos))continue;
                    if(queued.add(s.pos))queue.add(s.pos);
                    // Resume inside this neighborhood too. A fixed-size group
                    // must not lose its last few camps every time we wrap.
                    if(queue.size()>=BACKLOG){
                        if(j+1<nearby.size()){resumePlayer=player.id();resumeAt=j+1;censusCursor--;}
                        break;
                    }
                }
            }
            if(now%200==0)loaded.values().removeIf(v->now-v.last>600);
        }
        for(int i=0;i<2&&!queue.isEmpty();i++){
            Point p=queue.removeFirst();queued.remove(p);
            Site site=w.archive().site(p);
            if(site==null||!w.loaded(p)||site.active()){loaded.remove(p);continue;}
            Visit visit=loaded.computeIfAbsent(p,q->new Visit(now));
            if(now-visit.last>600)visit.first=now;
            visit.last=now;
            // The district cap counts players within 128 of a candidate.
            // A candidate can be 24 blocks from the anchor. Reuse this tick's
            // census when available, otherwise ask only for that neighbourhood.
            populate(w,site,players!=null?players:w.nearby(p.x+.5,p.z+.5,152),visit.first);
        }
    }
    private static boolean close(List<Pilgrim> players,Point location,double radius){
        for(Pilgrim p:players)if(!p.observer()&&p.alive()&&p.distance(location)<radius*radius)return true;
        return false;
    }
    private static boolean capped(Land w,Site site,List<Pilgrim> players,Point candidate){
        for(Pilgrim p:players)if(!p.observer()&&p.distance(candidate)<=128*128){
            int seen=0;
            for(Site other:w.archive().near(p.pos(),152)){
                if(other.number("school")==site.number("school")&&w.loaded(other.pos))seen+=hostiles(other);
                if(seen>=24)return true;
            }
        }
        return false;
    }
    private static Point around(Land w,Point start,int n){
        if(n==0)return start;
        int[] d=Blueprint.CARDINAL[(n-1)%4];
        int offset=1+(n-1)/4;
        return start.offset(d[0]*offset,d[1]*offset);
    }
    private static void populate(Land w,Site s,List<Pilgrim> players,long first){
        long now=w.now();
        int group=s.number("school")-1;
        if(group<0||group>4)return;
        if(s.has("house")&&!w.at(s.pos).equals("slavic_marker")){
            w.archive().forget(s.pos);return;
        }
        if(!s.has("house")&&!w.wildlife())return;
        // A missing entity only vacates a slot after a full day and a loaded
        // grace interval. Normal unload/reload does not respawn the vendor.
        for(int i=0;i<ROOMS;i++)if(present(s,i)&&now-s.time(VISIT[i])>24000&&now-first>600)
            clear(s,i,now);
        int day=w.day();
        boolean night=day>=13000&&day<=23000;
        boolean house=s.has("house"),camp=s.has("camp");
        if(s.has("guide")&&!present(s,0)&&now>=s.time(UNTIL[0])){
            String guide=s.get("guide");
            if(house||guide.equals("dvergr_smith")||guide.equals("domovoy")||night==guide.equals("sacred_owl")){
                Point home=s.has("home")?Point.parse(s.get("home")):s.pos;
                for(int c=0;c<9;c++)if(spawn(w,s,0,guide,around(w,home,c)))break;
            }
        }
        if(house)return;
        if(!s.has("trail")&&!night&&!present(s,1)&&now>=s.time(UNTIL[1])){
            String id=group==1?"forest_lesser":group==3&&(s.number("camp")==2||s.id().equals("sobek"))?
                "nile_crocodile":group==2&&s.id().equals("kappa_elder")?"kappa_scout":"";
            if(!id.isEmpty()){
                Point start=s.pos.offset(camp?-3:4,camp?1:3);
                for(int a=0;a<6;a++)if(spawn(w,s,1,id,around(w,start,a)))break;
            }
        }
        if(!camp&&!(s.named()&&s.rite().mini())&&!s.has("trail"))return;
        if(w.difficulty()==0||now<s.time("cleared")||!close(players,s.pos,128)
            ||s.has("cleared")&&close(players,s.pos,48))return;
        int count=hostiles(s);
        if(count>=ROOMS-RAIDER||count>=4&&s.has("trail"))return;
        Random rand=new Random(w.seed()+s.pos.hashCode()*311L+now/20);
        for(int room=RAIDER;room<ROOMS;room++){
            if(present(s,room)||s.time(UNTIL[room])>now)continue;
            List<String> roster=HOSTILES.get(group);
            int index=Math.floorMod(s.pos.hashCode()+room-RAIDER,roster.size());
            String id=roster.get(index);
            if(!w.rules().enabled(id))continue;
            for(int i=0;i<9;i++){
                double angle=rand.nextDouble()*2*PI;
                int r=3+rand.nextInt(21);
                int x=s.pos.x+(int)round(cos(angle)*r),z=s.pos.z+(int)round(sin(angle)*r);
                if(!w.ready(x,z))continue;
                int top=w.surface(x,z);
                int y=top>=s.pos.y-3&&top<=s.pos.y+2?top:s.pos.y;
                Point q=new Point(x,y,z);
                if(q.distanceSq(s.pos)>576||!space(w,q)||close(players,q,24)||w.light(q)>7)continue;
                if(capped(w,s,players,q))return;
                if(spawn(w,s,room,id,q))return;
            }
            return;
        }
    }
}
