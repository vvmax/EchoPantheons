package dev.echopantheons;

import dev.echopantheons.Archive.*;
import dev.echopantheons.Blueprint.Cell;
import dev.echopantheons.Content.*;
import java.util.*;

/** Server-thread transaction. A preview never reserves materials or creates a creature. */
public final class Ritual {
    private Ritual(){}
    public static final String INVALID="Алтарь недоступен. Подойдите к нему ещё раз.";
    public static final String LOCKED="Здесь уже идёт испытание.";
    private static final String[] PACKED={"type","seals","ready","clears","natural","started","owner","original"};
    public static boolean controller(String key){
        return key.equals("pantheon_altar")||key.equals("challenge_focus")||key.equals("runic_altar");
    }
    public static boolean usable(Pilgrim p,Site s){
        return s!=null&&s.named()&&p.world().dimension()==0&&p.reach(s.pos)
            &&p.world().archive().site(s.pos)==s&&p.world().at(s.pos).equals(s.scheme().controller);
    }
    public static Site visit(Pilgrim p,Point pos){
        Realm w=p.world();
        if(w.dimension()!=0||!p.reach(pos))return null;
        String id=w.at(pos);
        if(!controller(id))return null;
        Site s=w.archive().site(pos);
        if(s==null&&id.equals("runic_altar")){
            s=w.archive().register(pos);s.set("type","thor");
        }
        if(!usable(p,s))return null;
        if(s.rite().finale()&&!s.active()&&w.mode(pos)==6)w.place(pos,id,5);
        Profile d=p.data();
        d.set("last."+s.id(),pos.toString());
        if(s.found())d.flag("visited."+s.pos,true);
        // A missing entrance slab cannot strand a player without the instructions.
        if(!s.has("slab")||!w.at(Point.parse(s.get("slab"))).equals("inscription"))d.discover(s.id());
        return s;
    }
    public static String dedicate(Pilgrim p,Point pos,String id){
        Realm w=p.world();
        Blueprint bp=Blueprint.get(id);
        if(w.dimension()!=0||!p.reach(pos)||bp==null||!w.at(pos).equals(bp.controller))return INVALID;
        if(!w.rules().enabled(id))return "Эта встреча отключена в настройках сервера.";
        Site prior=w.archive().site(pos);
        if(prior!=null)return "У места уже есть посвящение.";
        boolean tablet=bp.controller.equals("pantheon_altar");
        if(tablet&&!p.hand().equals("dedication_tablet")&&!p.creative())return "Возьмите в руку табличку посвящения.";
        int group=bp.rite.kind.group;
        if(w.mode(pos)!=group&&!w.place(pos,bp.controller,group))return "Не удалось изменить алтарь.";
        if(tablet&&!p.creative()&&!p.consume("dedication_tablet"))return "Табличка недоступна.";
        Site s=w.archive().register(pos);
        s.set("type",id);s.set("owner",p.id().toString());
        p.data().discover(id);
        visit(p,pos);
        Chime.ENTRY.send(p);
        return "Место посвящено • "+bp.rite.kind.name;
    }

