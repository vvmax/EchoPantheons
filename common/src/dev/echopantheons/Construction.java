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
    private static final int COLUMNS=32,CHANGES=103;
    private static final long NANOS=1600000;
    private final Map<String,Job> pending=new LinkedHashMap<>();
    private final Map<String,Preview> approvals=new HashMap<>();
    private static class Preview {
        String name,id;
        Point origin;
        long expires;
    }
    void queue(Regions.Slot slot){
        if(!pending.containsKey(slot.key))pending.put(slot.key,new Job(slot));
    }
    public int backlog(){return pending.size();}
    /** Both operator commands require level 2. A matching preview is local to
     * the requesting operator and can only be used once. */
    public String command(Land w,String user,String operation,String key,int x,int z,Consumer<String> report){
        if(w.dimension()!=0)return "Команда действует только в обычном мире.";
        if(abs((long)x)>29999920||abs((long)z)>29999920)return "За пределами мира.";
        Blueprint layout=Blueprint.get(key);
        if((layout==null||layout.rite.finale()||!w.rules().enabled(key))&&!key.matches("camp_[0-4]_[01]"))
            return "Укажите имя божества или мини-босса либо camp_0_0 … camp_4_1.";
        boolean preview=operation.equals("preview");
        if(!preview&&!operation.equals("build"))return "/epstructure preview <id> <x> <z>";
        String name="manual."+x+"."+z;
        if(pending.containsKey(name))return "На этом месте уже идёт проверка или строительство.";
        Preview permission=approvals.get(user);
        if(!preview){
            if(permission==null||!permission.name.equals(name)||!permission.id.equals(key)||permission.expires<w.now())
                return "Сначала выполните /epstructure preview "+key+" "+x+" "+z;
            approvals.remove(user);
        }else approvals.remove(user);
        Job job=new Job(user,name,key,x,z,preview,report);
        if(!job.ready(w))return "Площадка должна быть загружена целиком. Подойдите ближе.";
        if(!preview)job.confirmed=permission.origin;
        pending.put(name,job);
        return (preview?"Осматриваю":"Повторно проверяю")+" площадку "+x+" "+z+".";
    }
    public void tick(Land w){
        if(pending.isEmpty())return;
        long until=System.nanoTime()+NANOS;
        int n=min(6,pending.size());
        for(int i=0;i<n;i++){
            Iterator<Job> it=pending.values().iterator();
            Job job=it.next();it.remove();
            if(!job.ready(w)){
                if(job.manual)job.message("Строительство прервано. Не все чанки загружены.");
                // A fresh LOAD event will re-enqueue an unfinished natural site.
                continue;
            }
            boolean finished=job.advance(w,this,until);
            if(!finished)pending.put(job.name,job);
            if(job.columns>0||job.writes>0||System.nanoTime()>=until)return;
        }
    }

    private static final class Job {
        static final int SELECT=0,CHECK=1,BUILD=2;
        final boolean manual,preview;
        final Regions.Slot slot;
        final String name,user;
        final Consumer<String> callback;
        final int x,z;
        final long seed;
        String id;
        Monument plan;
        Point origin,confirmed;
        int stage,offset,columns,writes,exitMask,changes;
        long skipUntil;
        boolean water;
        String trouble;
        Job(Regions.Slot site){
            slot=site;name=site.key;x=site.x;z=site.z;seed=site.seed;
            user="";manual=preview=false;callback=null;
        }
        Job(String user,String name,String id,int x,int z,boolean preview,Consumer<String> report){
            this.x=x;this.z=z;this.name=name;this.user=user;this.preview=preview;this.id=id;
            seed=(x*731989L+z*73457L)^id.hashCode();
            manual=true;slot=null;callback=report;
        }
        boolean ready(Land w){
            int d=plan==null?21:plan.radius;
            for(int i=(x-d)>>4;i<=(x+d)>>4;i++)for(int j=(z-d)>>4;j<=(z+d)>>4;j++)
                if(!w.ready((i<<4)+8,(j<<4)+8))return false;
            return true;
        }
        void message(String text){if(callback!=null)callback.accept(text);}
        boolean reject(Land w,String reason){
            if(!manual){
                Row r=w.archive().global(name);
                r.flag("done",true);r.set("cursor",0);
            }
            message(reason);return true;
        }
        int surface(Land w,int a,int b){
            int y=w.surface(a,b);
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
                    origin=Point.parse(r.get("origin"));id=r.get("plan");plan=new Monument(id,seed);
                    stage=BUILD;offset=r.number("cursor");return true;
                }
            }
            int[] heights=new int[9];int i=0;
            for(int a=-1;a<=1;a++)for(int b=-1;b<=1;b++)heights[i++]=surface(w,x+a*6,z+b*6);
            Arrays.sort(heights);
            origin=new Point(x,heights[4],z);
            if(origin.y<w.bottom()+3||origin.y>w.ceiling()-Monument.HIGH-2){trouble="Мало места по высоте.";return false;}
            if(!manual){
                int group=Regions.chooseSchool(w,slot,w.climate(origin));
                if(group<0)return false;
                if(slot.kind<2){
                    for(int t=0;t<13&&!water;t++)for(int j=0;j<4;j++){
                        int d=t*3-18,e=(t%3+1)*6;
                        int a=x+(j%2==0?d:e*(j-2)),b=z+(j%2==0?e*(j-1):d);
                        int top=surface(w,a,b);
                        if(top!=Land.UNLOADED&&w.block(a,top-1,b).equals("water")){water=true;break;}
                    }
                }
                id=Regions.choose(w,slot,group,water);
                if(id.isEmpty())return false;
            }else if(confirmed!=null&&!confirmed.equals(origin)){
                trouble="Рельеф изменился. Повторите осмотр.";return false;
            }
            plan=new Monument(id,seed);
            int separation=plan.camp?44:plan.layout.rite.mini()?96:192;
            for(Site other:w.archive().near(origin,separation)){
                if(other.has("trail"))continue;
                int otherRadius=other.named()?other.scheme().radius:6;
                int safe=otherRadius+plan.radius+6;
                if(!manual&&other.found())safe=max(safe,separation);
                if(origin.distanceSq(other.pos)<safe*safe){
                    trouble="Рядом уже находится другое святилище или лагерь.";return false;
                }
            }
            stage=CHECK;
            return true;
        }
        boolean advance(Land w,Construction owner,long deadline){
            columns=writes=0;
            if(skipUntil>w.now())return false;
            if(stage==SELECT&&!select(w))return reject(w,trouble==null?"Здесь нельзя поставить строение.":trouble);
            if(stage==BUILD){
                for(Pilgrim p:w.players())if(!p.observer()&&abs(p.x()-x-.5)<=plan.radius+1&&abs(p.z()-z-.5)<=plan.radius+1
                    &&p.y()>=origin.y-6&&p.y()<=origin.y+Monument.HIGH){
                    if(manual&&offset==0)return reject(w,"Внутри площадки стоит игрок. Освободите её и повторите осмотр.");
                    skipUntil=w.now()+20;return false;
                }
            }
            int end=plan.side*plan.side;
            do{
                int a=offset%plan.side-plan.radius,b=offset/plan.side-plan.radius;
                if(plan.at(a,-1,b)!=null&&!column(w,a,b,stage==BUILD))return reject(w,trouble);
                offset++;columns++;
            }while(offset<end&&columns<COLUMNS&&writes<CHANGES&&System.nanoTime()<deadline);
            if(!manual&&stage==BUILD)w.archive().global(name).set("cursor",offset);
            if(offset<end)return false;
            if(stage==BUILD)return finish(w);
            if(Integer.bitCount(exitMask)<2)return reject(w,"Нет двух ровных выходов. Нужна более плоская площадка.");
            if(preview){
                Preview permit=new Preview();
                permit.id=id;permit.name=name;permit.origin=origin;permit.expires=w.now()+1200;
                owner.approvals.put(user,permit);
                message("Осмотр завершён • "+id+" • "+origin.label()+" • "+plan.side+" × "+plan.side+
                    " • изменений до "+(changes+2)+". В течение минуты доступно /epstructure build "+id+" "+x+" "+z);
                return true;
            }
            offset=0;stage=BUILD;
            if(!manual){
                Row r=w.archive().global(name);
                r.set("plan",id);r.set("origin",origin.toString());
            }
            return false;
        }
        private boolean column(Land w,int dx,int dz,boolean building){
            int a=x+dx,b=z+dz,y=origin.y;
            int top=surface(w,a,b);
            if(top==Land.UNLOADED||top-y>4||y-top>5){
                trouble="Перепад высоты у "+a+" "+b+" слишком большой.";return false;
            }
            if(abs(top-y)<=1){
                if(dx==0&&abs(dz)==plan.radius)exitMask|=dz<0?1:2;
                if(dz==0&&abs(dx)==plan.radius)exitMask|=dx<0?4:8;
            }
            int start=min(-1,top-y);
            for(int v=Monument.LOW;v<-1;v++)if(plan.at(dx,v,dz)!=null)start=min(start,v);
            start=min(start,-2);
            int roof=w.surface(a,b)-y;
            if(roof>24){trouble="Над площадкой уже есть постройка.";return false;}
            int maxY=max(roof,Monument.HIGH);
            for(int v=maxY;v>=start;v--){
                Point p=new Point(a,y+v,b);
                String old=w.at(p);
                Monument.Block next=v<=Monument.HIGH&&v>=Monument.LOW?plan.at(dx,v,dz):null;
                String fill=next!=null?next.id:v>=0?"air":v<-2&&SOIL.contains(old)&&!old.equals("water")?old:plan.base;
                if(!SOIL.contains(old)&&!PLANTS.contains(old)||(!old.equals("air")&&w.container(p))||
                        manual&&(old.endsWith("_log")||old.endsWith("_leaves"))){
                    trouble="Занято • "+p.label()+" ("+old+"). Строения и контейнеры не заменяются.";return false;
                }
                if(old.equals(fill))continue;
                if(next!=null&&(next.id.equals("chest")||Ritual.controller(fill)))fill="air";
                if(old.equals(fill))continue;
                if(building){
                    if(!w.decorate(p,fill,next==null?0:next.mode)){
                        trouble="Мир запретил изменение • "+p.label();return false;
                    }
                    writes++;
                }else changes++;
            }
            return true;
        }
        boolean finish(Land w){
            if(w.archive().site(origin)!=null)return reject(w,"На месте уже есть посвящение.");
            Point box=origin.plus(plan.chest.x,0,plan.chest.z);
            if(!w.at(box).equals("air")||!w.at(origin).equals("air")&&!plan.camp)
                return reject(w,"Центр или место сундука занято.");
            if(!plan.camp&&!w.decorate(origin,plan.layout.controller,plan.school))return reject(w,"Не удалось установить алтарь.");
            if(!w.stock(box,plan.supplies)){
                if(!plan.camp)w.place(origin,"air",0);
                return reject(w,"Не удалось установить сундук.");
            }
            Site s=w.archive().register(origin);
            if(plan.camp)s.set("camp",plan.type+1);
            else s.set("type",id);
            s.flag("natural",true);s.set("school",plan.school+1);
            s.set("slab",origin.plus(plan.slab.x,0,plan.slab.z).toString());
            s.set("home",origin.plus(plan.home.x,0,plan.home.z).toString());
            s.set("guide",plan.civilian);
            if(!manual){
                Row r=w.archive().global(name);r.flag("done",true);
                r.set("origin","");r.set("cursor",0);r.set("pos",origin.toString());r.set("plan","");
            }
            message("Готово • "+id+" • "+origin.label());return true;
        }
    }
}
