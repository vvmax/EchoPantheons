package dev.echopantheons;

import dev.echopantheons.Archive.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;

/** Observe real new-chunk events. The test only loads chunks and advances
 * existing jobs. Never call Regions.chunk or grant a construction permit. */
final class DistrictCheck {
    private final CampaignCheck campaign;
    private final Transit level;
    private final Archive ledger;
    DistrictCheck(CampaignCheck campaign){
        this.campaign=campaign;level=campaign.root;ledger=level.archive();
    }
    static boolean requested(){return System.getProperty("echopantheons.terrain")!=null;}
    private void check(boolean ok,String message){campaign.check(ok,"district "+message);}
    private int drain(){
        int frames=0;
        while(ledger.builds.backlog()>0){
            check(++frames<=2500,"stalled jobs");
            ledger.builds.tick(level);
        }
        return frames;
    }
    private String completed(Regions.Slot slot,Row row){
        check(row.has("done")&&!row.has("origin")&&!row.has("cursor")&&!row.has("plan"),"unfinished "+slot.key);
        if(!row.has("pos"))return "";
        Point pt=Point.parse(row.get("pos"));
        Site s=ledger.site(pt);
        check(s!=null&&s.found(),"record "+pt);
        int school=s.number("school")-1;
        check(school>=0&&school==ledger.existing(slot.area).number("school")-1,"wrong school");
        String id;
        if(slot.kind>=2){
            check(Camp.at(s)==Camp.get(school,slot.kind-2),"wrong camp");
            id=Camp.at(s).id;
        }else{
            check(s.named()&&s.rite().kind.group==school&&s.rite().mini()==(slot.kind==1),"wrong trial");
            check(level.at(pt).equals(s.scheme().controller),"missing focus "+pt);
            id=s.id();
        }
        Monument plan=new Monument(id,slot.seed);
        check(Math.max(Math.abs(pt.x-slot.x),Math.abs(pt.z-slot.z))+plan.radius<=22,"outside new chunks "+pt);
        int depth=s.number("entry");
        check(depth>=0&&depth<=3,"invalid stair count");
        for(int t=0;t<depth;t++)for(int x=-1;x<=1;x++){
            Point step=pt.plus(x,t-depth,plan.radius-t);
            campaign.checkFitting(step,plan.step());
            check(level.at(step.plus(0,1,0)).equals("air")&&level.at(step.plus(0,2,0)).equals("air"),"covered step "+step);
        }
        Point page=pt.offset(plan.slab.x,plan.slab.z);
        check(page.toString().equals(s.get("slab"))&&level.at(page).equals("inscription"),"missing page "+id);
        check(s.get("guide").equals(plan.civilian)&&s.get("home").equals(pt.offset(plan.home.x,plan.home.z).toString()),
            "host "+id);
        campaign.stock(pt.offset(plan.chest.x,plan.chest.z),plan);
        return id;
    }
    /** Optional field run. Load the same 3-wide strip, one quadrant at
     * a time. Dumps one row for every opportunity, even those skipped.
     * This is a placement sample. No tick times are inferred from it. */
    void terrain(String loader){
        Path out=Paths.get(System.getProperty("echopantheons.terrain"));
        int n=Integer.getInteger("echopantheons.terrain.districts",9);
        check(n>=1&&n<=16&&!Files.exists(out),"expected 1..16 districts and a new CSV");
        List<String> rows=new ArrayList<>();
        rows.add("loader,seed,region_x,region_z,kind,slot_x,slot_z,biome,id,x,y,z");
        int[] counts=new int[3];
        for(int k=0;k<n;k++)for(int i=0;i<4;i++){
            Regions.Slot slot=new Regions.Slot(level.seed(),k%3-1,k/3-1,i,level.rules().frequency);
            campaign.loadArea(slot.pos(64));
            String biome=level.climate(slot.pos(level.surface(slot.x,slot.z))).replace(' ','_');
            Row row=ledger.existing(slot.key);
            check(row!=null&&row.number("mask")==511,slot.key+" missing events");
            drain();
            String id=completed(slot,row);
            if(!id.isEmpty())counts[Math.min(2,slot.kind)]++;
            rows.add(loader+","+level.seed()+","+slot.ax+","+slot.az+","+slot.kind+","+slot.x+","+slot.z+
                ","+biome+","+id+","+(id.isEmpty()?",,":row.get("pos")));
        }
        try{
            Files.write(out,rows,StandardCharsets.UTF_8,StandardOpenOption.CREATE_NEW);
        }catch(IOException error){throw new UncheckedIOException(error);}
        System.out.println("ECHO_TERRAIN_PASS "+loader+" seed "+level.seed()+" slots "+(4*n)+
            " temples "+counts[0]+" dens "+counts[1]+" camps "+counts[2]);
    }
    private void findMarked(Point pt,String id){
        Point saved=campaign.p.pos();
        try{
            campaign.move(pt.offset(0,5));
            check(level.forecast(pt.offset(750,-470))!=null,"biome forecast");
            Content.Rite rite=Content.RITES.get(id);
            Regions.Search scan=new Regions.Search(campaign.p,rite.kind.group,true,rite);
            Regions.Bearing b=scan.next(campaign.p);
            check(b!=null&&b.certain&&b.pos.equals(pt)&&id.equals(b.title),"route to generated "+id);
            check(!scan.pending(),"unnecessary forecast");
            Regions.Bearing decoded=Directions.decode(Directions.encode(b));
            check(decoded.pos.x==pt.x&&decoded.pos.z==pt.z&&id.equals(decoded.title),"marker coordinates");
        }finally{campaign.move(saved);}
    }
    void flat(){
        // A 1.7 flat world can also contain a vanilla village. Leave all
        // protected cells untouched and look for another suitable district.
        int frames=0;
        for(int round=0;round<3;round++){
            List<String> ids=new ArrayList<>();
            for(int i=0;i<4;i++){
                Regions.Slot slot=new Regions.Slot(level.seed(),7+round,-5,i,level.rules().frequency);
                campaign.loadArea(slot.pos(64));
                Row row=ledger.existing(slot.key);
                check(row!=null&&row.number("mask")==511,slot.key+" missing chunk events "+(row==null?"-":row.number("mask")));
                frames+=drain();
                String id=completed(slot,row);
                if(!id.isEmpty()){
                    ids.add(id);
                    if(slot.kind<2)findMarked(Point.parse(row.get("pos")),id);
                }
            }
            if(ids.size()==4){
                System.out.println("ECHO_CAMPAIGN_DISTRICT_PASS "+ids+" "+frames+" construction slices, targeted shrine and den search");
                return;
            }
        }
        throw new AssertionError("No complete flat district in three attempts");
    }
}