    /** Item is a unique receipt. Redemption uses a world record so copied NBT cannot duplicate an imprint. */
    public static String pack(Pilgrim p,Site site){
        if(!usable(p,site))return INVALID;
        if(site.active())return LOCKED;
        if(site.has("packing"))return INVALID;
        if(!p.creative()&&site.has("owner")&&!site.get("owner").equals(p.id().toString()))
            return "Перенести посвящение может только его владелец.";
        boolean space=false;
        for(int i=0;i<36;i++)if(p.amount(i)==0){space=true;break;}
        if(!space)return "Освободите одно место для переноса алтаря.";
        Realm w=p.world();String block=site.scheme().controller;
        String ticket="shrine."+UUID.randomUUID();
        String tag=ticket+"|"+site.id()+"|"+site.number("seals");
        int mode=w.mode(site.pos);
        site.flag("packing",true);
        try{
            if(!w.place(site.pos,"air",0)||!w.at(site.pos).equals("air"))return "Разбор алтаря запрещён.";
            Row parcel=w.archive().global(ticket);
            for(String key:PACKED)parcel.set(key,site.get(key));
            if(p.give(block,1,tag)!=1){
                if(w.place(site.pos,block,mode))w.archive().remove(ticket);
                else{
                    p.data().set("recovery."+ticket,tag);clearSeals(w,site);w.archive().forget(site.pos);
                    return "Алтарь доступен в разделе «Награды» Летописи.";
                }
                return "Алтарь не удалось поместить в инвентарь.";
            }
            clearSeals(w,site);
            w.archive().forget(site.pos);
            return "Алтарь перенесён в инвентарь. Настройка и срок ожидания сохранены.";
        }finally{site.flag("packing",false);}
    }
    public static boolean portable(String tag){return tag.startsWith("shrine.")&&tag.length()<128;}
    public static String label(String tag){
        String[] parts=tag.split("\\|",-1);
        Roster.Kind kind=parts.length==3?Roster.ALL.get(parts[1]):null;
        return kind==null?"":"§6"+kind.name+(!parts[2].equals("0")?" • печати установлены":"");
    }
    public static boolean validTicket(Realm w,Point pos,String block,String tag){
        if(w.dimension()!=0||w.archive().site(pos)!=null||!portable(tag))return false;
        String[] parts=tag.split("\\|",-1);
        if(parts.length!=3)return false;
        Row packed=w.archive().existing(parts[0]);
        if(packed==null||!packed.get("type").equals(parts[1]))return false;
        Blueprint scheme=Blueprint.get(packed.get("type"));
        return scheme!=null&&scheme.controller.equals(block);
    }
    public static boolean redeem(Realm w,Point pos,String block,String tag){
        if(!validTicket(w,pos,block,tag)||!w.at(pos).equals(block))return false;
        String[] parts=tag.split("\\|",-1);
        Row packed=w.archive().existing(parts[0]);
        Blueprint scheme=Blueprint.get(packed.get("type"));
        int group=scheme.rite.kind.group;
        if(w.mode(pos)!=group&&!w.place(pos,block,group))return false;
        Site s=w.archive().register(pos);
        for(String key:PACKED)s.set(key,packed.get(key));
        w.archive().remove(parts[0]);
        refresh(w,s);
        return true;
    }
    private static void clearSeals(Realm w,Site s){
        if(s.attuned())for(Cell c:s.scheme().cells)if(c.role.equals("seal")&&c.correct(w,c.at(s.pos)))
            w.place(c.at(s.pos),c.block,0);
    }
    public static void refresh(Realm w,Site s){
        if(!s.attuned())return;
        for(Cell c:s.scheme().cells)if(c.role.equals("seal")){
            Point p=c.at(s.pos);
            int mode=Roster.ALL.get(s.scheme().sockets[c.index]).group+1;
            if(c.correct(w,p)&&w.mode(p)!=mode)w.place(p,c.block,mode);
        }
    }
    public static Map<String,Integer> sealPrice(Site s){
        Map<String,Integer> needs=new LinkedHashMap<>();
        for(String id:s.scheme().sockets)needs.put(id+"_seal",1);
        if(s.rite().finale())needs.put("convergence_lens",1);
        return needs;
    }
    public static String attune(Pilgrim p,Site site){
        if(!usable(p,site))return INVALID;
        if(site.active())return LOCKED;
        if(site.attuned())return "Печати уже установлены.";
        Map<String,Integer> price=sealPrice(site);
        if(price.isEmpty())return "Этому алтарю печати не нужны.";
        for(Cell c:site.scheme().cells)if(c.role.equals("seal")){
            Point q=c.at(site.pos);
            if(!c.correct(p.world(),q)||!p.allowed(q))return "Нужно свободное гнездо • "+q.label();
            if(p.world().mode(q)!=0)return "Это гнездо уже используется • "+q.label();
        }
        if(!p.pay(price))return missing(p,price);
        site.set("seals",site.scheme().sockets.length);
        refresh(p.world(),site);
        Chime.SEAL.send(p);
        return "Печати установлены навсегда. Для повтора нужен только дар.";
    }
    public static String missing(Pilgrim p,Map<String,Integer> price){
        StringJoiner issues=new StringJoiner(" • ");
        price.forEach((key,n)->{
            int count=p.count(key);
            if(count<n)issues.add(Content.name(key)+" "+count+"/"+n);
        });
        String text=issues.toString();
        return text.isEmpty()?"Проверьте предметы в инвентаре.":"Не хватает • "+text;
    }
    public static boolean first(Site s){
        Rite r=s.rite();
        return s.found()&&!s.has("started")&&(r.has("tomb")||r.has("gong")||r.has("trial")
            ||r.has("sarcophagus")||r.has("sunjar")||r.has("veil"));
    }
    public static Map<String,Integer> price(Pilgrim p,Site site){
        if(first(site))return Collections.emptyMap();
        for(Map<String,Integer> cost:site.rite().prices)if(p.plan(cost)!=null)return cost;
        return site.rite().prices.get(0);
    }
    public static String waitTime(long ticks){
        long seconds=(Math.max(0,ticks)+19)/20;
        return seconds<60?seconds+" с":(seconds/60)+" мин "+seconds%60+" с";
    }
    public static int start(Rite r){
        return r.has("night")?13000:r.has("dusk")?12000:r.has("noon")?5000:0;
    }
    public static int end(Rite r){
        return r.has("night")||r.has("dusk")?22999:r.has("noon")?7000:r.has("day")?11999:r.has("dawn")?2000:23999;
    }
    public static String window(Rite r){
        String label=r.has("night")?"Ночь":r.has("dusk")?"Сумерки или ночь":r.has("noon")?"Полдень":
            r.has("day")?"День":r.has("dawn")?"Рассвет":"Любое время";
        return label+(end(r)<23999?" "+start(r)+"–"+end(r):"")+
            (r.has("storm")?", гроза":r.has("rain")?", дождь или гроза":r.has("clear")?", ясно":"")+
            (r.has("open")?", открытое небо":r.has("roof")||r.has("scales")?", под крышей":"");
    }

