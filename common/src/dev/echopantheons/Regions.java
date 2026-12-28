package dev.echopantheons;

import java.util.*;
import static java.lang.Math.*;
import dev.echopantheons.Archive.*;
import dev.echopantheons.Content.Rite;

/** One slot in each quadrant. The 14-chunk minimum between adjacent slots
 * holds even across a negative region boundary. No biome sampling loads terrain. */
public final class Regions {
    private Regions(){}
    public static final int SCALE=512;
    static final class Slot {
        final int x,z,kind,ax,az;
        final long seed;
        final String key,area;
        final boolean enabled;
        Slot(long world,int ax,int az,int quadrant,int percent){
            this(world,ax,az,quadrant,percent,false,new Random(0));
        }
        // Invert the quadrant rotation when following one particular kind.
        // Consume the same random draws in exactly the generator's order.
        private Slot(long world,int ax,int az,int index,int percent,boolean byKind,Random rng){
            this.ax=ax;this.az=az;
            rng.setSeed((world+341873128712L*ax)^(132897987541L*az));
            int rotate=rng.nextInt(4);
            int quadrant=byKind?(index-rotate)&3:index;
            kind=(quadrant+rotate)&3;
            seed=rng.nextLong()+5717L*quadrant;
            rng.setSeed(seed);
            x=SCALE*ax+16*(7+16*(quadrant&1)+rng.nextInt(3))+8;
            z=SCALE*az+16*(7+16*(quadrant>>1)+rng.nextInt(3))+8;
            enabled=rng.nextInt(100)<percent;
            area="district."+ax+"."+az;key=area+"."+kind;
        }
        Point pos(int height){return new Point(x,height,z);}
        int bit(int cx,int cz){
            int dx=cx-(x>>4),dz=cz-(z>>4);
            return abs(dx)<=1&&abs(dz)<=1?1<<(4+dx+dz*3):0;
        }
    }
    static int climates(String raw){
        String biome=raw.toLowerCase(Locale.ROOT).replace(' ','_');
        if(any(biome,"desert","badlands","mesa","savanna"))return 8;
        if(any(biome,"frozen","taiga","snow","ice","cold","peaks","windswept","grove","tundra","extreme_hills"))return 1;
        if(any(biome,"cherry","bamboo","jungle","mushroom"))return 4;
        if(any(biome,"swamp","birch","dark_forest","roofed"))return 2;
        if(any(biome,"river","beach","shore","coast"))return 2|4|8|16;
        if(any(biome,"plains","meadow","plateau","hills","mountain"))return 2|4|16;
        if(any(biome,"forest","woods","valley"))return 2|4;
        return 0;
    }
    private static boolean any(String biome,String... hints){
        for(String id:hints)if(biome.contains(id))return true;
        return false;
    }
    static int chooseSchool(Land w,Slot slot,String biome){
        return school(w,slot,climates(biome));
    }
    private static int school(Land w,Slot slot,int possible){
        Row area=w.archive().existing(slot.area);
        if(area!=null&&area.has("school")){
            int group=area.number("school")-1;
            return w.rules().school(group)&&(possible&(1<<group))!=0?group:-1;
        }
        return pickSchool(w,slot,possible);
    }
    // A cliff, ocean or occupied lot must not lock all of the other
    // quadrants to a school. Reserve only after the entire survey passes.
    static boolean reserve(Land w,Slot slot,int group){
        Row area=w.archive().global(slot.area);
        if(!area.has("school"))area.set("school",group+1);
        return area.number("school")==group+1;
    }
    static int pickSchool(Land w,Slot slot,int possible){
        List<Integer> list=new ArrayList<>(5);
        for(int i=0;i<5;i++)if((possible&(1<<i))!=0){
            for(Rite r:Content.RITES.values())if(r.kind.group==i&&w.rules().enabled(r.kind.id)){
                list.add(i);break;
            }
        }
        if(list.isEmpty())return -1;
        return list.get(new Random(w.seed()^(slot.ax*317513L+slot.az*84271L)).nextInt(list.size()));
    }
    static boolean wet(Rite r){return r.layout=='W'||r.has("water")||r.has("pool");}
    static String choose(Land w,Slot slot,int school,boolean waterfront){
        if(school<0||school>=Content.SCHOOL.length||!w.rules().school(school))return "";
        if(slot.kind>=2)return Monument.camp(school,slot.kind-2);
        List<String> list=new ArrayList<>();
        for(Rite rite:Content.RITES.values()){
            if(rite.kind.group!=school||rite.mini()!=(slot.kind==1)||!w.rules().enabled(rite.kind.id))continue;
            if(waterfront||!wet(rite))list.add(rite.kind.id);
        }
        if(list.isEmpty())return "";
        return list.get(new Random(slot.seed^228799L).nextInt(list.size()));
    }
    public static void chunk(Land w,int cx,int cz,boolean generated){
        int percent=w.rules().frequency;
        if(percent==0||w.dimension()!=0)return;
        // Only 9 cells of each 16×16 quadrant can be needed by a blueprint.
        if((cx&15)<6||(cx&15)>10||(cz&15)<6||(cz&15)>10)return;
        Slot slot=new Slot(w.seed(),cx>>5,cz>>5,(cx>>4&1)+2*(cz>>4&1),percent);
        int bit=slot.bit(cx,cz);
        if(bit==0||!slot.enabled)return;
        Archive ledger=w.archive();
        Row r=generated?ledger.global(slot.key):ledger.existing(slot.key);
        if(r==null||r.has("done"))return;
        if(generated)r.set("mask",r.number("mask")|bit);
        // All nine cells must have first generated with this mod installed.
        if(r.number("mask")==511)ledger.builds.queue(slot);
    }

