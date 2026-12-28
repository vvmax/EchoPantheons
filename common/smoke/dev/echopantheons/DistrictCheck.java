package dev.echopantheons;

import dev.echopantheons.Archive.*;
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
        check(s!=null&&s.found()&&pt.x==slot.x&&pt.z==slot.z,"record "+pt);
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
        Point page=pt.offset(plan.slab.x,plan.slab.z);
        check(page.toString().equals(s.get("slab"))&&level.at(page).equals("inscription"),"missing page "+id);
        check(s.get("guide").equals(plan.civilian)&&s.get("home").equals(pt.offset(plan.home.x,plan.home.z).toString()),
            "host "+id);
        campaign.stock(pt.offset(plan.chest.x,plan.chest.z),plan);
        return id;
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
                if(!id.isEmpty())ids.add(id);
            }
            if(ids.size()==4){
                System.out.println("ECHO_CAMPAIGN_DISTRICT_PASS "+ids+" "+frames+" construction slices");
                return;
            }
        }
        throw new AssertionError("No complete flat district in three attempts");
    }
}
