package dev.echopantheons;

import dev.echopantheons.Archive.*;
import dev.echopantheons.Blueprint.Cell;
import dev.echopantheons.Content.*;
import java.util.*;

/** Server-thread transaction. A preview never reserves materials or creates a creature. */
public final class Ritual {
    private Ritual(){}
    static String invalid(Pilgrim p){return p.tr("Алтарь недоступен. Подойдите к нему ещё раз.","Altar unavailable. Move closer and try again.");}
    public static final String LOCKED="Здесь уже идёт испытание.";
    static String locked(Pilgrim p){return p.tr(LOCKED,"A trial is already in progress here.");}
    private static final String[] PACKED={"type","seals","ready","clears","natural","started","owner","original"};
    public static boolean controller(String key){
        return key.equals("pantheon_altar")||key.equals("challenge_focus")||key.equals("runic_altar");
    }
    public static boolean usable(Pilgrim p,Site s){
        return s!=null&&s.named()&&!s.has("packing")&&p.world().dimension()==0&&p.reach(s.pos)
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
        if(!s.has("slab"))d.discover(s.id());
        else{
            Point marker=Point.parse(s.get("slab"));
            String state=w.at(marker);
            // Do not mistake an unloaded entrance for a lost inscription.
            if(!state.equals("unloaded")&&!state.equals("inscription")){
                // A house or a protected entrance never prevents recovery of the text.
                read(p,s);
                if(state.equals("air")&&s.found()&&!s.active()&&marker.distanceSq(pos)<=28*28
                        &&w.solid(marker.plus(0,-1,0))&&p.allowed(marker)
                        &&(!(w instanceof Land)||!((Land)w).container(marker)))
                    w.place(marker,"inscription",s.rite().kind.group+8);
            }
        }
        return s;
    }
    static void read(Pilgrim p,Site target){
        Profile d=p.data();
        if(target.rite().mini())d.flag("hint."+target.id(),true);
        if(!d.known(target.id()))Chime.DISCOVERY.send(p);
        d.discover(target.id());d.set("last."+target.id(),target.pos.toString());
        d.flag("visited."+target.pos,true);
    }
    public static String dedicate(Pilgrim p,Point pos,String id){
        Realm w=p.world();
        Blueprint bp=Blueprint.get(id);
        if(w.dimension()!=0||!p.reach(pos)||bp==null||!w.at(pos).equals(bp.controller))return invalid(p);
        if(!w.rules().enabled(id))return p.tr("Эта встреча отключена в настройках сервера.","This encounter is disabled in the server settings.");
        Site prior=w.archive().site(pos);
        if(prior!=null)return p.tr("У места уже есть посвящение.","This site is already dedicated.");
        boolean tablet=bp.controller.equals("pantheon_altar");
        if(tablet&&!p.hand().equals("dedication_tablet")&&!p.creative())return p.tr("Возьмите в руку табличку посвящения.","Hold a dedication tablet.");
        int group=bp.rite.kind.group,previous=w.mode(pos);
        if(previous!=group&&!w.place(pos,bp.controller,group))return p.tr("Не удалось изменить алтарь.","Could not change this altar.");
        if(w.archive().site(pos)!=null||!w.at(pos).equals(bp.controller)||w.mode(pos)!=group)return invalid(p);
        if(p.world().archive()!=w.archive()||p.world().dimension()!=0||!p.reach(pos)
                ||tablet&&!p.creative()&&!p.consume("dedication_tablet")){
            if(previous!=group)w.place(pos,bp.controller,previous);
            return invalid(p);
        }
        Site s=w.archive().register(pos);
        s.set("type",id);s.set("owner",p.id().toString());
        p.data().discover(id);
        visit(p,pos);
        Chime.ENTRY.send(p);
        return p.tr("Место посвящено • ","Site dedicated to ")+p.lang().mob(bp.rite.kind);
    }

