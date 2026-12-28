package dev.echopantheons;

import dev.echopantheons.Archive.*;
import java.util.UUID;

/** Personal routes between physically visited markers. A replacement at
 * the same coordinates has a different identity and needs another visit. */
final class Waystones {
    static final String BLOCK="waystone";
    static final int CAPACITY=8,USES=4;
    private static final String FUEL="road.fuel";
    private static String unknown(Pilgrim p){return p.tr("Этот знак изменился. Посетите его заново.","This waystone changed. Visit it again.");}
    private Waystones(){}
    private static String key(Point p){return "road."+p;}
    static void removed(Realm w,Point p){if(w.dimension()==0)w.archive().remove(key(p));}
    static Point point(Profile d,int i){
        if(i<0||i>=CAPACITY)return null;
        String s=d.get("post."+i);
        if(s.isEmpty())return null;
        try{return Point.parse(s);}catch(IllegalArgumentException|IndexOutOfBoundsException ignored){return null;}
    }
    static void forget(Profile d,int i){
        if(i<0||i>=CAPACITY)return;
        d.set("post."+i,"");d.set("stone."+i,"");
    }
    static int index(Profile d,Point q){
        if(q!=null)for(int i=0;i<CAPACITY;i++)if(q.equals(point(d,i)))return i;
        return -1;
    }
    static boolean nearby(Pilgrim p,Point q){
        if(q==null||!(p.world() instanceof Transit)||p.world().dimension()!=0)return false;
        Transit w=(Transit)p.world();
        return w.border(q)&&w.ready(q.x,q.z)&&p.reach(q)&&BLOCK.equals(w.at(q))&&Sight.toBlock(p,q);
    }
    static int visit(Pilgrim p,Point q){
        if(!nearby(p,q))return -1;
        Profile d=p.data();
        int slot=index(d,q);
        if(slot<0)for(int i=0;i<CAPACITY;i++)if(point(d,i)==null){slot=i;break;}
        if(slot<0)return -1;
        Row post=p.world().archive().global(key(q));
        if(!post.has("id"))post.set("id",UUID.randomUUID().toString());
        d.set("post."+slot,q.toString());d.set("stone."+slot,post.get("id"));
        return slot;
    }
    static boolean known(Pilgrim p,int slot){
        Point q=point(p.data(),slot);
        if(q==null)return false;
        Row post=p.world().archive().existing(key(q));
        return post!=null&&post.has("id")&&post.get("id").equals(p.data().get("stone."+slot));
    }
    static int fuel(Profile d){return d.number(FUEL);}
    static String charge(Pilgrim p,Point source){
        if(!nearby(p,source)||!known(p,index(p.data(),source)))return unknown(p);
        if(!p.eligible())return p.tr("Заряд доступен в выживании.","Only survival players can charge a waystone.");
        if(fuel(p.data())>0)return p.tr("Сначала используйте оставшиеся переходы.","Use your remaining journeys first.");
        if(!p.pay("ender_pearl"))return p.tr("Нужна одна обычная жемчужина Края.","Bring one unmodified ender pearl.");
        p.data().set(FUEL,USES);
        return p.tr("Запас пополнен • ","Charged • ")+USES+p.tr(" перехода."," journeys.");
    }
    private static String problem(Pilgrim p,Point from,int slot){
        if(!(p instanceof Hero)||!p.eligible()||p.world().dimension()!=0)return p.tr("Только в обычном мире в режиме выживания.","You must be in survival in the Overworld.");
        Profile d=p.data();
        // A suspended arena retains its receipt and contribution, even after
        // respawn thousands of blocks away. Only actual combat blocks travel.
        Encounter fight=Encounter.forPlayer(p);
        if(d.busy(p.now())||fight!=null&&fight.involved(p))
            return p.tr("Во время боя переход закрыт.","Travel is disabled during combat.");
        if(!nearby(p,from)||!known(p,index(d,from))||!known(p,slot))return unknown(p);
        Point to=point(d,slot);
        if(from.equals(to))return p.tr("Вы уже здесь.","You are already here.");
        if(!((Transit)p.world()).border(to))return p.tr("Этот знак за границей мира.","This waystone is outside the world border.");
        if(fuel(d)<=0)return p.tr("Зарядите знак жемчужиной Края.","Charge the waystone with an ender pearl.");
        return null;
    }
    static String depart(Pilgrim p,Point from,int slot){
        String error=problem(p,from,slot);
        if(error!=null)return error;
        Hero h=(Hero)p;
        if(h.state().route!=null)return p.tr("Переход уже начат.","You are already travelling.");
        if(!h.ready("roads"))return p.tr("Знаки ещё восстанавливаются.","Wait for the waystones to recharge.");
        h.state().route=new Route(h,from,slot);
        h.delay("roads",30);
        return null;
    }