    public static final class Check {
        private final Point reader;
        Check(Pilgrim p){reader=p.pos();}
        public final List<String> issues=new ArrayList<>();
        public final List<Point> highlight=new ArrayList<>();
        public Point spawn;
        public Map<String,Integer> cost=Collections.emptyMap();
        public boolean valid(){return issues.isEmpty();}
        public String status(){return valid()?"Всё готово":issues.get(0);}
        void mark(Point p){if(highlight.size()<64&&reader.distanceSq(p)<289&&!highlight.contains(p))highlight.add(p);}
        void add(String message){issues.add(message);}
    }

    public static Check preview(Pilgrim p,Site s){
        return preview(p,s,false);
    }
    static boolean visible(Pilgrim p,Site s){
        return s!=null&&s.named()&&!s.active()&&p.world().dimension()==0&&p.distance(s.pos)<=256
            &&p.world().archive().site(s.pos)==s&&p.world().at(s.pos).equals(s.scheme().controller);
    }
    /** The larger radius only permits read-only blueprints, never a remote start. */
    static Check preview(Pilgrim p,Site s,boolean fromBook){
        Check check=new Check(p);
        if(fromBook?!visible(p,s):!usable(p,s)){check.add(INVALID);return check;}
        Realm w=p.world(); Rite r=s.rite();Blueprint bp=s.scheme();Point o=s.pos;
        check.cost=price(p,s);
        if(s.active()){check.add(LOCKED);return check;}
        if(r.finale()&&Passages.free(w)<0)check.add("Четыре арены уже заняты. Подношение не требуется до освобождения места.");
        if(w.difficulty()==0)check.add("На мирной сложности призыв отключён.");
        if(!w.rules().enabled(s.id()))check.add("Встреча отключена на сервере.");
        if(w.now()<s.time("ready"))check.add("До следующей встречи "+waitTime(s.time("ready")-w.now()));
        for(Site other:w.archive().near(o,56))if(other.active()&&other.named()&&other!=s
                &&o.distanceSq(other.pos)<Math.pow(other.scheme().radius+bp.radius+12,2)){
            check.add("Слишком близко идёт другое испытание.");break;
        }
        Map<String,int[]> counts=new LinkedHashMap<>();
        for(Cell c:bp.cells){
            int[] n=counts.computeIfAbsent(c.title(),t->new int[2]);
            n[1]++;
            Point target=c.at(o);
            if(c.correct(w,target))n[0]++;
            else check.mark(target);
        }
        counts.forEach((key,n)->{if(n[0]!=n[1])check.add(key+" • "+n[0]+"/"+n[1]);});
        if(bp.sockets.length>0&&!s.attuned())check.add("Сначала установите печати в гнёзда.");
        if(!bp.tool.isEmpty()&&!p.hand().equals(bp.tool))check.add("Нужно в руке • "+Content.name(bp.tool));
        conditions(w,s,check);
        puzzles(p,s,check);
        if(p.plan(check.cost)==null)check.add(missing(p,check.cost));
        floor(w,s,check);
        return check;
    }

