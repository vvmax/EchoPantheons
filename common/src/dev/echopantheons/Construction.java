package dev.echopantheons;

import dev.echopantheons.Archive.*;
import java.util.*;
import java.util.function.Consumer;
import static java.lang.Math.*;

/** Main-thread placement spread across ticks. Generation callbacks only record
 * new chunks. The survey is completed before any column is modified. */
public final class Construction {
    private static final Set<String> SOIL=new HashSet<>(Arrays.asList(
        "grass_block","podzol","dirt","coarse_dirt","rooted_dirt","gravel","sand","red_sand",
        "stone","granite","andesite","diorite","sandstone","red_sandstone","clay","snow_block","ice",
        "packed_ice","blue_ice","mud","moss_block","water","terracotta","hardened_clay","deepslate"));
    private static final Set<String> PLANTS=new HashSet<>(Arrays.asList(
        "air","snow","snow_layer","fern","large_fern","short_grass","tall_grass","tallgrass","double_plant",
        "dead_bush","deadbush","yellow_flower","red_flower","dandelion","poppy","blue_orchid","oxeye_daisy",
        "allium","lilac","rose_bush","lily_of_the_valley","sunflower","cornflower","peony","seagrass",
        "tall_seagrass","sugar_cane","reeds","lily_pad","waterlily","pink_petals","wildflowers","leaf_litter",
        "oak_leaves","spruce_leaves","birch_leaves","jungle_leaves","dark_oak_leaves","acacia_leaves","cherry_leaves",
        "azalea_leaves","oak_log","spruce_log","birch_log","dark_oak_log","cherry_log","jungle_log","acacia_log",
        "vine","cactus","brown_mushroom","red_mushroom","bush","short_dry_grass","tall_dry_grass"));
    // Never pause in the middle of a column. Reserve space for its entire
    // vertical range and for the controller and chest in finish().
    private static final int COLUMNS=32,MAX_ROOF=24,MAX_FILL=5;
    private static final int[][] SHIFTS={{0,0},{0,-1},{1,0},{0,1},{-1,0},{1,-1},{1,1},{-1,1},{-1,-1}};
    private static final int[] LANDINGS={0,-1,1,-2,2};
    private static final int CHANGES=128-(MAX_ROOF+MAX_FILL+1)-2+1;
    private static final long NANOS=1600000;
    private final Map<String,Job> pending=new LinkedHashMap<>();
    private final Map<String,Preview> approvals=new HashMap<>();
    // Only confirmed, active operator builds. Natural jobs use their
    // persisted origin and are separated by the 16-chunk quadrant grid.
    private final Set<Job> operators=new HashSet<>();
    private static boolean allowed(Rules rules,String id){
        if(id.matches("camp_[0-4]_[01]"))return rules.school(id.charAt(5)-'0');
        Blueprint layout=Blueprint.get(id);
        return layout!=null&&!layout.rite.finale()&&rules.enabled(id);
    }
    private static class Preview {
        String name,id;
        Point origin;
        long expires;
        int stairs;
    }
    void queue(Regions.Slot slot){
        if(!pending.containsKey(slot.key))pending.put(slot.key,new Job(slot));
    }
    public int backlog(){return pending.size();}
    void reset(){pending.clear();approvals.clear();operators.clear();}
    /** Both operator commands require level 2. A matching preview is local to
     * the requesting operator and can only be used once. */
    public String command(Land w,String user,String operation,String key,int x,int z,Consumer<String> report){
        return command(w,user,operation,key,x,z,Language.RU,report);
    }
    String command(Land w,String user,String operation,String key,int x,int z,Language lang,Consumer<String> report){
        if(w.dimension()!=0)return lang.tr("Команда действует только в обычном мире.","This command requires the Overworld.");
        if(abs((long)x)>29999920||abs((long)z)>29999920)return lang.tr("За пределами мира.","Outside the world.");
        if(!allowed(w.rules(),key))
            return lang.tr("Укажите имя божества или мини-босса либо camp_0_0 … camp_4_1.","Choose a deity, a miniboss or a camp from camp_0_0 through camp_4_1.");
        boolean preview=operation.equals("preview");
        if(!preview&&!operation.equals("build"))return "/epstructure preview <id> <x> <z>";
        String name="manual."+x+"."+z;
        if(pending.containsKey(name))return lang.tr("На этом месте уже идёт проверка или строительство.","A survey or construction is already underway at this location.");
        Preview permission=approvals.get(user);
        if(!preview){
            if(permission==null||!permission.name.equals(name)||!permission.id.equals(key)||permission.expires<w.now())
                return lang.tr("Сначала выполните /epstructure preview ","First run /epstructure preview ")+key+" "+x+" "+z;
            approvals.remove(user);
        }else approvals.remove(user);
        Job job=new Job(user,name,key,x,z,preview,lang,report);
        if(!job.ready(w))return lang.tr("Площадка должна быть загружена целиком. Подойдите ближе.","Move closer to load the entire site.");
        if(!preview){job.confirmed=permission.origin;job.stairs=permission.stairs;}
        pending.put(name,job);
        return (preview?lang.tr("Осматриваю","Surveying"):lang.tr("Повторно проверяю","Rechecking"))+lang.tr(" площадку "," site ")+x+" "+z+".";
    }
    public void tick(Land w){
        if(pending.isEmpty())return;
        long until=System.nanoTime()+NANOS;
        int n=min(6,pending.size());
        for(int i=0;i<n;i++){
            Iterator<Job> it=pending.values().iterator();
            Job job=it.next();it.remove();
            if(!job.ready(w)){
                operators.remove(job);
                if(job.manual)job.message(job.lang.tr("Строительство прервано. Не все чанки загружены.","Construction interrupted. Some chunks have unloaded."));
                // A fresh LOAD event will re-enqueue an unfinished natural site.
                continue;
            }
            boolean finished=job.advance(w,this,until);
            if(!finished)pending.put(job.name,job);
            else operators.remove(job);
            if(job.columns>0||job.writes>0||System.nanoTime()>=until)return;
        }
    }

