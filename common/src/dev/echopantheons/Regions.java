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
            this.ax=ax;this.az=az;
            long region=(world+341873128712L*ax)^(132897987541L*az);
            Random rng=new Random(region);
            kind=(quadrant+rng.nextInt(4))%4;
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
        int possible=climates(biome);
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
        Bearing(Point p,String name,boolean confirmed){pos=p;title=name;certain=confirmed;}
        private String label(Language lang){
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
    /** Limit biome work even if several players open the atlas together.
     * Failed candidates are cached so subsequent searches move to the next ring. */
    static final class Survey {
        private final LinkedHashMap<String,Integer> guesses=new LinkedHashMap<>();
        long tick=-1;
        int probes;
        void reset(){guesses.clear();tick=-1;probes=0;}
        int estimate(Land w,Slot slot){
            if(w.now()!=tick){tick=w.now();probes=0;}
            Integer g=guesses.get(slot.area);
            if(g!=null)return g;
            if(probes>=8)return -2;
            probes++;
            String biome=w.forecast(slot.pos(64));
            int result=pickSchool(w,slot,climates(biome));
            if(guesses.size()>=1024)guesses.remove(guesses.keySet().iterator().next());
            guesses.put(slot.area,result);
            return result;
        }
    }
    public static Bearing locate(Pilgrim player,int school,boolean unvisited){
        if(!(player.world() instanceof Land)||player.world().dimension()!=0)return null;
        Land w=(Land)player.world();
        if(school<0||school>=Content.SCHOOL.length||!w.rules().school(school))return null;
        Archive a=w.archive();
        Point start=player.pos();
        Profile viewer=player.data();
        int regionX=start.x>>9,regionZ=start.z>>9;
        long nearest=4096L*4096,potential=nearest;
        Bearing result=null,guess=null;
        List<Slot> candidates=new ArrayList<>();
        for(int x=regionX-8;x<=regionX+8;x++)for(int z=regionZ-8;z<=regionZ+8;z++){
            String district="district."+x+"."+z;
            Row region=a.existing(district);
            int group=region==null?-1:region.number("school")-1;
            if(group>=0&&group!=school)continue;
            for(int i=0;i<4;i++){
                Slot slot=new Slot(w.seed(),x,z,i,w.rules().frequency);
                // Frequency changes affect new sites only. Existing locations remain on the map.
                Row status=a.existing(slot.key);
                Point dest=slot.pos(start.y);
                long d=dest.distanceSq(start);
                if(status!=null&&status.has("done")){
                    if(!status.has("pos"))continue;
                    dest=Point.parse(status.get("pos"));
                    long dx=dest.x-start.x,dz=dest.z-start.z;
                    d=dx*dx+dz*dz;
                    if(d>nearest)continue;
                    Site s=a.site(dest);
                    if(s==null||!s.found()||s.number("school")!=school+1||s.named()&&!w.rules().enabled(s.id()))continue;
                    if(viewer.has("visited."+dest)==unvisited)continue;
                    nearest=d;
                    Camp camp=Camp.at(s);
                    result=new Bearing(dest,s.named()?s.id():camp!=null?camp.id:"camp"+school,true);
                }else if(slot.enabled&&unvisited&&d<=potential&&slot.kind==0){
                    if(group<0)candidates.add(slot);
                    else{
                        potential=d;guess=new Bearing(dest,"known"+school,false);
                    }
                }
            }
        }
        if(result!=null)return result;
        if(guess!=null)return guess;
        candidates.sort(Comparator.comparingLong(slot->slot.pos(start.y).distanceSq(start)));
        for(Slot slot:candidates){
            int estimate=a.survey.estimate(w,slot);
            if(estimate==-2)break;
            if(estimate==school)return new Bearing(slot.pos(start.y),"estimated"+school,false);
        }
        return null;
    }
}