    private static void conditions(Realm w,Site s,Check c){
        Rite r=s.rite();Point o=s.pos;int day=w.day();
        if(day<start(r)||day>end(r)){
            long wait=Math.floorMod(start(r)-day,24000);
            c.add("Нужно • "+window(r)+". До окна "+waitTime(wait));
        }
        if(r.has("storm")&&!w.thunder())c.add("Дождитесь грозы. Обычного дождя мало.");
        if(r.has("rain")&&!w.raining()&&!w.thunder())c.add("Нужен дождь или гроза.");
        if(r.has("clear")&&(w.raining()||w.thunder()))c.add("Дождитесь ясной погоды.");
        if(r.has("open")&&!w.sky(o.plus(0,1,0)))c.add("Над центром закрыто небо.");
        if((r.has("roof")||r.has("scales"))&&w.sky(o.plus(0,1,0)))c.add("Постройте крышу над алтарём.");
        if(r.has("oak")||r.has("water")){
            String id=r.has("oak")?"oak_log":"water";
            boolean found=false;
            outer:for(int x=-6;x<=6;x++)for(int z=-6;z<=6;z++)for(int y=-2;y<=3;y++)
                if(x*x+z*z+y*y<=36&&w.block(o.x+x,o.y+y,o.z+z).equals(id)){found=true;break outer;}
            if(!found)c.add("В радиусе 6 нужен "+(r.has("oak")?"ствол дуба.":"источник воды."));
        }
        if(r.has("sand")&&!w.desert(o)){
            int sand=0;
            for(int x=-7;x<=7;x++)for(int z=-7;z<=7;z++)if(w.block(o.x+x,o.y-1,o.z+z).equals("sand"))sand++;
            if(sand<16)c.add("Песок в основании • "+sand+"/16");
        }
    }
    private static void puzzles(Pilgrim p,Site s,Check c){
        Rite r=s.rite();
        if(!sworn(p,s)||r.has("oath")&&!s.has("oath"))c.add("Примите одно условие Тюра.");
        if(r.has("runes")&&s.number("sequence")<4)c.add("Руны по сторонам света • вода, перо, зверь, человек.");
        if(r.has("drums")&&s.number("sequence")<3)c.add("Сыграйте ритм • низкий, высокий, низкий.");
        if(r.has("statues")&&s.number("sequence")<4)c.add("Поверните чаши • север, восток, юг, запад.");
        if(r.has("gong")&&s.number("sequence")<3)c.add("Трижды ударьте молотом по гонгу.");
        if((r.has("bell")||r.has("drum")||r.has("basket")||r.has("forge"))&&!s.has("sequence"))
            c.add("Сначала коснитесь • "+s.scheme().find("call",0).title());
        if(r.has("vessel")&&!s.has("confirm"))c.add("Подтвердите разбивание ритуального сосуда.");
        if(r.has("tomb")||r.has("sarcophagus")||r.has("sunjar")||r.has("veil")||r.has("riddle"))
            if(!s.has("confirm"))c.add("Подтвердите действие на камне испытания.");
        int n=s.id().equals("susanoo")?8:r.has("cups")?4:r.has("scales")?2:r.has("flames")?1:0;
        int bits=s.number("arranged");
        if(n>0&&Integer.bitCount(bits)<n)c.add("Распределите дар по чашам • "+Integer.bitCount(bits)+"/"+n);
        if(s.time("turn")>p.now())c.add("Зеркало ещё поворачивается.");
    }

