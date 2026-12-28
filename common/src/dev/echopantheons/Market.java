package dev.echopantheons;

import dev.echopantheons.Archive.*;
import dev.echopantheons.Roster.Kind;
import java.util.*;

/** A trade is selected by ordinal in the current server-authored page.
 * Prices, the day and the destination of a guide are always rechecked. */
public final class Market {
    private Market(){}
    public interface Contact {
        Kind species();
        Life life();
        boolean near(Pilgrim player);
        void present(Pilgrim player);
        default void receive(Pilgrim player,boolean guide){present(player);}
        void lead(Point destination);
        double x();double y();double z();
    }
    static boolean social(Kind k){
        return k.rank.equals("mob")&&!k.temper.equals("hostile")&&!k.id.equals("nile_crocodile");
    }
    static boolean available(Contact c,Pilgrim p){
        if(c==null||!p.alive()||p.observer()||!social(c.species())||c.life().helper()||!c.near(p))return false;
        Life l=c.life();
        return l.home==null||Ecology.occupied(p.world(),l.home,l.room,l.ticket);
    }
    static final class Offer {
        String item,label,tag="";
        final Map<String,Integer> price;
        final int quantity,max;
        final boolean guide;
        private final Language lang;
        Offer(Language lang,String cost,String id,int n,int cap,boolean lead){
            this.lang=lang;this.item=id;price=Content.cost(cost);quantity=n;max=cap;guide=lead;
            label=item.isEmpty()?lang.tr("Показать дорогу","Show the way"):lang.item(id)+(n>1?" ×"+n:"");
        }
        String text(int left){
            return (price.isEmpty()?"":lang.describe(price)+" → ")+label+(guide&&item.isEmpty()?"":"  ·  "+left+"/"+max);
        }
    }
    static final class Counter {
        final List<Offer> goods=new ArrayList<>(8);
        String greeting;
        private final long day;
        private final Life life;
        private final Site home;
        private final Contact c;
        private final Pilgrim p;
        Counter(Contact contact,Pilgrim buyer){
            c=contact;p=buyer;life=c.life();
            day=p.now()/24000;
            home=life.home==null?null:p.world().archive().site(life.home);
            String kind=c.species().id;
            switch(kind){
                case "satyr":
                case "dvergr_smith":
                    if(kind.equals("satyr")){
                        greeting=p.tr("Не спеши срубать оливу. Сначала собери плоды, затем забери саженец из ствола.","Let the olives ripen first. Pick the fruit, then take the sapling from the trunk.");
                        add("wheat:4","travel_ration",1,4);
                    }else{
                        greeting=p.tr("Пока дружинник прячет грудь за щитом, обойди его сбоку. Пыль с рунических ворот оставь мне.","When the warrior raises his shield, circle behind him. Save me some dust from the rune gate.");
                        add("iron_ingot:4","mail_scrap",2,4);
                        add("rune_dust:2","iron_ingot",1,4);
                    }
                    Offer clue=page();
                    if(clue!=null)goods.add(clue);
                    for(String crop:new String[]{"rice_seed","cucumber_seed","flax_seed","olive_sapling"})add("emerald",crop,2,4);
                    break;
                case "domovoy":
                    greeting=p.tr("Поставь дубовый идол поодаль от алтаря. Поднеси к нему жетон, и у дома будет свой хранитель.","Put an Oak Idol away from the altar. Bring it my sign and your home will have a guardian.");
                    if(home!=null&&home.has("house")){
                        greeting=p.tr("Кузовок ниток готов раз в сутки. Из четырёх ниток и пшеницы получатся полосы льна.","My basket of thread is ready once a day. Four strings and some wheat make strips of linen.");
                        if(home.get("owner").equals(p.id().toString()))
                            add("","string",1+(int)((home.pos.hashCode()^day)&1),1);
                        else greeting=p.tr("Здесь я храню припасы для хозяина дома.","I keep these supplies for the owner.");
                    }else{
                        add("bread:2","home_token",1,1);
                        direction("bread",p.tr("Показать припасы","Find supplies"));
                    }
                    break;
                case "polevik":
                    greeting=p.tr("Когда солнце в зените, от полудницы спасёт навес. Посеешь лён у воды, будет нить.","A shelter keeps Lady Midday away when the sun is high. Plant flax by the water for thread.");
                    add("wheat_seeds:2","flax_seed",1,1);
                    direction("wheat_seeds",p.tr("Найти тень","Find shade"));break;
                case "forest_lesser":
                    greeting=p.tr("Принеси гриб, и я укажу на местную надпись.","Bring me a mushroom and I will show you the local inscription.");
                    direction("brown_mushroom",p.tr("Найти знак","Find the sign"));direction("red_mushroom",p.tr("Найти знак","Find the sign"));break;
                case "kappa_scout":
                    greeting=p.tr("Подари огурец. Каппа укажет на ближайшую чашу или вернётся к надписи у заводи.","Give a cucumber. The kappa will find a nearby bowl or return to the inscription at the pool.");
                    goods.add(new Offer(p.lang(),"cucumber","shell_chip",1,1,true));
                    break;
                case "kodama":
                    greeting=p.tr("На стук отзывается лес. Подари семена, и дух укажет на ближайшую надпись.","The forest answers the tapping. Offer seeds to have the spirit show you a nearby inscription.");
                    direction("wheat_seeds",p.tr("Найти знак","Find the sign"));break;
                default:
                    greeting=p.tr("Поднесите семена. Птица укажет путь к знаку в пределах 64 блоков, если он виден отсюда.","Offer seeds. The bird will guide you to a sign it can see within 64 blocks.");
                    direction("wheat_seeds",p.tr("Лететь к знаку","Fly to the sign"));
                    add("","feather",1,1);break;
            }
        }
        private void add(String price,String item,int quantity,int limit){
            goods.add(new Offer(p.lang(),price,item,quantity,limit,false));
        }
        private void direction(String price,String label){
            Offer o=new Offer(p.lang(),price,"",0,0,true);o.label=label;goods.add(o);
        }
        private Offer page(){
            List<Kind> choices=new ArrayList<>();
            for(Kind k:Roster.ALL.values())if(k.elite&&k.group==c.species().group&&p.world().rules().enabled(k.id))
                choices.add(k);
            if(choices.isEmpty())return null;
            int roll=life.home==null?0:life.home.hashCode();
            Kind legend=choices.get(Math.floorMod(roll+(int)day,choices.size()));
            Offer o=new Offer(p.lang(),"emerald","copied_page",1,4,false);
            o.tag="page."+legend.id;o.label=p.tr("Запись «","Entry «")+p.lang().mob(legend)+"»";return o;
        }
        private long ledger(){return life.marketDay==day?life.sales:0;}
        int left(int n){
            Offer o=goods.get(n);
            return o.max==0?1:Math.max(0,o.max-(int)(ledger()>>(4*n)&15L));
        }
        String trade(int n){
            if(!available(c,p)||n<0||n>=goods.size())return p.tr("Подойдите к собеседнику.","Move closer to talk.");
            Offer o=goods.get(n);
            if(left(n)<=0)return p.tr("Этот запас возобновится завтра.","This stock will replenish tomorrow.");
            if(p.plan(o.price)==null)return p.tr("Требуется ","Requires ")+p.lang().describe(o.price)+".";
            Point destination=o.guide?find(p.world(),c):null;
            if(o.item.isEmpty()&&destination==null)return p.tr("Подходящего места поблизости нет. Подарок остался у вас.","No suitable place nearby. You kept your gift.");
            if(!o.item.isEmpty()&&!p.roomFor(o.item,o.quantity,o.tag))return p.tr("Освободите одно место в инвентаре.","Free up an inventory slot.");
            if(!p.pay(o.price))return p.tr("Проверьте предметы для обмена.","Check your trade items.");
            if(o.max>0){
                life.sales=ledger()+(1L<<(4*n));life.marketDay=day;
            }
            if(!o.item.isEmpty()){
                int remaining=o.quantity-p.give(o.item,o.quantity,o.tag);
                if(remaining>0){
                    if(!o.tag.isEmpty())p.data().discover(o.tag.substring(5));
                    else p.data().owe(o.item,remaining);
                }
            }
            c.receive(p,destination!=null);
            Chime.TRADE.send(p);
            if(destination!=null){
                c.lead(destination);
                p.data().set("track",destination.toString());
                p.data().set("trackName",c.species().id);
                p.data().flag("estimated",false);
                return new Regions.Bearing(destination,c.species().id,true).describe(p.pos(),p.lang());
            }
            return p.tr("Получено • ","Received • ")+o.label;
        }
    }

