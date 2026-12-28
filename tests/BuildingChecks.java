package dev.echopantheons;

import java.util.*;
import static dev.echopantheons.SandboxWorld.*;
import dev.echopantheons.Archive.Site;

public final class BuildingChecks {
    static int peak,peakReads;
    static class TestLand extends SandboxWorld implements Land {
        int writes,surfaces;
        boolean unloaded;
        Set<Point> containers=new HashSet<>();
        Map<String,Integer> chest=new HashMap<>();
        Map<Long,Integer> heights=new HashMap<>();
        List<String> messages=new ArrayList<>();
        long seed=761231;
        public long seed(){return seed;}
        public String climate(Point p){return "plains";}
        static long key(int x,int z){return ((long)x<<32)^(z&0xffffffffL);}
        public boolean ready(int x,int z){return !unloaded;}
        public int surface(int x,int z){surfaces++;return unloaded?UNLOADED:heights.getOrDefault(key(x,z),70);}
        public boolean container(Point p){return containers.contains(p);}
        public boolean stock(Point p,Map<String,Integer> items){
            check(chest.isEmpty(),"duplicate chest");
            chest.putAll(items);containers.add(p);
            return place(p,"chest",0);
        }
        @Override public boolean set(int x,int y,int z,String id,int mode){
            check(!unloaded,"write to unloaded area");
            if(!id.equals("air"))heights.merge(key(x,z),y+1,Math::max);
            writes++;
            return super.set(x,y,z,id,mode);
        }
        void run(){
            int budget=500;
            while(archive.builds.backlog()>0&&--budget>0){
                writes=reads=surfaces=0;now++;
                archive.builds.tick(this);
                peak=Math.max(peak,writes);peakReads=Math.max(peakReads,reads);
                check(surfaces<=32,"height probes "+surfaces);
                check(writes<=128&&reads<2000,"generation spike "+writes+" "+reads);
            }
            check(budget>0,"generation never finishes");
        }
        void command(String action,String key){
            messages.clear();
            messages.add(archive.builds.command(this,"tester",action,key,8,8,messages::add));run();
        }
    }
    // A dry two-block-high route must link the guide, supply chest, page,
    // a point in reach of the altar and all four surveyed exits.
    static void walk(Monument p){
        Point start=new Point(0,0,p.radius);
        Set<Point> seen=new HashSet<>();
        ArrayDeque<Point> line=new ArrayDeque<>();
        line.add(start);
        while(!line.isEmpty()){
            Point a=line.remove();
            if(Math.abs(a.x)>p.radius||Math.abs(a.z)>p.radius)continue;
            Monument.Block below=p.at(a.x,-1,a.z);
            if(below==null||below.id.equals("water")||p.at(a.x,0,a.z)!=null||p.at(a.x,1,a.z)!=null||!seen.add(a))continue;
            for(int[] d:Blueprint.CARDINAL)line.add(a.offset(d[0],d[1]));
        }
        check(seen.contains(p.home),p.id+" blocked host "+p.home);
        boolean near=false;
        // At the two large ponds (±4,0) is on the bank, 3.5 blocks
        // from the closest face of the focus above the water.
        int maxDist=p.camp?0:p.layout.rite.has("pool")?16:9;
        for(Point a:seen)if(a.x*a.x+a.z*a.z<=maxDist)near=true;
        check(near,p.id+" no dry path to center");
        check(seen.contains(p.chest.offset(-1,0))&&p.at(p.chest.x,1,p.chest.z)==null,p.id+" inaccessible chest");
        check(seen.contains(p.slab.offset(1,0)),p.id+" inaccessible map");
        for(int[] d:Blueprint.CARDINAL){
            Point edge=new Point(d[0]*p.radius,0,d[1]*p.radius);
            for(int i=-2;i<=2;i++)
                check(seen.contains(edge.offset(i*d[1],i*d[0])),p.id+" blocked exit "+edge+" offset "+i);
        }
    }

    private static void anchor(Monument p,int x,int y,int z,Set<Point> reached,ArrayDeque<Point> todo){
        if(y<0||y>Monument.HIGH||Math.max(Math.abs(x),Math.abs(z))>p.radius)return;
        Monument.Block block=p.at(x,y,z);
        if(block==null)return;
        Point q=new Point(x,y,z);
        if(reached.add(q))todo.add(q);
    }

