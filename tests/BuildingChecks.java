package dev.echopantheons;

import java.util.*;
import static dev.echopantheons.SandboxWorld.*;
import dev.echopantheons.Archive.Site;

public final class BuildingChecks {
    static int peak,peakReads;
    static final class TestLand extends SandboxWorld implements Land {
        int writes;
        boolean unloaded;
        Set<Point> containers=new HashSet<>();
        Map<String,Integer> chest=new HashMap<>();
        Map<Long,Integer> heights=new HashMap<>();
        List<String> messages=new ArrayList<>();
        long seed=761231;
        public long seed(){return seed;}
        public String climate(Point p){return "plains";}
        static long key(int x,int z){return ((long)x<<32)^(z&0xffffffffL);}
        public int surface(int x,int z){return unloaded?UNLOADED:heights.getOrDefault(key(x,z),70);}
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
                writes=reads=0;now++;
                archive.builds.tick(this);
                peak=Math.max(peak,writes);peakReads=Math.max(peakReads,reads);
                check(writes<=128&&reads<2000,"generation spike "+writes+" "+reads);
            }
            check(budget>0,"generation never finishes");
        }
        void command(String action,String key){
            messages.clear();
            messages.add(archive.builds.command(this,"tester",action,key,8,8,messages::add));run();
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
    static void protection(){
        TestLand w=new TestLand();String id="zeus";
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
        protection();regions();
        System.out.println("World PASS 40 playable sites + 10 camps. Peak per tick "+peak+" writes, "+peakReads+" reads.");
    }
}