    /** Item is a unique receipt. Redemption uses a world record so copied NBT cannot duplicate an imprint. */
    public static String pack(Pilgrim p,Site site){
        if(!usable(p,site))return invalid(p);
        if(site.active())return locked(p);
        if(!p.creative()&&site.has("owner")&&!site.get("owner").equals(p.id().toString()))
            return p.tr("Перенести посвящение может только его владелец.","Only the owner can move this altar.");
        boolean space=false;
        for(int i=0;i<36;i++)if(p.amount(i)==0){space=true;break;}
        if(!space)return p.tr("Освободите одно место для переноса алтаря.","Clear one inventory slot to move the altar.");
        Realm w=p.world();String block=site.scheme().controller;
        String ticket="shrine."+UUID.randomUUID();
        String tag=ticket+"|"+site.id()+"|"+site.number("seals");
        int mode=w.mode(site.pos);
        site.flag("packing",true);
        try{
            if(!w.place(site.pos,"air",0)||!w.at(site.pos).equals("air"))return p.tr("Разбор алтаря запрещён.","You cannot dismantle this altar here.");
            Row parcel=w.archive().global(ticket);
            for(String key:PACKED)parcel.set(key,site.get(key));
            if(p.give(block,1,tag)!=1){
                if(w.place(site.pos,block,mode))w.archive().remove(ticket);
                else{
                    p.data().set("recovery."+ticket,tag);clearSeals(w,site);w.archive().forget(site.pos);
                    return p.tr("Алтарь доступен в разделе «Награды» Летописи.","Collect your altar from Rewards in the Chronicle.");
                }
                return p.tr("Алтарь не удалось поместить в инвентарь.","Could not put the altar in your inventory.");
            }
            clearSeals(w,site);
            w.archive().forget(site.pos);
            return p.tr("Алтарь перенесён в инвентарь. Настройка и срок ожидания сохранены.","Altar packed. Its seals and remaining cooldown will carry over.");
        }finally{site.flag("packing",false);}
    }
    public static boolean portable(String tag){return tag.startsWith("shrine.")&&tag.length()<128;}
    static String label(String tag,Language lang){
        String[] parts=tag.split("\\|",-1);
        Roster.Kind kind=parts.length==3?Roster.ALL.get(parts[1]):null;
        return kind==null?"":"§6"+lang.mob(kind)+(!parts[2].equals("0")?lang.tr(" • печати установлены"," • seals installed"):"");
    }
    public static boolean validTicket(Realm w,Point pos,String block,String tag){
        if(w.dimension()!=0||w.archive().site(pos)!=null||!portable(tag))return false;
        String[] parts=tag.split("\\|",-1);
        if(parts.length!=3)return false;
        Row packed=w.archive().existing(parts[0]);
        if(packed==null||packed.redeeming||!packed.get("type").equals(parts[1])
                ||!Integer.toString(packed.number("seals")).equals(parts[2]))return false;
        Blueprint scheme=Blueprint.get(packed.get("type"));
        if(scheme==null||!scheme.controller.equals(block))return false;
        if(packed.has("seals"))for(Cell c:scheme.cells)
            if(c.role.equals("seal")&&claimed(w,pos,c.at(pos)))return false;
        return true;
    }
    public static boolean redeem(Realm w,Point pos,String block,String tag){
        if(!validTicket(w,pos,block,tag)||!w.at(pos).equals(block))return false;
        String[] parts=tag.split("\\|",-1);
        Row packed=w.archive().existing(parts[0]);
        Blueprint scheme=Blueprint.get(packed.get("type"));
        int group=scheme.rite.kind.group;
        // A block update may invoke another mod before the placement returns. Only
        // one caller may redeem this receipt, including during those callbacks.
        packed.redeeming=true;
        try{
            if(w.mode(pos)!=group&&!w.place(pos,block,group))return false;
            if(w.archive().existing(parts[0])!=packed||w.archive().site(pos)!=null
                    ||!w.at(pos).equals(block)||w.mode(pos)!=group)return false;
            Site s=w.archive().register(pos);
            for(String key:PACKED)s.set(key,packed.get(key));
            w.archive().remove(parts[0]);
            refresh(w,s);
            return true;
        }finally{packed.redeeming=false;}
    }
    /** Imprints belong to a position even if its controller chunk is sleeping. */
    private static boolean claimed(Realm w,Point owner,Point socket){
        for(Site other:w.archive().near(socket,9)){
            if(!other.attuned()||!other.named()||other.pos.equals(owner))continue;
            Cell c=other.scheme().relative(other.pos,socket);
            if(c!=null&&c.role.equals("seal"))return true;
        }
        return false;
    }
    private static void clearSeals(Realm w,Site s){
        if(!s.attuned())return;
        for(Cell c:s.scheme().cells)if(c.role.equals("seal")){
            Point q=c.at(s.pos);
            if(c.correct(w,q)&&!claimed(w,s.pos,q))w.place(q,c.block,0);
        }
    }
    public static void refresh(Realm w,Site s){
        if(!s.attuned())return;
        for(Cell c:s.scheme().cells)if(c.role.equals("seal")){
            Point p=c.at(s.pos);
            int mode=Roster.ALL.get(s.scheme().sockets[c.index]).group+1;
            if(c.correct(w,p)&&w.mode(p)!=mode&&!claimed(w,s.pos,p))w.place(p,c.block,mode);
        }
    }
    public static Map<String,Integer> sealPrice(Site s){
        Map<String,Integer> needs=new LinkedHashMap<>();
        for(String id:s.scheme().sockets)needs.put(id+"_seal",1);
        if(s.rite().finale())needs.put("convergence_lens",1);
        return needs;
    }
    public static String attune(Pilgrim p,Site site){
        if(!usable(p,site))return invalid(p);
        if(site.active())return locked(p);
        if(site.attuned())return p.tr("Печати уже установлены.","Seals already installed.");
        if(!p.world().rules().enabled(site.id()))
            return p.tr("Встреча отключена на сервере.","This encounter is disabled on this server.");
        Map<String,Integer> price=sealPrice(site);
        if(price.isEmpty())return p.tr("Этому алтарю печати не нужны.","This altar needs no seals.");
        for(Cell c:site.scheme().cells)if(c.role.equals("seal")){
            Point q=c.at(site.pos);
            if(!c.correct(p.world(),q)||!p.allowed(q))return p.tr("Нужно свободное гнездо • ","An empty socket is needed at ")+q.label();
            if(p.world().mode(q)!=0||claimed(p.world(),site.pos,q))return p.tr("Это гнездо уже используется • ","Socket already in use at ")+q.label();
        }
        if(!p.pay(price))return missing(p,price);
        site.set("seals",site.scheme().sockets.length);
        refresh(p.world(),site);
        Chime.SEAL.send(p);
        return p.tr("Печати установлены навсегда. Для повтора нужен только дар.","Seals installed permanently. Further summons only cost the offering.");
    }
    public static String missing(Pilgrim p,Map<String,Integer> price){
        StringJoiner issues=new StringJoiner(" • ");
        price.forEach((key,n)->{
            int count=p.count(key);
            if(count<n)issues.add(p.lang().item(key)+" "+count+"/"+n);
        });
        String text=issues.toString();
        return text.isEmpty()?p.tr("Проверьте предметы в инвентаре.","Check the items in your inventory."):p.tr("Не хватает • ","Missing items • ")+text;
    }
    public static boolean first(Site s){
        Rite r=s.rite();
        return s.found()&&!s.has("started")&&(r.has("tomb")||r.has("gong")||r.has("trial")
            ||r.has("sarcophagus")||r.has("sunjar")||r.has("veil"));
    }
    static final String STORM="storm_charm";
    static boolean weatherRite(Rite r){return r.has("rain")||r.has("storm");}
    static boolean dry(Realm w,Rite r){
        return weatherRite(r)&&!w.thunder()&&(!r.has("rain")||!w.raining());
    }
    static boolean pending(Pilgrim p,Site s){
        Profile d=p.data();
        return d.stormSite==s&&d.stormUntil>p.now();
    }
    /** The choice belongs to the player approving the extra cost. Another
     * user touching the same altar never inherits that charge or permission. */
    static String storm(Pilgrim p,Site s,boolean enable){
        if(!usable(p,s)||s.active()||!weatherRite(s.rite()))return invalid(p);
        Profile d=p.data();
        d.clearTool();
        if(!enable){d.clearStorm();return p.tr("Ждём погоды.","Waiting for weather.");}
        if(!dry(p.world(),s.rite()))return p.tr("Погода уже подходит.","The weather already fits.");
        if(!p.creative()&&p.count(STORM)<1)return p.tr("Нужен Знак грозы в сумке.","Bring a Storm Sign.");
        d.stormSite=s;d.stormUntil=p.now()+1200;
        return p.tr("Знак готов на минуту. Расход при успешном вызове.","Ready for one minute. Spent on a successful summon.");
    }
    public static Map<String,Integer> price(Pilgrim p,Site site){
        if(first(site))return Collections.emptyMap();
        Rite rite=site.rite();
        Map<String,Integer> selected=rite.prices.get(0);
        if(rite.prices.size()>1)for(Map<String,Integer> cost:rite.prices)
            if(p.plan(cost)!=null){selected=cost;break;}
        if(!dry(p.world(),rite)||!pending(p,site))return selected;
        Map<String,Integer> total=new LinkedHashMap<>(selected);
        total.put(STORM,1);
        return total;
    }
    public static String waitTime(Language lang,long ticks){
        long seconds=(Math.max(0,ticks)+19)/20;
        return seconds<60?seconds+lang.tr(" с","s"):(seconds/60)+lang.tr(" мин ","m ")+seconds%60+lang.tr(" с","s");
    }
    public static int start(Rite r){
        return r.has("night")?13000:r.has("dusk")?12000:r.has("noon")?5000:0;
    }
    public static int end(Rite r){
        return r.has("night")||r.has("dusk")?22999:r.has("noon")?7000:r.has("day")?11999:r.has("dawn")?2000:23999;
    }
    public static String window(Language lang,Rite r){
        String label=r.has("night")?lang.tr("Ночь","Night"):r.has("dusk")?lang.tr("Сумерки или ночь","Dusk or night"):r.has("noon")?lang.tr("Полдень","Noon"):
            r.has("day")?lang.tr("День","Day"):r.has("dawn")?lang.tr("Рассвет","Dawn"):lang.tr("Любое время","Any time");
        return label+(end(r)<23999?" "+start(r)+"–"+end(r):"")+
            (r.has("storm")?lang.tr(", гроза",", thunderstorm"):r.has("rain")?lang.tr(", дождь или гроза",", rain or storm"):r.has("clear")?lang.tr(", ясно",", clear skies"):"")+
            (r.has("open")?lang.tr(", открытое небо",", open sky"):r.has("roof")||r.has("scales")?lang.tr(", под крышей",", under a roof"):"");
    }