    // Every solid assembly should connect by a face to a block at ground level.
    static void supported(Monument p){
        Set<Point> reached=new HashSet<>();
        ArrayDeque<Point> todo=new ArrayDeque<>();
        for(int i=-p.radius;i<=p.radius;i++)for(int j=-p.radius;j<=p.radius;j++)
            if(p.at(i,-1,j)!=null)anchor(p,i,0,j,reached,todo);
        while(!todo.isEmpty()){
            Point q=todo.remove();
            for(int[] d:Blueprint.CARDINAL)anchor(p,q.x+d[0],q.y,q.z+d[1],reached,todo);
            anchor(p,q.x,q.y+1,q.z,reached,todo);
            anchor(p,q.x,q.y-1,q.z,reached,todo);
        }
        List<String> problems=new ArrayList<>();
        for(int x=-p.radius;x<=p.radius;x++)for(int z=-p.radius;z<=p.radius;z++)for(int y=0;y<=Monument.HIGH;y++){
            Monument.Block b=p.at(x,y,z);
            if(b==null)continue;
            Point q=new Point(x,y,z);
            if(p.at(x,-1,z)==null)problems.add("unbuilt "+q+" "+b.id);
            else if(!reached.contains(q))problems.add("floating "+q+" "+b.id);
            if(!b.id.equals("ritual_lamp")&&!b.id.equals(p.marker)&&!b.id.equals("water_bowl")
                    &&!b.id.equals("ritual_basket"))continue;
            Monument.Block lower=p.at(x,y-1,z);
            // The offering basket is intentionally set on the surface of the pool.
            if(b.id.equals("ritual_basket")&&p.id.equals("vodyanoy"))continue;
            if(lower==null||lower.id.equals("water")||lower.id.equals("greek_marker")||lower.id.endsWith("_fence")
                ||lower.id.endsWith("_slab")&&lower.mode==0||lower.id.endsWith("_stairs")&&lower.mode<4)
                problems.add("base "+q+" "+b.id+" on "+(lower==null?"air":lower.id));
        }
        check(problems.isEmpty(),p.id+" unsupported parts "+problems.subList(0,Math.min(problems.size(),10)));
    }
    static void settlements(){
        for(int i=0;i<5;i++)for(int j=0;j<2;j++){
            Monument p=new Monument(Monument.camp(i,j),9L);
            supported(p);walk(p);
        }
        for(String id:Content.RITES.keySet())if(!id.equals("nameless"))for(long seed:new long[]{-81,0,9,719,17290}){
            Monument p=new Monument(id,seed);
            supported(p);walk(p);
        }
    }