    /** At most 64 blocks and only registered, loaded places. Reject occluded
     * perches for birds. A hill on the path cannot cause a chunk request. */
    static Point find(Realm w,Contact c){
        if(w.dimension()!=0)return null;
        Point from=new Point((int)Math.floor(c.x()),(int)Math.floor(c.y()),(int)Math.floor(c.z()));
        String id=c.species().id;
        Point nearest=null;
        long best=64*64;
        for(Site s:w.archive().near(from,84)){
            if(!s.found()||!s.has("slab"))continue;
            Point sign=Point.parse(s.get("slab"));
            if(!w.at(sign).equals("inscription"))continue;
            if(id.equals("domovoy")){
                sign=sign.offset(4,0);
                if(!w.at(sign).equals("chest"))continue;
            }else if(id.equals("polevik")){
                if(!s.has("home"))continue;
                Point q=Point.parse(s.get("home"));
                boolean roof=false;
                for(int y=2;y<=7;y++)if(w.solid(q.plus(0,y,0))){roof=true;break;}
                if(!roof)continue;
                sign=q;
            }else if(id.equals("kappa_scout")&&Camp.at(s)==Camp.POOL){
                for(int x:new int[]{-3,3}){
                    Point q=s.pos.plus(x,1,4);
                    if(w.at(q).equals("water_bowl")&&q.distanceSq(from)<sign.distanceSq(from))sign=q;
                }
            }else if(id.equals("kappa_scout")&&s.named()){
                for(int a:new int[]{-2,2})for(int b:new int[]{-2,2}){
                    Point q=s.pos.offset(a,b);
                    if(w.at(q).equals("water_bowl")&&q.distanceSq(from)<sign.distanceSq(from))sign=q;
                }
            }
            long d=sign.distanceSq(from);
            if(d>best||c.species().flying&&!line(w,from.plus(0,1,0),sign.plus(0,1,0)))continue;
            best=d;nearest=sign;
        }
        return nearest;
    }
    private static boolean line(Realm w,Point a,Point b){
        int steps=(int)Math.ceil(Math.sqrt(a.distanceSq(b))*2);
        Point last=a;
        for(int i=1;i<steps;i++){
            Point p=a.plus(Math.round((b.x-a.x)*i/(float)steps),Math.round((b.y-a.y)*i/(float)steps),
                Math.round((b.z-a.z)*i/(float)steps));
            if(!p.equals(last)){
                if(!w.loaded(p)||w.solid(p))return false;
                last=p;
            }
        }
        return true;
    }
}