    public static final class Check {
        private final double x,y,z;
        private final Language lang;
        private final Integer level;
        private double[] distances;
        boolean more;
        Point next;
        Check(Pilgrim p,Integer level){
            x=p.x();y=p.y();z=p.z();lang=p.lang();this.level=level;
        }
        public final List<String> issues=new ArrayList<>();
        public final List<Point> highlight=new ArrayList<>();
        public Point spawn;
        public Map<String,Integer> cost=Collections.emptyMap();
        public boolean valid(){return issues.isEmpty();}
        public String status(){return valid()?lang.tr("Всё готово","Ready"):issues.get(0);}
        // Keep only the nearest 64 cells within the actual packet radius.
        // Ties preserve the stable order of the plan. Filter the layer first.
        void mark(Point p){
            if(level!=null&&p.y!=level)return;
            double distance=p.distanceSq(x,y,z);
            if(distance>256)return;
            int n=highlight.size();
            if(n==Page.MAX_MARKS&&distance>distances[n-1]){more=true;return;}
            if(highlight.contains(p))return;
            if(distances==null)distances=new double[Page.MAX_MARKS];
            if(n==Page.MAX_MARKS){
                more=true;
                if(distance>=distances[n-1])return;
                highlight.remove(--n);
            }
            int i=n;
            while(i>0&&distances[i-1]>distance){distances[i]=distances[i-1];i--;}
            distances[i]=distance;
            highlight.add(i,p);
        }
        void add(String message){issues.add(message);}
    }