    private static boolean empty(String name){
        return name.equals("air")||name.equals("water")||name.equals("short_grass")
            ||name.equals("tall_grass")||name.equals("snow")||name.equals("fern");
    }
    private static boolean safeFloor(Realm w,Point p,boolean stone){
        String id=w.at(p);
        if(stone)return id.equals("stone")||id.equals("stone_bricks");
        if(id.equals("water")){
            for(int i=1;i<=2;i++){
                Point q=p.plus(0,-i,0);
                if(!w.at(q).equals("water"))return w.solid(q);
            }
            return false;
        }
        return !id.equals("magma_block")&&!id.equals("cactus")&&!id.equals("campfire")&&w.solid(p);
    }
    private static void floor(Realm w,Site s,Check c){
        // Bounded by 33×33 even for a chief. Only called for an explicit preview/commit.
        Point origin=s.pos;Rite r=s.rite();
        int max=s.scheme().radius;
        int missing=0,unsafe=0;boolean unloaded=false;
        for(int x=-max;x<=max;x++)for(int z=-max;z<=max;z++){
            Point below=origin.plus(x,-1,z);
            if(!w.loaded(below)){
                unloaded=true;
                c.mark(below);
            }else if(!safeFloor(w,below,r.finale())){
                missing++;
                c.mark(below);
            }
            // Solid arena furniture is permitted. Each entrance needs clear headroom.
            if(r.finale()||r.mini()||Math.abs(x)<=2&&Math.abs(z)<=2){
                for(int y=0;y<3;y++){
                    Point p=origin.plus(x,y,z);
                    if(empty(w.at(p))||s.scheme().relative(origin,p)!=null)continue;
                    if(!r.finale()&&Math.max(Math.abs(x),Math.abs(z))>3){
                        if(r.has("pillars")||r.has("grove")||r.has("columns")||w.at(p).equals("inscription"))continue;
                    }
                    c.mark(p);unsafe++;break;
                }
            }
        }
        if(unloaded)c.add("Часть арены не загружена.");
        if(missing>0)c.add((r.finale()?"Нет каменного основания":"Небезопасный пол")+" • "+missing+" бл. на Y="+(origin.y-1));
        if(unsafe>0)c.add("Освободите три блока высоты • занято "+unsafe+" мест.");
        if(r.finale()){c.spawn=origin;return;}
        int gap=(int)Math.ceil(r.kind.height);
        for(int[] d:Blueprint.CARDINAL){
            Point feet=origin.offset(d[0]*2,d[1]*2);
            boolean fits=true;
            int edge=r.kind.width>1f?1:0;
            for(int a=-edge;a<=edge;a++)for(int b=-edge;b<=edge;b++)for(int h=0;h<gap;h++)
                if(!empty(w.at(feet.plus(a,h,b))))fits=false;
            if(fits){c.spawn=feet;break;}
        }
        if(c.spawn==null){
            boolean free=true;
            for(int x=-1;x<=1;x++)for(int z=-1;z<=1;z++)for(int y=1;y<=gap;y++)
                if(!empty(w.at(origin.plus(x,y,z))))free=false;
            if(free)c.spawn=origin.plus(0,1,0);
            else c.add("Освободите место появления рядом с центром.");
        }
    }

    /** The lock is visible to reentrant callbacks. The post-spawn payment scans slots again. */
    public static String begin(Pilgrim p,Site s){
        Check checks=preview(p,s);
        if(!checks.valid())return checks.status();
        Realm w=p.world();
        UUID key=UUID.randomUUID();
        String tool=s.scheme().tool;
        s.set("active",key.toString());
        Realm.Arrival created=null;
        boolean paid=false;
        try{
            created=w.summon(s,checks.spawn,key,p);
            if(created==null)return "Мир отклонил появление. Предметы сохранены.";
            if(p.world().archive()!=w.archive()||!usable(p,s)||!key.toString().equals(s.get("active"))||(!tool.isEmpty()&&!p.hand().equals(tool))
                    ||!p.pay(checks.cost))return "Условия изменились. Подношение сохранено.";
            paid=true;
            if(!s.rite().finale())Encounter.open(w,s,s.pos,key);
            if(!tool.isEmpty())p.damage(p.selected(),1);
            s.flag("started",true);
            s.set("startedAt",w.now());s.set("sponsor",p.id().toString());
            s.set("sequence",0);s.set("arranged",0);s.set("confirm","");
            reset(w,s,false);
            p.data().meet(s.id());
            if(s.rite().finale())Chime.START.send(p);
            return s.rite().finale()?"Врата откроются через 5 с. Нажмите на алтарь ещё раз.":"Испытание начато • "+s.rite().kind.name;
        }finally{
            if(!paid){
                if(key.toString().equals(s.get("active")))s.set("active","");
                if(created!=null)created.cancel();
            }
        }
    }
    public static void reset(Realm w,Site s,boolean finished){
        for(Cell cell:s.scheme().cells){
            Point q=cell.at(s.pos);
            if(!w.at(q).equals(cell.block))continue;
            String role=cell.role;
            if(role.equals("mirror")&&finished&&w.mode(q)!=cell.mode)w.place(q,cell.block,cell.mode);
            if(role.equals("dark")&&finished||role.equals("fire")&&finished)w.place(q,cell.block,1);
            if(role.equals("cup"))w.place(q,cell.block,finished?0:2);
            if(role.equals("obol")||role.equals("rice")||role.equals("scale")||role.equals("rune")
                    ||role.equals("statue"))w.place(q,cell.block,0);
        }
    }