    /** Heading to a saved site, then an unexplored candidate. This is a grid
     * lookup over at most 17×17 regions, without server chunk requests. */
    public static final class Bearing {
        public final Point pos;
        // Stable token so a saved marker still reads correctly after switching language.
        public final String title;
        public final boolean certain;
        final String lot;
        Bearing(Point p,String name,boolean confirmed){this(p,name,confirmed,"");}
        Bearing(Point p,String name,boolean confirmed,String lot){
            pos=p;title=name;certain=confirmed;this.lot=lot;
        }
        int region(){
            int i=title.length()-1;
            if(i<=0||title.charAt(i)<'0'||title.charAt(i)>'4')return -1;
            String base=title.substring(0,i);
            return base.equals("known")||base.equals("estimated")?title.charAt(i)-'0':-1;
        }
        String label(Language lang){
            Roster.Kind k=Roster.ALL.get(title);
            if(k!=null)return lang.mob(k);
            Camp camp=Camp.find(title);
            if(camp!=null)return camp.title(lang);
            if(title.startsWith("road")&&title.length()==5){
                int slot=title.charAt(4)-'0';
                if(slot>=0&&slot<Waystones.CAPACITY)return lang.tr("Путевой знак №","Waystone #")+(slot+1);
            }
            int i=title.length()-1;
            if(i>0&&title.charAt(i)>='0'&&title.charAt(i)<='4'){
                String region=lang.region(title.charAt(i)-'0');
                switch(title.substring(0,i)){
                    case "camp":return lang.tr("Лагерь • ","Camp • ")+region;
                    case "known":return lang.tr("След • ","Trace • ")+region;
                    case "estimated":return lang.tr("Возможное место • ","Possible site • ")+region;
                    default:break;
                }
            }
            return lang.tr("Место на карте","Map marker");
        }
        public String describe(Point start,Language lang){
            int dx=pos.x-start.x,dz=pos.z-start.z;
            double distance=hypot(dx,dz);
            int i=(int)floor(atan2(dx,-dz)*4/PI+.5)&7;
            String compass;
            if((i&1)==0)compass=lang.dir(i/2);
            else compass=lang.dir(i==1||i==7?0:2)+lang.dir(i<=3?1:3);
            return label(lang)+" • "+(distance<6?lang.tr("здесь","here"):compass+" "+round(distance)+lang.tr(" м"," m"))+
                (certain?"\n"+pos.label():lang.tr("\nРайон поиска, X ","\nSearch area, X ")+pos.x+"  Z "+pos.z);
        }
    }
    /** All players share this per-save probe budget. Cache the biome mask,
     * not the district's school. Another site can reserve the district later. */
    static final class Survey {
        static final int LIMIT=8;
        private final LinkedHashMap<String,Integer> guesses=new LinkedHashMap<>();
        private final LinkedHashSet<Search> waiting=new LinkedHashSet<>();
        long tick=-1;
        int probes;
        private int reserved;
        void reset(){guesses.clear();waiting.clear();tick=-1;probes=reserved=0;}
        private void begin(long now){
            if(now==tick)return;
            tick=now;probes=reserved=0;
            // Allocate the next slice in queue order. Tick order is usually
            // stable, so "first player gets all 8" can starve late joiners.
            // A disconnected player's unused grant expires with this tick.
            int n=min(LIMIT,waiting.size());
            if(n==0)return;
            Iterator<Search> first=waiting.iterator();
            for(int i=0;i<n;i++){
                Search s=first.next();first.remove();
                s.queued=false;
                s.granted=now;
                s.credit=LIMIT/n+(i<LIMIT%n?1:0);
                reserved+=s.credit;
            }
        }
        void cancel(Search s){
            if(s.queued){waiting.remove(s);s.queued=false;}
            if(s.granted==tick){reserved-=s.credit;s.credit=0;}
        }
        int estimate(Land w,Slot slot){return estimate(w,slot,null);}
        int estimate(Land w,Slot slot,Search s){
            begin(w.now());
            Integer g=guesses.get(slot.key);
            if(g==null){
                if(s!=null&&s.granted==tick&&s.credit>0){
                    s.credit--;reserved--;
                }else if(probes+reserved>=LIMIT){
                    if(s!=null&&!s.queued){
                        waiting.add(s);
                        s.queued=true;
                    }
                    return -2;
                }
                probes++;
                g=climates(w.forecast(slot.pos(64)));
                if(guesses.size()>=1024)guesses.remove(guesses.keySet().iterator().next());
                guesses.put(slot.key,g);
            }
            return school(w,slot,g);
        }
    }