    private static boolean overlap(Site a,Site b){
        long distance=a.pos.distanceSq(b.pos);
        if(a.rite().finale()||b.rite().finale()){
            // A portal is only an entrance. Its actual trial is in the Interworld.
            int space=a.scheme().radius+b.scheme().radius+12;
            return distance<(long)space*space;
        }
        int reach=Encounter.radius(a)+Encounter.radius(b);
        return distance<=(long)reach*reach;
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
        return preview(p,s,fromBook,null,null,null);
    }
    static Check layer(Pilgrim p,Site s,int offset){
        return preview(p,s,true,null,s.pos.y+offset,null);
    }
    private static Check preview(Pilgrim p,Site s,boolean fromBook,String reservation,Integer level,Point reserved){
        Check check=new Check(p,level);
        if(fromBook?!visible(p,s):!usable(p,s)){check.add(invalid(p));return check;}
        Realm w=p.world(); Rite r=s.rite();Blueprint bp=s.scheme();Point o=s.pos;
        check.cost=price(p,s);
        if(s.active()&&!s.get("active").equals(reservation)){check.add(locked(p));return check;}
        if(reservation==null&&r.finale()&&Passages.free(w)<0)check.add(p.tr("Четыре арены уже заняты. Подношение не требуется до освобождения места.","All four arenas are occupied. Keep your offering until one is free."));
        if(w.difficulty()==0)check.add(p.tr("На мирной сложности призыв отключён.","Rituals are disabled on Peaceful."));
        if(!w.rules().enabled(s.id()))check.add(p.tr("Встреча отключена на сервере.","This encounter is disabled on this server."));
        if(w.now()<s.time("ready"))check.add(p.tr("До следующей встречи ","Available again in ")+waitTime(p.lang(),s.time("ready")-w.now()));
        // Participants carry one active receipt. Use the actual join ranges
        // (including Thor's wider ring), not just the footprint of the floor.
        for(Site other:w.archive().near(o,2*Encounter.MAX_OUTDOOR_RADIUS))if(other.active()&&other.named()&&other!=s
                &&overlap(s,other)){
            check.add(p.tr("Слишком близко идёт другое испытание.","Another trial is in progress too close by."));break;
        }
        Map<String,int[]> counts=new LinkedHashMap<>();
        for(Cell c:bp.cells){
            int[] n=counts.computeIfAbsent(c.title(check.lang),t->new int[2]);
            n[1]++;
            Point target=c.at(o);
            if(c.correct(w,target))n[0]++;
            else check.mark(target);
            if(c.role.equals("seal")&&s.attuned()&&claimed(w,o,target)){
                check.mark(target);
                check.add(p.tr("Гнездо занято другим алтарём • ","A different altar owns this socket • ")+target.label());
            }
        }
        counts.forEach((key,n)->{if(n[0]!=n[1])check.add(key+" • "+n[0]+"/"+n[1]);});
        if(bp.sockets.length>0&&!s.attuned())check.add(p.tr("Сначала установите печати в гнёзда.","Install the seals in the sockets first."));
        if(!bp.tool.isEmpty()&&!p.hand().equals(bp.tool))check.add(p.tr("Нужно в руке • ","Hold in your main hand • ")+p.lang().item(bp.tool));
        conditions(w,s,check);
        puzzles(p,s,check);
        if(p.plan(check.cost)==null)check.add(missing(p,check.cost));
        floor(w,s,check,reserved);
        return check;
    }