    public static String confirmation(Rite r){
        if(r.has("vessel"))return "Разбить сосуд";
        if(r.has("tomb"))return "Взять погребальный дар";
        if(r.has("sarcophagus"))return "Снять печать";
        if(r.has("sunjar"))return "Поднять сосуд";
        if(r.has("veil"))return "Снять завесу";
        if(r.has("riddle"))return "Зажечь плиту";
        return "";
    }
    public static String confirm(Pilgrim p,Site s){
        if(!usable(p,s)||s.active()||confirmation(s.rite()).isEmpty())return INVALID;
        s.flag("confirm",true);
        return "Подтверждено. Дар будет списан только при начале.";
    }
    public static String swear(Pilgrim p,Site s,int index){
        if(!usable(p,s)||!s.rite().has("oath")||index<0||index>=3)return INVALID;
        if(!s.active()&&!s.has("oath"))s.set("oath",index+1);
        if(s.number("oath")!=index+1)return "Группа уже выбрала другое условие.";
        p.data().set("oath",s.pos+"."+s.get("oath")+"."+s.time("ready"));
        return "Принята клятва • "+Blueprint.OATHS[index];
    }
    public static boolean sworn(Pilgrim p,Site s){
        return !s.rite().has("oath")||(s.pos+"."+s.get("oath")+"."+s.time("ready")).equals(p.data().get("oath"));
    }
    public static Site associated(Realm w,Point q){
        Site chosen=null;
        long distance=Long.MAX_VALUE;
        if(w.dimension()!=0)return null;
        for(Site s:w.archive().near(q,13))if(s.named()&&s.scheme().relative(s.pos,q)!=null){
            long d=s.pos.distanceSq(q);
            if((chosen==null||s.active()&&!chosen.active()||s.active()==chosen.active()&&d<distance)
                    &&w.at(s.pos).equals(s.scheme().controller)){chosen=s;distance=d;}
        }
        return chosen;
    }
    public static boolean fixed(Realm w,Point p){
        if(w.dimension()!=0)return false;
        Site s=associated(w,p);
        if(s==null)return false;
        Cell cell=s.scheme().relative(s.pos,p);
        return s.active()||cell.role.equals("seal")&&s.attuned();
    }
    public static String touch(Pilgrim p,Point q){
        Realm w=p.world();
        if(w.dimension()!=0||!p.reach(q))return null;
        Site s=associated(w,q);
        String id=w.at(q);
        int mode=w.mode(q);
        Cell cell=s==null?null:s.scheme().relative(s.pos,q);
        String role=cell!=null&&cell.block.equals(id)?cell.role:"";
        if(s!=null&&s.active()&&(role.equals("cup")&&s.id().equals("sekhmet")||
            role.equals("fire")&&(s.id().equals("ra")||s.id().equals("hades"))))return Channel.use(p,s,cell,q,mode);
        if(id.equals("reflector")){
            Encounter raid=null;
            if(s!=null&&s.active()){
                raid=Encounter.resume(w,s.get("active"));
                if(raid==null||!raid.accepts(p.id())||!raid.involved(p))return "Идёт испытание.";
                if(!role.equals("mirror")||raid.record.number("reflector")!=cell.index+1||raid.record.has("returned"))
                    return "Зеркало не освещено.";
            }
            if(s!=null&&s.time("turn")>w.now())return "Зеркало поворачивается.";
            int next=(mode+1)%4;
            if(!w.place(q,id,next))return "Зеркало заело.";
            if(s!=null)s.set("turn",w.now()+6);
            if(raid!=null&&next==cell.mode){
                raid.record.flag("returned",true);raid.objective(p.id());
                Chime.GLASS.send(p);
                return "Солнце отражено";
            }
            return "Поворот на 90° • "+Blueprint.DIR[next]+(cell!=null&&cell.mode==next?" • к центру":"");
        }
        if(id.equals("ritual_lamp")){
            if(s!=null&&s.active())return "Светильник связан с испытанием.";
            if(!w.place(q,id,1-mode))return "Светильник недоступен.";
            if(mode==0)Chime.FLARE.send(p);
            return mode==0?"Зажжён":"Потушен";
        }
        if(id.equals("ritual_drum")&&p.crouching()&&(s==null||!s.active())){
            if(!w.place(q,id,1-mode))return "Барабан недоступен.";
            (mode==0?Chime.HIGH:Chime.LOW).send(p);
            return mode==0?"Высокий тон":"Низкий тон";
        }
        if(id.equals("water_bowl")&&(role.equals("pool")||role.isEmpty())&&p.hand().equals("water_bucket")){
            if(mode==1)return "Чаша полна.";
            if(!w.place(q,id,1))return "Чашу нельзя наполнить.";
            if(!p.consume("water_bucket")){w.place(q,id,mode);return "Ведро недоступно.";}
            if(!p.creative())p.data().award(p,"bucket",1);
            Chime.OFFER.send(p);
            return "Чаша наполнена навсегда.";
        }
        if(s==null||cell==null||role.isEmpty())return null;
        if(role.equals("seal")){
            String god=s.scheme().sockets[cell.index];
            return Roster.ALL.get(god).name+" • "+(s.attuned()?"печать установлена":"установите все печати на алтаре");
        }
        if(s.active())return null;
        if(role.equals("pool"))return mode==1?"Вода в чаше есть.":"Наполните чашу ведром воды.";
        if(role.equals("rice")||role.equals("scale")||role.equals("cup")||role.equals("obol")){
            String key=role.equals("rice")?"rice_drink":role.equals("scale")?(cell.index==0?"feather":"ritual_scarab"):
                role.equals("obol")?"obol":"red_grain_drink";
            if(!p.hand().equals(key)&&!p.creative())return "Покажите чаше • "+Content.name(key);
            int bit=1<<cell.index;
            if(mode!=2&&!w.place(q,id,2))return "Чаша недоступна.";
            if((s.number("arranged")&bit)==0)Chime.OFFER.send(p);
            s.set("arranged",s.number("arranged")|bit);
            return "Размечено • "+Integer.bitCount(s.number("arranged"))+". Списание при начале.";
        }
        if(role.equals("call")){
            if(s.rite().has("gong")&&!p.hand().equals("ritual_hammer"))return "Возьмите ритуальный молот.";
            int count=s.rite().has("gong")?3:1;
            int hits=Math.min(count,s.number("sequence")+1);
            (s.rite().has("gong")?Chime.MALLET:Chime.DRUM).send(p);
            s.set("sequence",hits);
            return "Сигнал • "+hits+"/"+count+(hits==count?". Вернитесь к камню испытания.":"");
        }
        if(role.equals("rune")||role.equals("drums")||role.equals("statue")){
            int target=role.equals("drums")?3:4;
            int next=s.number("sequence");
            if(next>=target)return "Последовательность готова.";
            if(cell.index!=next||!cell.correct(w,q)){
                s.set("sequence",0);
                reset(w,s,false);
                return "Повторите порядок. Подношение не потрачено.";
            }
            if(!role.equals("drums"))w.place(q,id,next+1);
            s.set("sequence",next+1);
            (role.equals("drums")?(mode==0?Chime.LOW:Chime.HIGH):Chime.OFFER).send(p);
            String sound=role.equals("drums")?(mode==0?"Низкий":"Высокий"):role.equals("rune")?
                Blueprint.RUNES[next]:Blueprint.DIR[next];
            return sound+" • "+(next+1)+"/"+target;
        }
        return null;
    }
}