    /** One pending trip per player. This object holds no world or player
     * reference. Disconnect cancels the trip with all its fuel intact. */
    static final class Route {
        final Point from,to;
        final double x,y,z;
        final int slot;
        final long start;
        boolean requested;
        Route(Hero p,Point from,int slot){
            this.from=from;this.slot=slot;to=point(p.data(),slot);
            x=p.x();y=p.y();z=p.z();start=p.now();
        }
        private void stop(Hero p,String message){
            p.state().route=null;p.overlay(message);
        }
        void tick(Hero p){
            long elapsed=p.now()-start;
            if(elapsed<0||elapsed>100){stop(p,p.tr("Путь недоступен. Заряд сохранён.","No route found. Charge preserved."));return;}
            if(p.world().dimension()!=0||Math.abs(x-p.x())>.38||Math.abs(z-p.z())>.38||Math.abs(y-p.y())>.4){
                stop(p,p.tr("Переход прерван движением.","Travel interrupted by movement."));return;
            }
            if(elapsed<10)return;
            String error=problem(p,from,slot);
            if(error!=null||!to.equals(point(p.data(),slot))){stop(p,error!=null?error:unknown(p));return;}
            Transit w=(Transit)p.world();
            if(!w.ready(to.x,to.z)){
                if(!requested){
                    requested=true;
                    if(!w.request(to,0)){stop(p,p.tr("Путь недоступен. Заряд сохранён.","No route found. Charge preserved."));return;}
                    p.overlay(p.tr("Поиск пути…","Finding a route…"));
                }
                return;
            }
            if(!BLOCK.equals(w.at(to))){
                removed(w,to);
                stop(p,unknown(p));return;
            }
            if(!p.allowed(to)){stop(p,p.tr("Знак недоступен.","Waystone unavailable."));return;}
            Point landing=null;
            for(int i=0;i<8;i++){
                // Only a cell touching the marker. Never jump across a wall
                // to make a blocked destination usable.
                int dx=i<4?(i==0?-1:i==1?1:0):((i&1)==0?-1:1);
                int dz=i<4?(i==2?-1:i==3?1:0):(i<6?-1:1);
                Point q=to.offset(dx,dz);
                if(!Passages.safe(w,q)||!p.allowed(q)||!p.clear(q.x+.5,q.y+.06,q.z+.5))continue;
                if(i>=4&&w.barrier(to.offset(dx,0),false)&&w.barrier(to.offset(0,dz),false))continue;
                landing=q;break;
            }
            if(landing==null){stop(p,p.tr("У знака нет безопасного места. Заряд сохранён.","No safe landing near the waystone. Charge preserved."));return;}
            Profile d=p.data();p.state().route=null;d.session=null;
            int n=fuel(d);
            d.set(FUEL,n-1);
            float yaw=(float)Math.toDegrees(Math.atan2(landing.x-to.x,to.z-landing.z));
            boolean moved=false;
            try{
                moved=w.cross(p,landing,yaw,37);
            }finally{
                if(!moved)d.set(FUEL,n);
            }
            if(!moved){p.notice(p.tr("Переход отменён. Заряд сохранён.","Travel cancelled. Charge preserved."));return;}
            Chime.TRAVEL.send(p);
            p.delay("roads",100);
            p.overlay(p.tr("§bПутевой знак ","§bWaystone ")+(slot+1)+p.tr(" • осталось "," • remaining ")+(n-1)+"/"+USES);
        }
    }
}
