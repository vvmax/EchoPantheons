package dev.echopantheons;

import dev.echopantheons.Archive.*;
import java.util.*;

/** One persistent receipt for one battle, independent from clients and chunk lifetimes. */
public final class Encounter {
    public enum State { READY, PREPARING, RETURN, CLOSED }
    public static final int WARMUP=100, ABANDON=1200, DEATH_GRACE=2400;
    public final String token;
    public final Point center;
    public final Site altar;
    public final Roster.Kind kind;
    public final Row record;
    private final Archive archive;
    private final Map<UUID,Credit> team=new LinkedHashMap<>();
    private int warmup,absence,scan;
    private boolean ended;
    private final double solo;

    private static String key(String token){return "fight."+token;}
    public static Encounter open(Realm world,Site altar,Point center,UUID token){
        if(!token.toString().equals(altar.get("active")))throw new IllegalStateException("Reservation lost");
        Row row=world.archive().global(key(token.toString()));
        row.set("center",center.toString());row.set("site",altar.pos.toString());
        row.set("warm",WARMUP);row.set("born",world.now());
        Roster.Kind kind=altar.rite().kind;
        row.set("solo",Math.round(kind.hp*world.rules().health(kind,world.difficulty())*1000));
        row.set("dim",world.dimension());
        if(world.dimension()==0)world.archive().watch.add(altar);
        altar.encounter=new Encounter(world,altar,token.toString(),row);
        return altar.encounter;
    }
    public static Encounter resume(Realm world,String token){
        if(token==null||token.isEmpty())return null;
        Row row=world.archive().existing(key(token));
        if(row==null||!row.has("site")||world.dimension()!=row.number("dim"))return null;
        Site altar=world.archive().site(Point.parse(row.get("site")));
        if(altar==null||!altar.named()||!token.equals(altar.get("active")))return null;
        // The entity, party menu, companion AI and item callbacks need the
        // same roster, not several snapshots reconstructed at different times.
        Encounter active=altar.encounter;
        if(active!=null&&active.record==row&&active.token.equals(token))return active.living()?active:null;
        altar.encounter=new Encounter(world,altar,token,row);
        return altar.encounter;
    }
    private Encounter(Realm w,Site s,String id,Row row){
        archive=w.archive();token=id;altar=s;record=row;
        kind=s.rite().kind;center=Point.parse(row.get("center"));solo=row.time("solo")/1000.;
        warmup=row.number("warm");absence=row.number("idle");
        for(int i=0;i<row.number("count");i++){
            UUID uuid=UUID.fromString(row.get("uuid"+i));
            team.put(uuid,new Credit(i));
        }
    }
    /** Existing worlds without a bound actor acquire it on the first living tick. */
    boolean bind(String uid){
        if(!living()||uid==null||uid.isEmpty())return false;
        if(!record.has("actor"))record.set("actor",uid);
        return record.get("actor").equals(uid);
    }
    public boolean living(){return !ended&&altar.encounter==this&&token.equals(altar.get("active"))&&archive.site(altar.pos)==altar;}
    public boolean preparing(){return warmup>0;}
    public int group(){return Math.max(1,Math.min(8,record.number("count")));}
    public double health(){return solo*(1+(group()-1)*(kind.rank.equals("mini")?.35:.5));}
    public double ratio(float nativeMaximum){return nativeMaximum/health();}
    static final int MAX_OUTDOOR_RADIUS=28;
    static int radius(Site site){
        return site.id().equals("loki")?16:site.id().equals("thor")?MAX_OUTDOOR_RADIUS:
            site.rite().finale()?30:site.rite().size/2+8;
    }
    public int radius(){return radius(altar);}
    public boolean involved(Pilgrim p){
        int r=radius();
        return p.distance(center)<=r*r&&p.eligible()&&p.world().dimension()==record.number("dim")
            &&p.world().archive()==archive&&(p.world().dimension()!=1||Passages.belongs(p,token))
            &&Ritual.sworn(p,altar);
    }
    public boolean accepts(UUID player){return team.containsKey(player);}
    boolean inside(double x,double y,double z){
        int r=radius();
        return center.distanceSq(x,y,z)<=r*r;
    }
    boolean target(UUID player,double x,double y,double z){
        return accepts(player)&&inside(x,y,z)&&living();
    }
    public boolean furious(long now){return record.time("oath.end")>now;}
    public static boolean breach(Pilgrim p,int oath){
        if(!p.eligible()||!p.data().has("encounter"))return false;
        Encounter e=forPlayer(p);
        if(e==null||e.preparing()||!e.kind.id.equals("tyr")||!e.accepts(p.id())||!e.involved(p)
                ||e.altar.number("oath")!=oath)return false;
        // A volley or a lingering potion counts once. The timer never stacks.
        if(e.furious(p.now()))return false;
        e.record.set("oath.end",p.now()+120);
        for(Pilgrim other:p.world().players())if(e.accepts(other.id()))
            other.notice(other.tr("§cКлятва нарушена • Тюр наносит на 20% больше урона 6 с.","§cOath broken • Tyr deals 20% more damage for 6s."));
        return true;
    }
    public String warning(long now){return warning(now,Language.RU);}
    private String warning(long now,Language lang){
        if(kind.id.equals("sekhmet"))return lang.tr(" • ярость "," • fury ")+record.number("fury")+" / 100";
        if(!altar.has("oath"))return "";
        return " • "+lang.oath(altar.number("oath")-1)+
            (furious(now)?" • ⚔ +20% "+((record.time("oath.end")-now+19)/20)+lang.tr(" с","s"):"");
    }
    int openingTick(){return WARMUP-warmup;}
    int countdown(){return (warmup+19)/20;}
    int people(){return Math.min(127,team.size());}
    String summary(Language lang){
        return (warmup>0?lang.tr("Сбор ","Gathering ")+countdown()+lang.tr(" с • ","s • "):"")+
            team.size()+lang.tr(" уч. • ",team.size()==1?" player • ":" players • ")+Math.round(health())+" HP"+warning(record.time("beat"),lang);
    }