    private static final class Job {
        static final int SELECT=0,CHECK=1,BUILD=2,SURVEY=3,WATER=4;
        final boolean manual,preview;
        final Regions.Slot slot;
        final String name,user;
        final Consumer<String> callback;
        final Language lang;
        final int x,z;
        final long seed;
        String id;
        Monument plan;
        Point origin,confirmed;
        int stage,offset,columns,writes,changes,candidate,waterProbe,stairs;
        long skipUntil;
        boolean water;
        String trouble;
        Job(Regions.Slot site){
            slot=site;name=site.key;x=site.x;z=site.z;seed=site.seed;
            user="";manual=preview=false;callback=null;lang=Language.RU;
        }
        Job(String user,String name,String id,int x,int z,boolean preview,Language lang,Consumer<String> report){
            this.lang=lang;
            this.x=x;this.z=z;this.name=name;this.user=user;this.preview=preview;this.id=id;
            seed=(x*731989L+z*73457L)^id.hashCode();
            manual=true;slot=null;callback=report;
        }
        boolean ready(Land w){
            // A natural job uses exactly the 3 x 3 newly populated chunks
            // surrounding its slot, including any off-centre landing.
            int d=!manual||plan==null?21:plan.radius+1;
            for(int i=(x-d)>>4;i<=(x+d)>>4;i++)for(int j=(z-d)>>4;j<=(z+d)>>4;j++)
                if(!w.ready((i<<4)+8,(j<<4)+8))return false;
            return true;
        }
        void message(String text){if(callback!=null)callback.accept(text);}
        boolean reject(Land w,String reason){
            if(!manual){
                Row r=w.archive().global(name);
                r.flag("done",true);r.set("cursor",0);
                r.set("origin","");r.set("plan","");r.set("entry",0);
            }
            message(reason);return true;
        }
        int surface(Land w,int a,int b){return ground(w,a,b,w.surface(a,b));}
        private int ground(Land w,int a,int b,int y){
            if(y==Land.UNLOADED)return y;
            int stop=max(w.bottom(),y-22);
            while(y>stop&&PLANTS.contains(w.block(a,y-1,b)))y--;
            return y;
        }
        boolean select(Land w){
            if(!manual){
                Row r=w.archive().global(name);
                if(r.has("done"))return false;
                if(r.has("origin")){
                    origin=Point.parse(r.get("origin"));id=r.get("plan");
                    plan=new Monument(id,seed);
                    stairs=r.number("entry");
                    stage=BUILD;offset=r.number("cursor");return true;
                }
            }
            int[] heights=new int[9];int i=0;
            for(int a=-1;a<=1;a++)for(int b=-1;b<=1;b++)heights[i++]=surface(w,x+a*6,z+b*6);
            Arrays.sort(heights);
            columns=heights.length;
            origin=new Point(x,heights[4],z);
            if(origin.y<w.bottom()+3||origin.y>w.ceiling()-Monument.HIGH-2){trouble=lang.tr("Мало места по высоте.","Not enough vertical space.");return false;}
            if(!manual){
                if(Regions.climates(w.climate(origin))==0)return false;
                stage=WATER;
                return true;
            }
            if(confirmed!=null&&!confirmed.equals(origin)){
                trouble=lang.tr("Рельеф изменился. Повторите осмотр.","Terrain changed. Survey the site again.");return false;
            }
            plan=new Monument(id,seed);
            if(preview)stairs=front(w);
            stage=CHECK;
            return separated(w);
        }
        // The 52 possible shoreline samples share the column budget with
        // the initial height survey. Camps skip them entirely.
        private boolean waterfront(Land w,long deadline){
            while(slot.kind<2&&waterProbe<52&&!water){
                if(columns>=COLUMNS||columns>0&&System.nanoTime()>=deadline)return false;
                int t=waterProbe/4,j=waterProbe%4;
                int d=t*3-18,e=(t%3+1)*6;
                int a=x+(j%2==0?d:e*(j-2)),b=z+(j%2==0?e*(j-1):d);
                int top=surface(w,a,b);
                water=top!=Land.UNLOADED&&w.block(a,top-1,b).equals("water");
                columns++;waterProbe++;
            }
            int group=Regions.chooseSchool(w,slot,w.climate(origin));
            id=Regions.choose(w,slot,group,water);
            if(id.isEmpty())return reject(w,"school");
            plan=new Monument(id,seed);
            stage=SURVEY;
            return false;
        }
        private boolean overlaps(Point other,int radius){
            return abs(other.y-origin.y)<=MAX_ROOF+MAX_FILL
                &&max(abs(other.x-origin.x),abs(other.z-origin.z))<=plan.radius+radius+1;
        }
        private boolean occupied(){
            trouble=lang.tr("Здесь уже строится другое святилище или лагерь.","Another shrine or camp is being built here.");
            return false;
        }
        private boolean separated(Land w){
            if(w instanceof Transit){
                int edge=plan.radius+1;
                Transit world=(Transit)w;
                if(!world.border(origin.offset(-edge,-edge))||!world.border(origin.offset(edge,edge))){
                    trouble=lang.tr("Часть площадки за границей мира.","Part of this site is outside the world border.");return false;
                }
            }
            for(Job other:w.archive().builds.operators)
                if(other!=this&&overlaps(other.origin,other.plan.radius))return occupied();
            if(manual){
                // Even when paused or unloaded, a half-built natural site
                // owns this area. A footprint can reach only its own quadrant.
                Regions.Slot lot=new Regions.Slot(w.seed(),x>>9,z>>9,(x>>8&1)+2*(z>>8&1),100);
                Row placed=w.archive().existing(lot.key);
                if(placed!=null&&placed.has("origin")){
                    Blueprint b=Blueprint.get(placed.get("plan"));
                    if(overlaps(Point.parse(placed.get("origin")),b==null?8:b.rite.size/2+4))return occupied();
                }
            }
            int separation=plan.camp?44:plan.layout.rite.mini()?96:192;
            for(Site other:w.archive().near(origin,max(72,separation))){
                if(other.has("trail"))continue;
                int otherRadius=other.named()?other.scheme().radius:6;
                int safe=otherRadius+plan.radius+6;
                if(!manual&&other.found())safe=max(safe,separation);
                int radius=other.found()?(other.named()?other.rite().size/2+4:8):otherRadius;
                if(overlaps(other.pos,radius)||origin.distanceSq(other.pos)<safe*safe){
                    trouble=lang.tr("Рядом уже находится другое святилище или лагерь.","Another shrine or camp is too close.");return false;
                }
            }
            return true;
        }