    private static void conditions(Realm w,Site s,Check c){
        Rite r=s.rite();Point o=s.pos;int day=w.day();
        if(day<start(r)||day>end(r)){
            long wait=Math.floorMod(start(r)-day,24000);
            c.add(c.lang.tr("Нужно • ","Requires • ")+window(c.lang,r)+c.lang.tr(". До окна ",". Begins in ")+waitTime(c.lang,wait));
        }
        if(dry(w,r)&&!c.cost.containsKey(STORM)){
            if(r.has("storm"))c.add(c.lang.tr("Дождитесь грозы или примените Знак грозы.","Wait for a thunderstorm or use a Storm Sign."));
            else c.add(c.lang.tr("Нужен дождь, гроза или Знак грозы.","Wait for rain or use a Storm Sign."));
        }
        if(r.has("clear")&&(w.raining()||w.thunder()))c.add(c.lang.tr("Дождитесь ясной погоды.","Wait for clear skies."));
        if(r.has("open")&&!w.sky(o.plus(0,1,0)))c.add(c.lang.tr("Над центром закрыто небо.","Clear the sky above the centre."));
        if((r.has("roof")||r.has("scales"))&&w.sky(o.plus(0,1,0)))c.add(c.lang.tr("Постройте крышу над алтарём.","Build a roof over the altar."));
        if(r.has("oak")||r.has("water")){
            String id=r.has("oak")?"oak_log":"water";
            boolean found=false;
            outer:for(int x=-6;x<=6;x++)for(int z=-6;z<=6;z++)for(int y=-6;y<=6;y++)
                if(x*x+z*z+y*y<=36&&w.block(o.x+x,o.y+y,o.z+z).equals(id)
                        &&(r.has("oak")||w.source(o.x+x,o.y+y,o.z+z))){found=true;break outer;}
            if(!found)c.add(c.lang.tr("В радиусе 6 нужен ","Within 6 blocks place ")+(r.has("oak")?c.lang.tr("ствол дуба.","an oak log."):c.lang.tr("источник воды.","a water source.")));
        }
        if(r.has("sand")&&!w.desert(o)){
            int sand=0;
            for(int x=-7;x<=7;x++)for(int z=-7;z<=7;z++)if(w.block(o.x+x,o.y-1,o.z+z).equals("sand"))sand++;
            if(sand<16)c.add(c.lang.tr("Песок в основании • ","Sand in the floor • ")+sand+"/16");
        }
    }
    // A replacement rune is a blank, not the one the party activated. Keep
    // previews read-only. Replaying a sequence resumes at the first missing step.
    private static int sequence(Realm w,Site s,String role){
        int count=s.number("sequence");
        if(!role.equals("rune")&&!role.equals("statue")&&!role.equals("drums"))return count;
        for(int i=0;i<count;i++){
            Cell cell=s.scheme().find(role,i);
            if(cell==null)return i;
            Point q=cell.at(s.pos);
            if(!cell.correct(w,q)||!role.equals("drums")&&w.mode(q)!=i+1)return i;
        }
        return count;
    }
    // A drum's pitch and a gong's block state cannot tell a client whether
    // somebody has already played the required beat.
    static Cell instruction(Realm w,Site s){
        Rite r=s.rite();
        String role=r.has("runes")?"rune":r.has("statues")?"statue":r.has("drums")?"drums":"";
        if(!role.isEmpty())return s.scheme().find(role,sequence(w,s,role));
        if(s.number("sequence")<(r.has("gong")?3:1))return s.scheme().find("call",0);
        return null;
    }
    private static void puzzles(Pilgrim p,Site s,Check c){
        Rite r=s.rite();
        if(!sworn(p,s)||r.has("oath")&&!s.has("oath"))c.add(c.lang.tr("Примите одно условие Тюра.","Take one of Týr's oaths."));
        Cell step=instruction(p.world(),s);
        if(step!=null){
            c.next=step.at(s.pos);
            c.mark(c.next);
            if(step.role.equals("call")){
                if(r.has("gong"))c.add(c.lang.tr("Ударьте молотом по гонгу • ","Hit the gong with the hammer • ")+s.number("sequence")+"/3");
                else c.add(c.lang.tr("Сначала коснитесь • ","First touch • ")+step.title(c.lang));
            }else{
                int total=step.role.equals("drums")?3:4;
                String marker=step.role.equals("drums")?step.title(c.lang):
                    step.role.equals("rune")?c.lang.rune(step.index):c.lang.dir(step.index);
                c.add(c.lang.tr("Дальше • ","Next • ")+(step.index+1)+"/"+total+" • "+marker+" • "+c.next.label());
            }
        }
        if(r.has("vessel")&&!s.has("confirm"))c.add(c.lang.tr("Подтвердите разбивание ритуального сосуда.","Confirm that you want to break the jar."));
        if(r.has("tomb")||r.has("sarcophagus")||r.has("sunjar")||r.has("veil")||r.has("riddle"))
            if(!s.has("confirm"))c.add(c.lang.tr("Подтвердите действие на камне испытания.","Confirm the action at the Trial Stone."));
        int n=s.id().equals("susanoo")?8:r.has("cups")?4:r.has("scales")?2:r.has("flames")?1:0;
        int bits=n==0?0:arranged(p.world(),s,c);
        if(n>0&&Integer.bitCount(bits)<n)c.add(c.lang.tr("Распределите дар по чашам • ","Show the offering to the bowls • ")+Integer.bitCount(bits)+"/"+n);
        if(s.time("turn")>p.now())c.add(c.lang.tr("Зеркало ещё поворачивается.","The mirror is still turning."));
    }