    public static Bearing locate(Pilgrim player,int school,boolean unvisited){
        Search s=new Search(player,school,unvisited,null);
        Bearing r=s.next(player);
        if(s.queued)player.world().archive().survey.cancel(s);
        return r;
    }

    /** The grid is examined once per request. A long search keeps only its
     * candidates and cursor, never a world, connection or player reference. */
    static final class Search {
        final int school;
        final Rite target;
        private static final long RANGE_SQ=4096L*4096;
        private final List<Slot> candidates=new ArrayList<>();
        private final Point start;
        private int cursor,credit;
        private boolean queued;
        private long granted=Long.MIN_VALUE;
        private Bearing known;
        Search(Pilgrim player,int school,boolean unvisited,Rite target){
            this(player,school,unvisited,target,Collections.emptySet());
        }
        Search(Pilgrim player,int school,boolean unvisited,Rite target,Set<String> skipped){
            this.school=school;this.target=target;
            start=player.pos();
            if(!(player.world() instanceof Land)||player.world().dimension()!=0)return;
            Land w=(Land)player.world();
            if(school<0||school>=5||!w.rules().school(school))return;
            if(target!=null&&(target.finale()||target.kind.group!=school||!w.rules().enabled(target.kind.id)))return;
            Archive a=w.archive();
            Profile viewer=player.data();
            int regionX=start.x>>9,regionZ=start.z>>9;
            int kind=target!=null&&target.mini()?1:0;
            long nearest=RANGE_SQ;
            // Existing sites first. This pass never rolls a district, builds
            // a key string, or examines sites outside the search rectangle.
            for(int x=regionX-8;x<=regionX+8;x++)for(int z=regionZ-8;z<=regionZ+8;z++){
                Row[] rows=a.district(x,z);
                if(rows==null)continue;
                for(int i=target==null?0:kind;i<(target==null?4:kind+1);i++){
                    Row status=rows[i];
                    if(status==null||!status.has("done")||!status.has("pos"))continue;
                    Point dest=Point.parse(status.get("pos"));
                    long d=distance(dest.x,dest.z);
                    if(d>nearest||!accessible(w,dest))continue;
                    Bearing match=completed(w,viewer,dest,unvisited);
                    if(match!=null){nearest=d;known=match;}
                }
            }
            if(known!=null||!unvisited||w.rules().frequency==0)return;
            long seed=w.seed();
            Random rng=new Random(0);
            for(int x=regionX-8;x<=regionX+8;x++)for(int z=regionZ-8;z<=regionZ+8;z++){
                Row[] rows=a.district(x,z);
                if(rows!=null){
                    Row region=rows[4],status=rows[kind];
                    if(region!=null&&region.has("school")&&region.number("school")!=school+1)continue;
                    if(status!=null&&status.has("done"))continue;
                }
                Slot slot=new Slot(seed,x,z,kind,w.rules().frequency,true,rng);
                if(!slot.enabled||distance(slot.x,slot.z)>RANGE_SQ||skipped.contains(slot.key))continue;
                if(accessible(w,slot.pos(64)))candidates.add(slot);
            }
            candidates.sort(Comparator.comparingLong(slot->distance(slot.x,slot.z)));
        }
        private long distance(int x,int z){
            long dx=(long)x-start.x,dz=(long)z-start.z;
            return dx*dx+dz*dz;
        }
        private boolean accessible(Land w,Point q){
            return !(w instanceof Transit)||((Transit)w).border(q);
        }
        private Bearing completed(Land w,Profile viewer,Point dest,boolean unvisited){
            Site s=w.archive().site(dest);
            if(s==null||!s.found()||s.number("school")!=school+1||s.named()&&!w.rules().enabled(s.id()))return null;
            if(target!=null&&!s.id().equals(target.kind.id))return null;
            if(viewer.has("visited."+dest)==unvisited)return null;
            Camp camp=Camp.at(s);
            return new Bearing(dest,s.named()?s.id():camp!=null?camp.id:"camp"+school,true);
        }
        private boolean possible(Land w,Slot slot){
            if(target==null)return true;
            // Do not request terrain to inspect a shoreline. Reject this
            // candidate only if neither legal draw yields the requested rite.
            String id=target.kind.id;
            return (!wet(target)&&id.equals(choose(w,slot,school,false)))||id.equals(choose(w,slot,school,true));
        }
        boolean pending(){return cursor<candidates.size();}
        int progress(){return cursor;}
        Bearing next(Pilgrim player){
            if(player.world().dimension()!=0||!(player.world() instanceof Land))return null;
            if(known!=null)return known;
            Land w=(Land)player.world();
            Archive a=w.archive();
            // The biome budget is shared. Bound candidate work as well,
            // including the case where every possible biome was cached.
            for(int left=32;pending()&&left>0;left--){
                Slot slot=candidates.get(cursor++);
                Row r=a.existing(slot.key);
                if(r!=null&&r.has("done")){
                    if(!r.has("pos"))continue;
                    Point dest=Point.parse(r.get("pos"));
                    if(distance(dest.x,dest.z)>RANGE_SQ||!accessible(w,dest))continue;
                    Bearing match=completed(w,player.data(),dest,true);
                    if(match!=null)return found(match);
                    continue;
                }
                boolean planned=r!=null&&r.has("plan");
                if(planned){
                    if(target!=null&&!r.get("plan").equals(target.kind.id))continue;
                }else if(!possible(w,slot))continue;
                Row district=a.existing(slot.area);
                int group=district==null?-1:district.number("school")-1;
                if(group>=0&&group!=school)continue;
                if(!planned||group<0){
                    int estimate=a.survey.estimate(w,slot,this);
                    if(estimate==-2){cursor--;return null;}
                    if(estimate!=school)continue;
                }
                String title=target!=null?target.kind.id:(group>=0?"known":"estimated")+school;
                return found(new Bearing(slot.pos(start.y),title,false,slot.key));
            }
            return null;
        }
        private Bearing found(Bearing result){
            cursor=candidates.size();
            return known=result;
        }
    }
}
