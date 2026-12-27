package dev.echopantheons;

import dev.echopantheons.Archive.*;
import java.util.UUID;

/** Personal routes between physically visited markers. A replacement at
 * the same coordinates has a different identity and needs another visit. */
final class Waystones {
    static final String BLOCK="waystone";
    static final int CAPACITY=8,USES=4;
    private static final String FUEL="road.fuel",UNKNOWN="Этот знак изменился. Посетите его заново.";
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
        if(!nearby(p,source)||!known(p,index(p.data(),source)))return UNKNOWN;
        if(!p.eligible())return "Заряд доступен в выживании.";
        if(fuel(p.data())>0)return "Сначала используйте оставшиеся переходы.";
        if(!p.pay("ender_pearl"))return "Нужна одна обычная жемчужина Края.";
        p.data().set(FUEL,USES);
        return "Запас пополнен • "+USES+" перехода.";
    }
    private static String problem(Pilgrim p,Point from,int slot){
        if(!(p instanceof Hero)||!p.eligible()||p.world().dimension()!=0)return "Только в обычном мире в режиме выживания.";
        Profile d=p.data();
        if(d.busy(p.now())||d.has("encounter")&&Encounter.forPlayer(p)!=null)return "Во время боя переход закрыт.";
        if(!nearby(p,from)||!known(p,index(d,from))||!known(p,slot))return UNKNOWN;
        Point to=point(d,slot);
        if(from.equals(to))return "Вы уже здесь.";
        if(!((Transit)p.world()).border(to))return "Этот знак за границей мира.";
        if(fuel(d)<=0)return "Зарядите знак жемчужиной Края.";
        return null;
    }
    static String depart(Pilgrim p,Point from,int slot){
        String error=problem(p,from,slot);
        if(error!=null)return error;
        Hero h=(Hero)p;
        if(h.state().route!=null)return "Переход уже начат.";
        if(!h.ready("roads"))return "Знаки ещё восстанавливаются.";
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
            if(elapsed<0||elapsed>100){stop(p,"Путь недоступен. Заряд сохранён.");return;}
            if(p.world().dimension()!=0||Math.abs(x-p.x())>.38||Math.abs(z-p.z())>.38||Math.abs(y-p.y())>.4){
                stop(p,"Переход прерван движением.");return;
            }
            if(elapsed<10)return;
            String error=problem(p,from,slot);
            if(error!=null||!to.equals(point(p.data(),slot))){stop(p,error!=null?error:UNKNOWN);return;}
            Transit w=(Transit)p.world();
            if(!w.ready(to.x,to.z)){
                if(!requested){
                    requested=true;
                    if(!w.request(to,0)){stop(p,"Путь недоступен. Заряд сохранён.");return;}
                    p.overlay("Поиск пути…");
                }
                return;
            }
            if(!BLOCK.equals(w.at(to))){
                removed(w,to);
                stop(p,UNKNOWN);return;
            }
            if(!p.allowed(to)){stop(p,"Знак недоступен.");return;}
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
            if(landing==null){stop(p,"У знака нет безопасного места. Заряд сохранён.");return;}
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
            if(!moved){p.notice("Переход отменён. Заряд сохранён.");return;}
            Chime.TRAVEL.send(p);
            p.delay("roads",100);
            p.overlay("§bПутевой знак "+(slot+1)+" • осталось "+(n-1)+"/"+USES);
        }
    }
}