    private static int arranged(Realm w,Site s,Check preview){
        int bits=0;
        for(Cell cell:s.scheme().cells){
            if(!markedBowl(cell.role))continue;
            Point q=cell.at(s.pos);
            int bit=1<<cell.index;
            if((s.number("arranged")&bit)!=0&&cell.correct(w,q)&&w.mode(q)==2)bits|=bit;
            else if(preview!=null)preview.mark(q);
        }
        return bits;
    }
    static boolean markedBowl(String role){
        return role.equals("rice")||role.equals("scale")||role.equals("cup")||role.equals("obol");
    }
    static boolean empty(String name){
        return name.equals("air")||name.equals("water")||name.equals("short_grass")
            ||name.equals("tall_grass")||name.equals("snow")||name.equals("fern");
    }
    // Identify the block that needs work. Under water this is the bottom,
    // never a correct water cell one or two blocks above it.
    static Point floorProblem(Blueprint.Terrain w,Point p,boolean stone){
        String id=w.at(p);
        if(stone)return id.equals("stone")||id.equals("stone_bricks")?null:p;
        for(int depth=0;depth<2&&id.equals("water");depth++){
            p=p.plus(0,-1,0);id=w.at(p);
        }
        return !id.equals("water")&&!id.equals("magma_block")&&!id.equals("cactus")&&
            !id.equals("campfire")&&!id.equals("soul_campfire")&&w.solid(p)?null:p;
    }
    private static void floor(Realm w,Site s,Check c,Point reserved){
        // Bounded by 33×33 even for a chief. Only called for an explicit preview/commit.
        Point origin=s.pos;Rite r=s.rite();
        int max=s.scheme().radius;
        int missing=0,unsafe=0;boolean unloaded=false;
        for(int x=-max;x<=max;x++)for(int z=-max;z<=max;z++){
            Point below=origin.plus(x,-1,z);
            if(!w.loaded(below)){
                unloaded=true;
                c.mark(below);
            }else{
                Point problem=floorProblem(w,below,r.finale());
                if(problem!=null){missing++;c.mark(problem);}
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
        if(unloaded)c.add(c.lang.tr("Часть арены не загружена.","Part of the arena is unloaded."));
        if(missing>0){
            String issue=r.finale()?c.lang.tr("Нет каменного основания","Missing stone floor"):c.lang.tr("Небезопасный пол","Unsafe floor");
            c.add(issue+" • "+missing+c.lang.tr(" бл. на Y="," blocks at Y=")+(origin.y-1)+
                (r.layout=='W'||r.has("pool")?c.lang.tr(". Проверьте и дно под водой.",". Check the bottom beneath the water too."):""));
        }
        if(unsafe>0)c.add(c.lang.tr("Освободите три блока высоты • занято ","Clear three blocks of headroom • ")+unsafe+c.lang.tr(" мест."," obstructions."));
        if(r.finale()){c.spawn=origin;return;}
        if(unloaded)return;
        // The entity itself now occupies the reserved spot. Only revalidate
        // the terrain there, never reserve another spot or summon twice.
        if(reserved!=null){
            if(clearBody(w,r.kind,reserved)&&(origin.distanceSq(reserved)<25||supported(w,r.kind,reserved)))c.spawn=reserved;
        }else c.spawn=landing(w,r.kind,origin,2,true);
        if(c.spawn==null)c.add(c.lang.tr(
            "Отойдите от центра и освободите место для появления существа.",
            "Step away from the centre and make room for the creature."));
    }
    private static boolean clearBody(Realm w,Roster.Kind kind,Point feet){
        int edge=(int)Math.ceil((kind.width-1)*.5);
        int height=(int)Math.ceil(kind.height+.04);
        for(int a=-edge;a<=edge;a++)for(int b=-edge;b<=edge;b++)for(int h=0;h<height;h++)
            if(!empty(w.at(feet.plus(a,h,b))))return false;
        return true;
    }
    private static boolean supported(Realm w,Roster.Kind kind,Point feet){
        int edge=(int)Math.ceil((kind.width-1)*.5);
        for(int a=-edge;a<=edge;a++)for(int b=-edge;b<=edge;b++){
            Point floor=feet.plus(a,-1,b);
            if(!w.loaded(floor)||floorProblem(w,floor,false)!=null)return false;
        }
        return true;
    }
    static Point landing(Realm w,Roster.Kind kind,Point center,int distance,boolean altar){
        for(int[] d:Blueprint.CARDINAL){
            Point feet=center.offset(d[0]*distance,d[1]*distance);
            if(clearBody(w,kind,feet)&&w.canArrive(kind,feet))return feet;
        }
        if(altar){
            Point above=center.plus(0,1,0);
            if(clearBody(w,kind,above)&&w.canArrive(kind,above))return above;
            // Thor and other wide bosses cannot fit between the controller
            // and its ring. Try the far side of the runes if the top is busy.
            // A pedestal or wind banner may also occupy the axis. The
            // original thunder altar validates only a 9x9 floor, so check
            // support separately before using a spot beyond its edge.
            for(int offset=0;offset<=2;offset+=2)for(int[] d:Blueprint.CARDINAL){
                Point outside=center.offset(d[0]*5-d[1]*offset,d[1]*5+d[0]*offset);
                if(clearBody(w,kind,outside)&&supported(w,kind,outside)&&w.canArrive(kind,outside))return outside;
            }
        }
        return null;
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
            if(created==null)return p.tr("Мир отклонил появление. Предметы сохранены.","The world refused the summon. You kept all items.");
            // Other server listeners can move a player or edit an arena during a spawn.
            // Revalidate the actual conditions at the commit point, without taking a second room.
            String changed=p.tr("Условия изменились. Подношение сохранено.","Conditions changed. You kept the offering.");
            if(p.world().archive()!=w.archive()||!key.toString().equals(s.get("active")))return changed;
            Check finalCheck=preview(p,s,false,key.toString(),null,checks.spawn);
            if(!finalCheck.valid()||!checks.spawn.equals(finalCheck.spawn)||!checks.cost.equals(finalCheck.cost)
                    ||!p.pay(checks.cost))return changed;
            paid=true;
            if(!s.rite().finale())Encounter.open(w,s,s.pos,key).bind(created.uid());
            if(!tool.isEmpty())p.damage(p.selected(),1);
            s.flag("started",true);
            s.set("startedAt",w.now());s.set("sponsor",p.id().toString());
            s.set("sequence",0);s.set("arranged",0);s.set("confirm","");
            reset(w,s,false);
            p.data().meet(s.id());
            if(p.data().stormSite==s)p.data().clearStorm();
            if(p.data().toolSite==s)p.data().clearTool();
            if(checks.cost.containsKey(STORM)&&p instanceof Hero){
                double x=s.pos.x+.5,y=s.pos.y+1,z=s.pos.z+.5;
                ((Hero)p).show(new Flourish(STORM,Flourish.STORM,w.now(),72,x,y,z,x,y+4.5,z));
            }
            if(s.rite().finale())Chime.START.send(p);
            return s.rite().finale()?p.tr("Врата откроются через 5 с. Нажмите на алтарь ещё раз.","The gate opens in 5s. Use the altar again."):p.tr("Испытание начато • ","Trial started • ")+p.lang().mob(s.rite().kind);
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

    public static String confirmation(Rite r){return confirmation(Language.RU,r);}
    static String confirmation(Language lang,Rite r){
        if(r.has("vessel"))return lang.tr("Разбить сосуд","Break the jar");
        if(r.has("tomb"))return lang.tr("Взять погребальный дар","Take the burial gift");
        if(r.has("sarcophagus"))return lang.tr("Снять печать","Break the seal");
        if(r.has("sunjar"))return lang.tr("Поднять сосуд","Lift the jar");
        if(r.has("veil"))return lang.tr("Снять завесу","Draw back the veil");
        if(r.has("riddle"))return lang.tr("Зажечь плиту","Light the tablet");
        return "";
    }
    public static String confirm(Pilgrim p,Site s){
        if(!usable(p,s)||s.active()||confirmation(s.rite()).isEmpty())return invalid(p);
        s.flag("confirm",true);
        return p.tr("Подтверждено. Дар будет списан только при начале.","Confirmed. The offering is consumed when the trial begins.");
    }
    public static String swear(Pilgrim p,Site s,int index){
        if(!usable(p,s)||!s.rite().has("oath")||index<0||index>=3)return invalid(p);
        if(!s.active()&&!s.has("oath"))s.set("oath",index+1);
        if(s.number("oath")!=index+1)return p.tr("Группа уже выбрала другое условие.","Your group has already chosen a different oath.");
        p.data().set("oath",s.pos+"."+s.get("oath")+"."+s.time("ready"));
        return p.tr("Принята клятва • ","Oath taken • ")+p.lang().oath(index);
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
        String block=w.at(p);
        boolean protect=!w.rules().breakDecor&&(block.equals("ritual_lamp")||block.equals("runestone")||block.endsWith("_marker"));
        for(Site s:w.archive().near(p,protect?33:13))if(s.named()&&(s.active()||s.attuned())){
            Cell cell=s.scheme().relative(s.pos,p);
            if(cell!=null&&cell.matches(block)&&(s.active()||cell.role.equals("seal")))return true;
            if(protect&&s.active()&&Monument.decoration(s,p,block))return true;
        }
        return false;
    }
    public static String touch(Pilgrim p,Point q){
        Realm w=p.world();
        if(w.dimension()!=0||!p.reach(q))return null;
        Site s=associated(w,q);
        String id=w.at(q);
        int mode=w.mode(q);
        Cell cell=s==null?null:s.scheme().relative(s.pos,q);
        String role=cell!=null&&cell.matches(id)?cell.role:"";
        if(s!=null&&s.active()&&(role.equals("cup")&&s.id().equals("sekhmet")||
            role.equals("fire")&&(s.id().equals("ra")||s.id().equals("hades"))))return Channel.use(p,s,cell,q,mode);
        if(id.equals("reflector")){
            Encounter raid=null;
            if(s!=null&&s.active()){
                raid=Encounter.resume(w,s.get("active"));
                if(raid==null||!raid.accepts(p.id())||!raid.involved(p))return p.tr("Идёт испытание.","Trial in progress.");
                if(!role.equals("mirror")||raid.record.number("reflector")!=cell.index+1||raid.record.has("returned"))
                    return p.tr("Зеркало не освещено.","The mirror has no light.");
            }
            if(s!=null&&s.time("turn")>w.now())return p.tr("Зеркало поворачивается.","The mirror is turning.");
            int next=(mode+1)%4;
            if(!w.place(q,id,next))return p.tr("Зеркало заело.","The mirror is stuck.");
            if(s!=null)s.set("turn",w.now()+6);
            if(raid!=null&&next==cell.mode){
                raid.record.flag("returned",true);raid.objective(p.id());
                Chime.GLASS.send(p);
                return p.tr("Солнце отражено","Sun reflected");
            }
            return p.tr("Поворот на 90° • ","Turned 90° • ")+p.lang().dir(next)+(cell!=null&&cell.mode==next?p.tr(" • к центру"," • facing centre"):"");
        }
        if(id.equals("ritual_lamp")){
            if(s!=null&&s.active())return p.tr("Светильник связан с испытанием.","This lamp is part of an active trial.");
            if(!w.place(q,id,1-mode))return p.tr("Светильник недоступен.","Lamp unavailable.");
            if(mode==0)Chime.FLARE.send(p);
            return mode==0?p.tr("Зажжён","Lit"):p.tr("Потушен","Extinguished");
        }
        if(id.equals("ritual_drum")&&p.crouching()&&(s==null||!s.active())){
            if(!w.place(q,id,1-mode)||!w.at(q).equals(id)||w.mode(q)!=1-mode)return p.tr("Барабан недоступен.","Drum unavailable.");
            if(role.equals("drums")&&s.number("sequence")>cell.index)s.set("sequence",cell.index);
            (mode==0?Chime.HIGH:Chime.LOW).send(p);
            return mode==0?p.tr("Высокий тон","High note"):p.tr("Низкий тон","Low note");
        }
        if(id.equals("water_bowl")&&(role.equals("pool")||role.isEmpty())&&p.hand().equals("water_bucket")){
            if(mode==1)return p.tr("Чаша полна.","Bowl already full.");
            if(!w.place(q,id,1)||!w.at(q).equals(id)||w.mode(q)!=1)return p.tr("Чашу нельзя наполнить.","Cannot fill the bowl.");
            if(!p.consume("water_bucket")){w.place(q,id,mode);return p.tr("Ведро недоступно.","Bucket unavailable.");}
            if(!p.creative())p.data().award(p,"bucket",1);
            Chime.OFFER.send(p);
            return p.tr("Чаша наполнена навсегда.","Bowl permanently filled.");
        }
        if(s==null||cell==null||role.isEmpty())return null;
        if(role.equals("seal")){
            String god=s.scheme().sockets[cell.index];
            return p.lang().mob(Roster.ALL.get(god))+" • "+(s.attuned()?p.tr("печать установлена","seal installed"):p.tr("установите все печати на алтаре","install all seals at the altar"));
        }
        if(s.active())return null;
        if(role.equals("pool"))return mode==1?p.tr("Вода в чаше есть.","This bowl holds water."):p.tr("Наполните чашу ведром воды.","Fill the bowl with a water bucket.");
        if(markedBowl(role)){
            String key=cell.offering();
            if(!p.hand().equals(key)&&!p.creative())return p.tr("Покажите чаше • ","Show the bowl • ")+p.lang().item(key);
            int bit=1<<cell.index;
            if(mode!=2&&(!w.place(q,id,2)||!cell.correct(w,q)||w.mode(q)!=2))
                return p.tr("Чаша недоступна.","Bowl unavailable.");
            if(mode!=2||(s.number("arranged")&bit)==0)Chime.OFFER.send(p);
            s.set("arranged",s.number("arranged")|bit);
            return p.tr("Размечено • ","Marked • ")+Integer.bitCount(arranged(w,s,null))+p.tr(". Списание при начале.",". Offering due at the start.");
        }
        if(role.equals("call")){
            // Keep the anvil usable for repairs once the signal has been given.
            if(s.rite().has("forge")&&s.has("sequence"))return null;
            if(s.rite().has("gong")&&!p.hand().equals("ritual_hammer"))return p.tr("Возьмите ритуальный молот.","Hold the Ritual Hammer.");
            int count=s.rite().has("gong")?3:1;
            int hits=Math.min(count,s.number("sequence")+1);
            (s.rite().has("gong")||s.rite().has("forge")?Chime.MALLET:s.rite().has("trial")?Chime.ENTRY:Chime.DRUM).send(p);
            s.set("sequence",hits);
            return p.tr("Сигнал • ","Signal • ")+hits+"/"+count+(hits==count?p.tr(". Вернитесь к камню испытания.",". Return to the Trial Stone."):"");
        }
        if(role.equals("rune")||role.equals("drums")||role.equals("statue")){
            int target=role.equals("drums")?3:4;
            int next=sequence(w,s,role);
            if(next>=target)return p.tr("Последовательность готова.","Sequence complete.");
            if(cell.index!=next||!cell.correct(w,q)){
                s.set("sequence",0);
                reset(w,s,false);
                return p.tr("Повторите порядок. Подношение не потрачено.","Try the sequence again. You kept the offering.");
            }
            if(!role.equals("drums")&&mode!=next+1&&(!w.place(q,id,next+1)
                    ||!cell.correct(w,q)||w.mode(q)!=next+1))
                return p.tr("Знак не изменился. Повторите касание.","The marker did not change. Try again.");
            s.set("sequence",next+1);
            (role.equals("drums")?(mode==0?Chime.LOW:Chime.HIGH):Chime.OFFER).send(p);
            String sound=role.equals("drums")?(mode==0?p.tr("Низкий","Low"):p.tr("Высокий","High")):role.equals("rune")?
                p.lang().rune(next):p.lang().dir(next);
            return sound+" • "+(next+1)+"/"+target;
        }
        return null;
    }
}