    /** All counters use fixed fractions of one HP. Contributions stay server authoritative. */
    private final class Credit {
        private final String prefix;
        Credit(int i){prefix="m"+i+".";}
        long value(String name){return record.time(prefix+name);}
        void add(String name,long n){if(n>0)record.add(prefix+name,n);}
        void set(String name,long value){record.set(prefix+name,value);}
        boolean earned(){
            return value("hit")>=Math.round(kind.hp*10.)||value("object")>0||value("adds")>=2||
                value("heal")>=8000||value("shield")>=10000;
        }
    }
    public boolean join(Pilgrim player){return join(player,null);}
    // A single scan can admit several people. All of them should see
    // the same roster size and maximum HP, regardless of iteration order.
    boolean gather(List<Pilgrim> group){
        boolean found=false;
        List<Pilgrim> arrivals=null;
        for(Pilgrim p:group){
            if(!team.containsKey(p.id())&&arrivals==null)arrivals=new ArrayList<>(4);
            if(join(p,arrivals))found=true;
        }
        if(arrivals!=null)for(Pilgrim p:arrivals)welcome(p);
        return found;
    }
    private void welcome(Pilgrim player){
        if(warmup>0)Chime.START.send(player);
        Language lang=player.lang();
        player.notice("§6"+lang.mob(kind)+" §7• §f"+summary(lang));
    }
    private boolean join(Pilgrim player,List<Pilgrim> arrivals){
        if(!living()||!involved(player))return false;
        UUID id=player.id();
        if(!team.containsKey(id)){
            if(record.has("fading"))return false;
            int index=record.number("count");
            record.set("uuid"+index,id.toString());record.add("count",1);
            team.put(id,new Credit(index));
            player.data().meet(kind.id);
            if(arrivals==null)welcome(player);
            else arrivals.add(player);
        }
        player.data().set("encounter",token);
        player.data().fight(player.now());
        return true;
    }
    public void damage(UUID who,double actual){
        Credit c=team.get(who);
        if(c!=null&&actual>0&&Double.isFinite(actual))c.add("hit",Math.round(1000*actual));
    }
    public void helper(UUID who){Credit c=team.get(who);if(c!=null)c.add("adds",1);}
    public void objective(UUID who){Credit c=team.get(who);if(c!=null)c.add("object",1);}
    public void block(UUID who,double n){Credit c=team.get(who);if(c!=null&&Double.isFinite(n))c.add("shield",Math.round(n*1000));}
    public void heal(UUID who,UUID recipient,double actual){
        Credit c=team.get(who);
        if(c!=null&&Double.isFinite(actual)&&!who.equals(recipient)&&team.containsKey(recipient))c.add("heal",Math.round(actual*1000));
    }
    boolean qualified(UUID who){
        Credit c=team.get(who);
        return c!=null&&c.earned();
    }
    private static String hp(long thousandths,Language lang){
        long whole=thousandths/1000;
        int cents=(int)(thousandths/10%100);
        if(cents==0)return Long.toString(whole);
        return whole+lang.tr(",",".")+cents/10+(cents%10==0?"":Integer.toString(cents%10));
    }
    String progress(UUID who,Language lang){
        Credit c=team.get(who);
        if(c==null)return lang.tr("Войдите на арену.","Enter the arena.");
        if(c.earned())return lang.tr("Вклад засчитан. Оставайтесь рядом до победы.","Contribution met. Stay nearby until victory.");
        return lang.tr("Урон ","Damage ")+hp(c.value("hit"),lang)+"/"+hp(kind.hp*10L,lang)+
            lang.tr(" HP\nЗадачи "," HP\nObjectives ")+c.value("object")+"/1"+
            lang.tr(" • Помощники "," • Minions ")+c.value("adds")+"/2"+
            lang.tr("\nЛечение ","\nHealing ")+hp(c.value("heal"),lang)+"/8 HP"+
            lang.tr(" • Щит "," • Shield ")+hp(c.value("shield"),lang)+"/10 HP";
    }
    public void death(Pilgrim player){
        Credit c=team.get(player.id());
        if(c!=null&&!player.creative()&&!player.observer()&&player.world().archive()==archive&&
           player.world().dimension()==record.number("dim")&&player.distance(center)<=4096)
            c.set("grace",player.now()+DEATH_GRACE);
    }
    public static Encounter forPlayer(Pilgrim p){
        return resume(p.world(),p.data().get("encounter"));
    }
    public static void onDeath(Pilgrim player){
        Encounter fight=forPlayer(player);
        if(fight!=null)fight.death(player);
    }
    public void persist(){
        record.set("warm",warmup);record.set("idle",absence);
    }
    public State step(Realm w,double x,double y,double z){
        if(!living())return State.CLOSED;
        if(w.difficulty()==0||!w.rules().enabled(kind.id)){
            finish(w,false);return State.CLOSED;
        }
        // Two participant scans per second, irrespective of how many clients track the entity.
        if(scan--<=0){
            scan=9;
            boolean found=gather(w.nearby(center.x+.5,center.z+.5,radius()));
            absence=found?0:absence+10;
            if(absence>=ABANDON){finish(w,false);return State.CLOSED;}
            record.set("beat",w.now());record.set("location",point(x,y,z).toString());
            persist();
        }
        if(warmup>0){warmup--;if(warmup==0)persist();return State.PREPARING;}
        return inside(x,y,z)?State.READY:State.RETURN;
    }
    private static Point point(double x,double y,double z){
        return new Point((int)Math.floor(x),(int)Math.floor(y),(int)Math.floor(z));
    }
    /** A hall can time out while its dimension or the entire party is offline.
     * Drop only references to that exact battle. Never touch a newer party. */
    static void discard(Archive archive,String token){
        Row record=archive.existing(key(token));
        if(record==null)return;
        for(int i=0,n=record.number("count");i<n;i++){
            Profile player=archive.profile(UUID.fromString(record.get("uuid"+i)));
            if(token.equals(player.get("encounter")))player.set("encounter","");
        }
        archive.remove(key(token));
    }
    public boolean finish(Realm w,boolean victory){
        if(!living())return false;
        ended=true;
        boolean won=victory&&w.difficulty()>0&&w.rules().enabled(kind.id);
        // Consume entitlement before any inventory callbacks, including callbacks from other mods.
        if(altar.rite().finale())Passages.ended(w,altar);
        altar.finish(w.now(),won);
        if(w.dimension()==0)Ritual.reset(w,altar,true);
        Map<UUID,Pilgrim> present=new HashMap<>();
        for(Pilgrim p:w.players())if(accepts(p.id()))present.put(p.id(),p);
        int winners=0;
        for(Map.Entry<UUID,Credit> entry:team.entrySet()){
            UUID id=entry.getKey();
            Credit credit=entry.getValue();
            Profile profile=archive.profile(id);
            if(profile.get("encounter").equals(token))profile.set("encounter","");
            Pilgrim p=present.get(id);
            if(!won){
                if(p!=null)Chime.DISMISS.send(p);
                if(p!=null)p.notice(p.tr("§7Испытание завершено без награды. Повтор через минуту.","§7Trial ended without rewards. Try again in one minute."));
                continue;
            }
            boolean nearby=p!=null&&p.eligible()&&p.distance(center)<=4096;
            long grace=credit.value("grace");
            if(!credit.earned()||!nearby&&(grace==0||grace<w.now()))continue;
            if(p!=null&&(p.creative()||p.observer()))continue;
            profile.win(kind.id);
            if(kind.group<5&&kind.chief){
                profile.flag("rift",true);
                boolean all=true;
                for(String chief:Content.CHIEFS)all&=profile.defeated(chief);
                if(all)profile.discover("nameless");
            }
            boolean firstCrown=kind.id.equals("nameless")&&!profile.has("heavens");
            if(firstCrown)profile.flag("heavens",true);
            Map<String,Integer> rewards=altar.rite().rewards;
            rewards.forEach(profile::owe);
            if(nearby){
                boolean pending=false;
                for(String name:rewards.keySet()){
                    profile.claim(p,name);
                    pending|=profile.pending(name)>0;
                }
                Chime.WIN.send(p);
                p.notice(p.tr("§6Победа • ","§6Victory • ")+p.lang().mob(kind)+" §f"+p.lang().describe(rewards)
                    +(pending?p.tr("§7. Остаток доступен в Летописи.","§7. Collect the rest in the Chronicle."): "."));
                if(firstCrown)p.notice(p.tr("§e"+Honors.NAME+" §f• J → Награды → Галерея побед","§eCrown of Five Skies §f• J → Rewards → Hall of victories"));
            }
            winners++;
        }
        archive.remove(key(token));
        return winners>0;
    }
}