        // The centre of a slot is local (8,8). The nine known chunks extend
        // from -24 to +23. Leave one extra block to test outside the border.
        private boolean survey(Land w){
            int[] shift=SHIFTS[candidate++];
            int reach=22-plan.radius;
            int a=x+shift[0]*reach,b=z+shift[1]*reach;
            int[] heights=new int[25];
            int i=0;
            for(int u=-2;u<=2;u++)for(int v=-2;v<=2;v++){
                int dx=u*plan.radius/2,dz=v*plan.radius/2;
                if(plan.at(dx,-1,dz)!=null)heights[i++]=surface(w,a+dx,b+dz);
            }
            columns=i;
            Arrays.sort(heights,0,i);
            int bottom=max(w.bottom()+3,heights[i-1]-4),top=min(w.ceiling()-Monument.HIGH-2,heights[0]+MAX_FILL);
            if(bottom>top)return false;
            int middle=max(bottom,min(top,heights[i/2]));
            for(int v=0;v<=4;v++){
                int y=middle+(v%2==0?v/2:-(v+1)/2);
                if(y<bottom||y>top)continue;
                origin=new Point(a,y,b);
                if(!exits(w))continue;
                if((Regions.climates(w.climate(origin))&(1<<plan.school))==0)return false;
                if(!separated(w))return false;
                stairs=front(w);
                stage=CHECK;
                return true;
            }
            return false;
        }
        private boolean unsuitable(Land w){
            if(!manual&&stage!=BUILD&&candidate<SHIFTS.length){
                stage=SURVEY;offset=changes=0;trouble=null;
                return false;
            }
            return reject(w,trouble);
        }
        boolean advance(Land w,Construction owner,long deadline){
            columns=writes=0;
            if(skipUntil>w.now())return false;
            // A disabled, partially-built site stays paused. A future chunk load
            // can resume it from the cursor if the operator enables this school.
            if(stage==SELECT&&!manual){
                Row saved=w.archive().existing(name);
                if(saved!=null&&saved.has("origin")&&!allowed(w.rules(),saved.get("plan")))return true;
            }
            if(stage==SELECT&&!select(w))return reject(w,trouble==null?lang.tr("Здесь нельзя поставить строение.","Cannot build on this site."):trouble);
            if(stage==WATER)return waterfront(w,deadline);
            if(stage==SURVEY){
                if(survey(w))return false;
                return unsuitable(w);
            }
            if(stage==BUILD){
                for(Pilgrim p:w.nearby(origin.x+.5,origin.z+.5,plan.radius+1))if(!p.observer()
                    &&p.y()>=origin.y-6&&p.y()<=origin.y+Monument.HIGH){
                    if(manual&&offset==0)return reject(w,lang.tr("Внутри площадки стоит игрок. Освободите её и повторите осмотр.","A player is inside the site. Clear it and survey again."));
                    skipUntil=w.now()+20;return false;
                }
            }
            // A player can stand on a site for a long time while a job is
            // pending. Recheck the landings before the very first write.
            if(stage==BUILD&&offset==0&&!checked(w))return reject(w,trouble);
            int end=plan.side*plan.side;
            do{
                int a=offset%plan.side-plan.radius,b=offset/plan.side-plan.radius;
                if(plan.at(a,-1,b)!=null&&!column(w,a,b,stage==BUILD))return unsuitable(w);
                offset++;columns++;
            }while(offset<end&&columns<COLUMNS&&writes<CHANGES&&System.nanoTime()<deadline);
            if(!manual&&stage==BUILD)w.archive().global(name).set("cursor",offset);
            if(offset<end)return false;
            if(stage==BUILD)return finish(w);
            // Two surveys can finish on adjacent ticks, after both passed
            // their initial checks. Commit the winning footprint atomically.
            if(!checked(w))return unsuitable(w);
            if(preview){
                Preview permit=new Preview();
                permit.stairs=stairs;
                permit.id=id;permit.name=name;permit.origin=origin;permit.expires=w.now()+1200;
                owner.approvals.put(user,permit);
                message(lang.tr("Осмотр завершён • ","Survey complete • ")+id+" • "+origin.label()+" • "+plan.side+" × "+plan.side+
                    lang.tr(" • изменений до "," • up to ")+(changes+2)+lang.tr(". В течение минуты доступно /epstructure build "," changes. Within one minute run /epstructure build ")+id+" "+x+" "+z);
                return true;
            }
            offset=0;stage=BUILD;
            if(manual)owner.operators.add(this);
            else{
                if(!Regions.reserve(w,slot,plan.school))return reject(w,"school");
                Row r=w.archive().global(name);
                r.set("plan",id);r.set("origin",origin.toString());r.set("entry",stairs);
            }
            return false;
        }
        private static boolean clear(String id){
            return PLANTS.contains(id)&&!id.endsWith("_log")&&!id.endsWith("_leaves")
                &&!id.equals("cactus")&&!id.equals("seagrass")&&!id.equals("tall_seagrass");
        }
        // Each template has a dry five-block landing at the middle of every edge.
        // Test the actual landing OUTSIDE the footprint. Heights on the last
        // inside column say nothing about the path once it has been levelled.
        private boolean landing(Land w,int dx,int dz,int lateral){
            int d=plan.radius+1,x=origin.x+d*dx+lateral*dz,z=origin.z+d*dz+lateral*dx;
            for(int y=origin.y;y>=origin.y-2;y--){
                String id=w.block(x,y,z);
                if(clear(id))continue;
                if(!SOIL.contains(id)||!w.solid(new Point(x,y,z)))return false;
                // Keep head room even while stepping down (or jumping up).
                int head=y==origin.y?origin.y+3:origin.y+1;
                for(int h=y+1;h<=head;h++)if(!clear(w.block(x,h,z)))return false;
                return true;
            }
            return false;
        }
        private boolean exits(Land w){
            int safe=0;
            for(int[] d:Blueprint.CARDINAL){
                for(int offset:LANDINGS)if(landing(w,d[0],d[1],offset)){
                    if(++safe>=2)return true;
                    break;
                }
            }
            trouble=lang.tr("Нет двух сухих выходов. Проверьте землю за краями площадки.",
                "Two dry exits required. Check the ground just outside the site.");
            return false;
        }
        // Carve only the inner three rows of a raised threshold. Never
        // change the neighbouring hillside, nor count this as a second
        // dry exit. Camp furniture, map and chest stand at least two
        // blocks to the side. The play area ends four rows before the edge.
        private int front(Land w){
            int x=origin.x,z=origin.z+plan.radius+1;
            for(int d=-1;d<=4;d++){
                Point p=new Point(x,origin.y-d,z);
                String id=w.at(p);
                if(clear(id))continue;
                if(d<2||p.y<w.bottom()||!SOIL.contains(id)||!w.solid(p))return 0;
                return d-1;
            }
            return 0;
        }
        private boolean checked(Land w){
            if(!exits(w)||!separated(w))return false;
            if(front(w)==stairs)return true;
            trouble=lang.tr("Высота подхода изменилась. Повторите осмотр.","Approach height changed. Survey the site again.");
            return false;
        }
        private boolean column(Land w,int dx,int dz,boolean building){
            int a=origin.x+dx,b=origin.z+dz,y=origin.y;
            int raw=w.surface(a,b);
            int top=ground(w,a,b,raw);
            if(top==Land.UNLOADED||top-y>4||y-top>MAX_FILL){
                trouble=lang.tr("Перепад высоты у ","Slope at ")+a+" "+b+lang.tr(" слишком большой."," is too steep.");return false;
            }
            int start=min(-1,top-y);
            for(int v=Monument.LOW;v<-1;v++)if(plan.at(dx,v,dz)!=null)start=min(start,v);
            int depth=abs(dx)<=1?stairs-(plan.radius-dz):0;
            start=min(start,depth>0?-depth-1:-2);
            int roof=raw-y;
            if(roof>MAX_ROOF){trouble=lang.tr("Над площадкой уже есть постройка.","An existing structure covers the site.");return false;}
            int maxY=max(roof,Monument.HIGH);
            for(int v=maxY;v>=start;v--){
                Point p=new Point(a,y+v,b);
                String old=w.at(p);
                Monument.Block next=v<=Monument.HIGH&&v>=Monument.LOW?plan.at(dx,v,dz):null;
                if(depth>0&&v<0&&v>=-depth)next=v==-depth?plan.step():null;
                String fill=next!=null?next.id:v>=0||depth>0&&v>-depth?"air":v<-2&&SOIL.contains(old)&&!old.equals("water")?old:plan.base;
                if(!SOIL.contains(old)&&!PLANTS.contains(old)||(!old.equals("air")&&w.container(p))||
                        manual&&(old.endsWith("_log")||old.endsWith("_leaves"))){
                    trouble=lang.tr("Занято • ","Occupied • ")+p.label()+" ("+old+lang.tr("). Строения и контейнеры не заменяются.","). Buildings and containers are protected.");return false;
                }
                if(next!=null&&(next.id.equals("chest")||Ritual.controller(fill)))fill="air";
                // Natural leaves already in a decorative canopy still need
                // the persistent state. Their block id alone is insufficient.
                if(old.equals(fill)&&!fill.equals("oak_leaves"))continue;
                if(building){
                    if(!w.decorate(p,fill,next==null?0:next.mode)){
                        trouble=lang.tr("Мир запретил изменение • ","World refused a change • ")+p.label();return false;
                    }
                    writes++;
                }else changes++;
            }
            return true;
        }
        boolean finish(Land w){
            if(w.archive().site(origin)!=null)return reject(w,lang.tr("На месте уже есть посвящение.","Site already dedicated."));
            Point box=origin.plus(plan.chest.x,0,plan.chest.z);
            if(!w.at(box).equals("air")||!w.at(origin).equals("air")&&!plan.camp)
                return reject(w,lang.tr("Центр или место сундука занято.","Center or chest site obstructed."));
            if(!plan.camp&&!w.decorate(origin,plan.layout.controller,plan.school))return reject(w,lang.tr("Не удалось установить алтарь.","Could not place the altar."));
            if(!w.stock(box,plan.supplies)){
                if(!plan.camp)w.place(origin,"air",0);
                return reject(w,lang.tr("Не удалось установить сундук.","Could not place the chest."));
            }
            Site s=w.archive().register(origin);
            if(plan.camp)s.set("camp",plan.type+1);
            else s.set("type",id);
            s.flag("natural",true);s.set("school",plan.school+1);s.set("entry",stairs);
            s.set("decor",plan.decorations());
            s.set("slab",origin.plus(plan.slab.x,0,plan.slab.z).toString());
            s.set("home",origin.plus(plan.home.x,0,plan.home.z).toString());
            s.set("guide",plan.civilian);
            if(!manual){
                Row r=w.archive().global(name);r.flag("done",true);
                r.set("origin","");r.set("cursor",0);r.set("pos",origin.toString());r.set("plan","");r.set("entry",0);
            }
            message(lang.tr("Готово • ","Built • ")+id+" • "+origin.label());return true;
        }
    }
}