    static void structure(String id){
        TestLand w=new TestLand();
        w.command("build",id);
        check(w.blocks.isEmpty(),"built without preview");
        w.command("preview",id);
        check(w.blocks.isEmpty()&&w.messages.toString().contains("/epstructure build"),"preview "+id+w.messages);
        w.command("build",id);
        Site s=w.archive.site(CENTER);
        check(s!=null&&s.found(),"not built "+id+w.messages);
        check(w.at(Point.parse(s.get("slab"))).equals("inscription"),"missing inscription "+id);
        check(!w.chest.isEmpty(),"no chest");
        int school=s.number("school")-1;
        if(school==1||school==2||school==4)check(w.chest.getOrDefault(school==1?"flax_seed":school==4?"olive_sapling":"rice_seed",0)==2,"seeds "+id);
        if(school==2)check(w.chest.get("cucumber_seed")==2,"cucumber");
        if(s.named()){
            check(s.id().equals(id)&&s.has("guide"),"wrong variant");
            boolean roof=false;
            for(int y=1;y<=Monument.HIGH;y++)if(!w.at(CENTER.plus(0,y,0)).equals("air"))roof=true;
            check(!s.rite().has("open")||!roof,"unwanted roof "+id);
            if(s.rite().has("roof")||s.rite().has("scales"))check(roof,"missing roof "+id);
            Guest guest=w.guest();
            RitualChecks.activate(w,guest,s);
            Ritual.Check preview=Ritual.preview(guest,s);
            check(preview.valid(),"inaccessible "+id+" "+preview.issues+" "+preview.highlight);
            String outcome=Ritual.begin(guest,s);
            check(s.active(),"natural start refused "+id+" "+outcome);
        }else check(id.startsWith("camp_")&&s.has("camp"),"not a camp");
    }
    static void regions(){
        TestLand w=new TestLand();
        long closest=Long.MAX_VALUE;
        List<Point> all=new ArrayList<>();
        for(int x=-5;x<=5;x++)for(int z=-5;z<=5;z++){
            int flags=0;
            for(int q=0;q<4;q++){
                Regions.Slot s=new Regions.Slot(w.seed,x,z,q,100);
                flags|=1<<s.kind;
                Point p=s.pos(70);
                for(Point other:all)closest=Math.min(closest,p.distanceSq(other));
                all.add(p);
            }
            check(flags==15,"wrong region bounds");
        }
        check(closest>=192*192,"overlap "+closest);
        Regions.Slot slot=new Regions.Slot(w.seed,-1,2,2,100);
        for(int i=-1;i<=1;i++)for(int j=-1;j<=1;j++){
            int x=(slot.x>>4)+i,z=(slot.z>>4)+j;
            Regions.chunk(w,x,z,false);
            if(i!=0||j!=0)Regions.chunk(w,x,z,true);
        }
        w.run();check(w.blocks.isEmpty(),"old chunk replaced");
        w.unloaded=true;
        Regions.chunk(w,slot.x>>4,slot.z>>4,true);w.run();check(w.blocks.isEmpty(),"forced chunk");
        w.unloaded=false;
        Regions.chunk(w,slot.x>>4,slot.z>>4,false);
        for(int i=0;i<120&&w.blocks.isEmpty();i++)w.archive.builds.tick(w);
        check(!w.blocks.isEmpty()&&w.chest.isEmpty(),"not sliced");
        TestLand reload=new TestLand();
        reload.archive.read(w.archive.snapshot());
        reload.blocks.putAll(w.blocks);reload.states.putAll(w.states);reload.heights.putAll(w.heights);
        w=reload;
        Regions.chunk(w,slot.x>>4,slot.z>>4,false);w.run();
        check(w.archive.site(slot.pos(70))!=null,"missing resumed settlement");
        int size=w.blocks.size();Regions.chunk(w,slot.x>>4,slot.z>>4,true);w.run();
        check(w.blocks.size()==size,"duplicate generation");
        Guest p=w.guest();w.reads=0;
        int school=w.archive.site(slot.pos(70)).number("school")-1;
        Regions.Bearing b=Regions.locate(p,school,true);
        check(b!=null&&b.certain&&b.pos.equals(slot.pos(70))&&w.reads==0,"map caused world reads");
    }
    private static Regions.Slot lot(TestLand w,int kind){
        for(int i=0;i<4;i++){
            Regions.Slot slot=new Regions.Slot(w.seed(),-2,1,i,100);
            if(slot.kind==kind)return slot;
        }
        throw new AssertionError("no slot of type "+kind);
    }
    private static void populate(TestLand w,Regions.Slot slot){
        for(int i=-1;i<=1;i++)for(int j=-1;j<=1;j++)
            Regions.chunk(w,(slot.x>>4)+i,(slot.z>>4)+j,true);
    }
    static void relocate(){
        TestLand w=new TestLand();
        Regions.Slot slot=lot(w,2);
        // An existing container at the exact centre prevents the first
        // placement. A shifted camp must leave it untouched.
        Point original=slot.pos(70);
        w.containers.add(original.plus(0,-1,0));
        Point expected=original.offset(0,-14);
        Point lower=expected.offset(0,9);
        w.blocks.put(lower.plus(0,-1,0),"air");
        w.blocks.put(lower.plus(0,-2,0),"air");
        Guest guest=w.guest();
        guest.position=expected.offset(0,-7);
        populate(w,slot);
        for(int i=0;i<90;i++){w.now++;w.archive.builds.tick(w);}
        Archive.Row row=w.archive.existing(slot.key);
        check(row!=null&&row.get("origin").equals(expected.toString()),"unexpected camp move");
        check(w.blocks.size()==2&&!row.has("cursor")&&row.number("entry")==2,"building on player after shift");
        guest.position=CENTER;
        for(int i=0;i<35&&w.blocks.size()==2;i++){w.now++;w.archive.builds.tick(w);}
        check(w.blocks.size()>2&&row.number("cursor")>0&&w.chest.isEmpty(),"no stored cursor");
        TestLand loaded=new TestLand();
        loaded.archive.read(w.archive.snapshot());
        loaded.blocks.putAll(w.blocks);loaded.states.putAll(w.states);loaded.heights.putAll(w.heights);
        loaded.containers.addAll(w.containers);
        loaded.archive.builds.command(loaded,"op","preview","camp_2_1",expected.x+14,expected.z,loaded.messages::add);
        loaded.run();
        check(loaded.messages.toString().contains("уже строится"),"unloaded natural lot was not reserved "+loaded.messages);
        Regions.chunk(loaded,slot.x>>4,slot.z>>4,false);loaded.run();
        Site site=loaded.archive.site(expected);
        check(site!=null&&site.found()&&loaded.archive.sites().size()==1,"shift lost on disk");
        check(site.number("entry")==2&&loaded.at(expected.plus(0,-2,8)).endsWith("_stairs"),"lost entry on resume");
        check(!loaded.blocks.containsKey(original.plus(0,-1,0)),"damaged container");
        for(Point placed:loaded.blocks.keySet())
            check(slot.bit(placed.x>>4,placed.z>>4)!=0,"write outside new chunks");
        Regions.Bearing b=Regions.locate(loaded.guest(),site.number("school")-1,true);
        check(b!=null&&b.certain&&b.pos.equals(expected),"map uses stale lot centre");
        // Even a completely blocked lot must leave the district unclaimed.
        TestLand full=new TestLand();
        for(int i=-22;i<=22;i++)for(int j=-22;j<=22;j++)
            full.containers.add(original.plus(i,-1,j));
        populate(full,slot);full.run();
        check(full.blocks.isEmpty()&&full.archive.existing(slot.area)==null,"failed lot fixed the school");
        check(Regions.reserve(full,slot,1)&&!Regions.reserve(full,slot,0),"parallel surveys changed schools");
    }
    static void landings(){
        String id="zeus";
        int reach=new Monument(id,1L).radius+1;
        Point n=CENTER.offset(0,-reach),s=CENTER.offset(0,reach);
        Point e=CENTER.offset(reach,0),w=CENTER.offset(-reach,0);
        TestLand land=new TestLand();
        // Perfect interior, but a two-block drop, a lake and a wall on
        // three sides. A survey must never touch these outside columns.
        land.place(n.plus(0,-1,0),"air",0);
        land.place(n.plus(0,-2,0),"air",0);
        land.place(s.plus(0,-1,0),"water",0);
        land.place(e,"stone",0);
        land.place(e.plus(0,1,0),"stone",0);
        for(int i=-2;i<=2;i++)if(i!=0){
            land.place(n.offset(i,0),"oak_log",0);
            land.place(s.offset(i,0),"oak_log",0);
            land.place(e.offset(0,i),"oak_log",0);
            land.place(w.offset(0,i),"oak_log",0);
        }
        land.command("preview",id);
        check(land.messages.toString().contains("сухих выходов")&&land.blocks.size()==21,"false exits "+land.messages);
        land.place(n.plus(0,-2,0),"dirt",0);
        land.place(n.plus(0,1,0),"oak_log",0);
        land.command("preview",id);
        check(land.messages.toString().contains("сухих выходов"),"no headroom");
        land.place(n.plus(0,1,0),"air",0);
        land.place(w,"grass_block",0);
        land.command("preview",id);
        check(land.messages.toString().contains("/epstructure build"),"one step each way");
        land.place(w.plus(0,1,0),"cactus",0);
        Map<Point,String> before=new HashMap<>(land.blocks);
        land.command("build",id);
        check(land.messages.toString().contains("сухих выходов")&&before.equals(land.blocks),"changed exit ignored");
        land.place(w.plus(0,1,0),"short_grass",0);
        land.command("preview",id);land.command("build",id);
        check(land.archive.site(CENTER)!=null&&land.at(w.plus(0,1,0)).equals("short_grass"),"safe steps blocked or changed");
    }
    static void steps(String id){
        Monument p=new Monument(id,1L);
        for(int drop=1;drop<=3;drop++){
            TestLand w=new TestLand();
            Point outside=CENTER.offset(0,p.radius+1);
            for(int y=1;y<=drop;y++)w.place(outside.plus(0,-y,0),"air",0);
            for(int t=0;t<drop;t++)for(int x=-1;x<=1;x++){
                check(p.at(x,0,p.radius-t)==null&&p.at(x,1,p.radius-t)==null,"blocked approach "+id);
                for(int y=-2;y>=-drop;y--)check(p.at(x,y,p.radius-t)==null,"hidden fixture "+id);
            }
            w.command("preview",id);
            w.command("build",id);
            Site site=w.archive.site(CENTER);
            check(site!=null&&site.number("entry")==drop,"stair count "+id+" "+w.messages);
            for(int t=0;t<drop;t++)for(int x=-1;x<=1;x++){
                Point step=CENTER.plus(x,t-drop,p.radius-t);
                check(w.at(step).equals(p.step().id)&&w.mode(step)==3,"step facing "+step+" "+id);
                check(w.solid(step.plus(0,-1,0)),"unsupported step "+step+" "+id);
                for(int v=1;v<=3;v++)check(w.at(step.plus(0,v,0)).equals("air"),"head room "+id);
            }
            check(w.at(outside.plus(0,-drop,0)).equals("air")&&w.at(outside.plus(0,-drop-1,0)).equals("stone"),
                "natural landing modified");
            check(w.at(CENTER.offset(p.chest.x,p.chest.z)).equals("chest"),"chest on stair");
            if(site.named()){
                Guest guest=w.guest();
                RitualChecks.activate(w,guest,site);
                check(Ritual.preview(guest,site).valid(),"steps obstructed "+id);
            }
        }
    }
    static void simultaneous(){
        // Two approvals may exist before either operator starts building.
        // Neither the losing build nor its corners may write a single block.
        TestLand w=new TestLand();
        for(String verb:new String[]{"preview","build"}){
            for(int i=0;i<2;i++){
                String result=w.archive.builds.command(w,"op"+i,verb,"zeus",8+i*26,8+i*26,w.messages::add);
                check(!result.startsWith("Сначала"),"missing preview "+w.messages);
            }
            w.run();
        }
        check(w.archive.sites().size()==1&&w.containers.size()==1,"competing construction "+w.messages);
        Point center=w.archive.sites().iterator().next().pos;
        int radius=new Monument("zeus",0).radius;
        for(Point p:w.blocks.keySet())
            check(Math.max(Math.abs(p.x-center.x),Math.abs(p.z-center.z))<=radius,"losing survey wrote "+p);
        w.messages.clear();
        w.archive.builds.command(w,"late","preview","zeus",42-center.x,42-center.z,w.messages::add);
        w.run();
        check(!w.messages.toString().contains("/epstructure build"),"diagonal overlap after completion");
    }
    static void protection(){
        TestLand w=new TestLand();String id="zeus";
        // Finding a nearby shore may touch 52 columns. Split that search
        // over ticks, independently of the shape of the destination.
        populate(w,lot(w,0));w.run();check(w.archive.sites().size()==1,"missing deity");
        w=new TestLand();w.command("preview",id);
        w.place(CENTER.plus(0,-1,new Monument(id,1L).radius+1),"air",0);
        w.command("build",id);
        check(w.blocks.size()==1&&w.messages.toString().contains("подхода"),"approach changed between commands");
        w=new TestLand();w.command("preview",id);
        w.archive.read(w.archive.snapshot());w.command("build",id);
        check(w.blocks.isEmpty(),"stale permit retained after reloading");
        w=new TestLand();
        w.command("preview",id);w.place(CENTER.plus(17,0,9),"brick",0);w.command("build",id);
        check(w.blocks.size()==1&&w.archive.sites().isEmpty(),"changed footprint");
        w=new TestLand();w.containers.add(CENTER.plus(2,-1,4));w.command("preview",id);w.command("build",id);
        check(w.blocks.isEmpty(),"replaced a block entity");
        w=new TestLand();w.command("preview",id);w.now+=1201;w.command("build",id);
        check(w.blocks.isEmpty(),"expired preview");
    }
    public static void main(String[] args){
        for(String id:Content.RITES.keySet())if(!id.equals("nameless"))structure(id);
        for(int school=0;school<5;school++)for(int i=0;i<2;i++)structure(Monument.camp(school,i));
        for(String id:Content.RITES.keySet())if(!id.equals("nameless"))steps(id);
        for(int i=0;i<5;i++)for(int j=0;j<2;j++)steps(Monument.camp(i,j));
        protection();simultaneous();landings();regions();relocate();settlements();
        System.out.println("World PASS 40 playable sites + 10 camps. Peak per tick "+peak+" writes, "+peakReads+" reads.");
    }
}
