package dev.echopantheons;

import java.util.*;
import static java.lang.Math.*;
import static dev.echopantheons.Flourish.*;
import dev.echopantheons.Content.Def;

/** Combat and travel actions shared between the two native item implementations.
 * All directions, inventory writes, times and target queries originate on the server. */
final class Powers {
    private Powers(){}
    static boolean active(Def d){
        return d!=null&&d.cooldown>0&&!d.id.equals("fate_amulet")&&!d.id.equals("forge_ward")&&
            !d.id.equals("perun_axe");
    }
    static boolean hand(Hero p,Point soil){
        Def d=Content.ITEMS.get(p.hand());
        if(!active(d)||d.charm()||d.shield()&&!p.crouching())return false;
        start(p,d,soil);
        return true;
    }
    static void charm(Hero p){
        if(p.data().movingCharm||p.data().settlingDeath)return;
        Def d=Content.ITEMS.get(p.data().charm());
        if(!active(d)){p.overlay(d==null?p.tr("§7Оберег можно надеть в Летописи","§7Equip a charm in the Chronicle"):"§7"+p.lang().item(d.id)+p.tr(" • действует пассивно"," • passive"));return;}
        start(p,d,null);
    }
    static void tick(Hero p){
        Condition s=p.state();
        if(s.pending!=null&&s.pending.update(p))s.pending=null;
        if(!p.observer())s.flight(p);
    }
    private static int wind(String id){
        switch(id){
            case "ra_staff":return 16;
            case "gungnir":return 14;
            case "oni_kanabo":return 12;
            case "thunder_drum":return 10;
            default:return 0;
        }
    }
    private static void start(Hero p,Def d,Point soil){
        if(!p.alive()||p.observer())return;
        Condition s=p.state();long now=p.now();
        if(s.nextUse>now||s.pending!=null)return;
        s.nextUse=now+4;
        if(!p.ready(d.id)){
            p.overlay("§7"+p.lang().item(d.id)+" • "+Ritual.waitTime(p.lang(),p.data().delay(d.id,now)));return;
        }
        int delay=wind(d.id);
        if(delay>0){
            s.pending=new Action(p,d,delay);
            p.overlay("§6"+p.lang().item(d.id)+p.tr(" • подготовка"," • preparing"));
            p.show(new Flourish(d.id,WIND,now,delay,p.x(),p.eye(),p.z(),p.x()+p.lookX(),p.eye()+p.lookY(),p.z()+p.lookZ()));
            return;
        }
        if(d.id.equals("abundance_bowl")){
            boolean till=soil!=null&&field(p.world(),soil)!=null;
            if(till){
                int changes=crops(p,field(p.world(),soil));
                if(changes==0){p.overlay(p.tr("§7Нет доступных всходов","§7No suitable crops nearby"));return;}
                p.overlay(p.tr("§aУскорен рост • ","§aCrops grown • ")+changes);
            }else{
                if(p.fed()){p.overlay(p.tr("§7Вы сыты","§7You are full"));return;}
                p.hunger(4);
            }
            pay(p,d);spark(p,d.id,WARD,14);return;
        }
        if(d.id.equals("lion_blade")&&s.rage<3){p.overlay(p.tr("§7Нужно три заряда ярости","§7Requires three charges of rage"));return;}
        boolean step=d.id.equals("horn_ward")||d.id.equals("sobek_spear")||d.id.equals("feather_ward")||
            d.id.equals("tengu_fan")||d.id.equals("wind_knot_amulet")||
            d.id.equals("poseidon_trident")&&p.crouching()&&p.wet();
        if(step||d.id.equals("wind_mantle")){
            if(!mobility(p,d,step))return;
            pay(p,d);return;
        }
        switch(d.id){
            case "illusion_brooch":
                Encounter.breach(p,3);
                s.lure=now+80;s.decoyX=p.x();s.decoyY=p.y();s.decoyZ=p.z();
                p.show(new Flourish(d.id,DECOY,now,80,p.x(),p.y(),p.z(),p.x()+p.lookX(),p.y(),p.z()+p.lookZ()));break;
            case "oath_blade":
                s.parry=now+12;s.counter=p.tag().equals("ascended")?3.3f:3;spark(p,d.id,WARD,12);break;
            case "kappa_shield":case "moon_mirror":case "aegis_shield":case "yata_shield":{
                if(d.id.equals("yata_shield"))s.clean(p);
                int window=d.id.equals("yata_shield")?20:d.id.equals("kappa_shield")?40:16;
                s.reflect=now+window;s.mirror=d.id;
                spark(p,d.id,WARD,window);break;
            }
            case "river_ward":p.medicine("breath",600,0);spark(p,d.id,WARD,17);break;
            case "hades_veil":
                s.cloak=now+100;spark(p,d.id,WARD,20);break;
            default:
                new Action(p,d,0).release(p);
                return;
        }
        if(pay(p,d))p.overlay("§b"+p.lang().item(d.id));
    }
    private static void spark(Hero p,String key,int k,int n){
        p.show(new Flourish(key,k,p.now(),n,p.x(),p.y()+.05,p.z(),p.x()+p.lookX(),p.eye(),p.z()+p.lookZ()));
    }
    private static boolean pay(Hero p,Def d){return p.activate(d.id,d.cooldown,d.cost,d.charm());}
    static Point field(Realm w,Point q){
        if(!w.loaded(q))return null;
        if(w.at(q).equals("farmland"))return q.plus(0,1,0);
        if(w.at(q.plus(0,-1,0)).equals("farmland"))return q;
        return null;
    }
    private static int crops(Hero p,Point q){
        int n=0;
        for(int r=0;r<=2;r++)for(int x=-r;x<=r;x++)for(int z=-r;z<=r;z++){
            if(max(abs(x),abs(z))!=r)continue;
            Point crop=q.offset(x,z);
            if(!p.reach(crop)||!p.allowed(crop.plus(0,-1,0))||!p.cultivate(crop))continue;
            p.show(new Flourish("abundance_bowl",THORN,p.now(),16,crop.x+.5,crop.y,crop.z+.5,
                crop.x+.5,crop.y+1,crop.z+.5));
            if(++n==5)return n;
        }
        return n;
    }

    /** Test every increment before moving. A blocked first step costs nothing. */
    private static boolean mobility(Hero p,Def d,boolean step){
        Condition s=p.state();long now=p.now();
        boolean horn=d.id.equals("horn_ward"),sobek=d.id.equals("sobek_spear");
        boolean up=d.id.equals("feather_ward"),aim=d.id.equals("wind_knot_amulet")||d.id.equals("poseidon_trident");
        boolean air=!horn;
        if(s.root>now||s.stone>now){p.overlay(p.tr("§7Сначала освободитесь","§7Break free first"));return false;}
        if(horn&&!p.grounded()){p.overlay(p.tr("§7Нужна опора","§7Find firm ground first"));return false;}
        if(air&&(p.data().has("flight")||!p.ready("airborne"))){p.overlay(p.tr("§7Дождитесь приземления и передышки","§7Land and rest first"));return false;}
        if(!step){
            if(p.grounded()){p.overlay(p.tr("§7Плащ можно раскрыть в воздухе","§7Open the cloak in midair"));return false;}
            s.glide=now+60;spark(p,d.id,WARD,15);
        }else{
            double length=up?1.5:horn||d.id.equals("poseidon_trident")?3:sobek?(p.wet()?3:2):2.5;
            double vx=p.lookX(),vz=p.lookZ(),vy=aim?max(-.6,min(.6,p.lookY())):0;
            if((d.id.equals("tengu_fan")||d.id.equals("wind_knot_amulet"))&&hypot(p.vx(),p.vz())>.025){vx=p.vx();vz=p.vz();}
            if(up)vy=.78;
            double h=hypot(vx,vz);
            if(h<1e-5){double yaw=p.heading();vx=-sin(yaw);vz=cos(yaw);h=1;}
            vx*=sqrt(1-vy*vy)/h;vz*=sqrt(1-vy*vy)/h;
            double x=p.x(),y=p.y(),z=p.z(),distance=0;
            int samples=(int)ceil(length*8);
            for(int i=1;i<=samples;i++){
                double t=i*length/samples;
                double ax=x+vx*t,ay=y+vy*t,az=z+vz*t;
                if(!p.clear(ax,ay,az))break;
                if(horn&&!p.world().solid(new Point((int)floor(ax),(int)floor(ay-.1),(int)floor(az))))break;
                distance=t;
            }
            if(distance<.24){p.overlay(p.tr("§7Преграда","§7Path blocked"));return false;}
            String key=d.id;Action swing=new Action(p,d,0);
            if(!p.moveTo(x+vx*distance,y+vy*distance,z+vz*distance))return false;
            p.motion(0,up?.045:min(p.vy(),0),0,false);
            p.show(new Flourish(key,DASH,now,10,x,y+.92,z,x+vx*distance,y+.92+vy*distance,z+vz*distance));
            if(horn||sobek){
                swing.dx=vx;swing.dy=vy;swing.dz=vz;
                swing.line(p,0,distance+.35,.68,horn?5:6,1,false);
            }
        }
        if(air){
            p.data().flag("flight",true);
            p.data().flag("aloft",!p.grounded());
            p.delay("airborne",Condition.AIR_REST);
        }
        return true;
    }
    static void missed(Hero p){
        if(p.hand().equals("lion_blade"))p.state().rage=0;
    }
    /** The normal melee path invokes this only for an accepted direct player
     * damage event against a legal hostile, never from an ability projectile. */
    static float melee(Hero p,Target victim,float value){
        if(value<=0||victim==null||victim.projectile)return value;
        p.attack();
        Condition s=p.state();long now=p.now();
        s.connected=now;
        if(s.riposte>now){value+=s.counter;s.riposte=0;}
        switch(p.hand()){
            case "sobek_spear":if(p.wet())value+=2;break;
            case "lion_blade":
                if(s.rageEnd<=now)s.rage=0;
                value+=s.rage;s.rage=min(3,s.rage+1);s.rageEnd=now+100;
                p.overlay(p.tr("§6Ярость • ","§6Rage • ")+s.rage+" / 3");break;
            case "perun_axe":
                if(s.storm>now&&p.ready("perun_axe")){
                    Def axe=Content.ITEMS.get("perun_axe");
                    Action action=new Action(p,axe,0);
                    if(pay(p,axe)){
                        s.storm=0;
                        Chime.AXE.send(p);
                        action.chain(p,victim,2,6,6);
                    }
                }
                break;
            default:break;
        }
        return value;
    }

    static final class Action {
        private final Def d;
        private final int dim,slot;
        private final long when;
        private final double multiplier;
        // A stack can be swapped without changing the selected slot or item ID.
        // Bind only the preparation. A paid shot survives wear and hand changes.
        private final Object grip;
        private double x,y,z,dx,dy,dz,reach,speed,step;
        private int hits;
        private long until;
        private boolean returning;
        private final HashSet<UUID> pierced=new HashSet<>();
        Action(Hero p,Def d,int delay){
            this.d=d;this.dim=p.world().dimension();slot=p.selected();when=p.now()+delay;
            grip=delay>0?p.heldCopy():null;
            multiplier=!d.charm()&&p.tag().equals("ascended")?1.1:1;
            aim(p);
        }
        private void aim(Hero p){
            x=p.x();y=p.eye()-.12;z=p.z();
            dx=p.lookX();dy=p.lookY();dz=p.lookZ();
        }
        private void trail(Hero p,int kind,int ticks,double to){
            p.show(new Flourish(d.id,kind,p.now(),ticks,x,y,z,x+dx*to,y+dy*to,z+dz*to));
        }
        private void splash(Hero p,Target target){
            double h=target.core();
            p.show(new Flourish(d.id,BURST,p.now(),9,target.x,h,target.z,target.x,h+.8,target.z));
        }
        private boolean apply(Hero p,Target t,int damage,boolean magic){
            if(t.projectile)return false;
            p.attack();
            if(damage>0&&!t.hurt((float)(damage*multiplier),magic))return false;
            switch(d.id){
                case "gorgon_charm":case "veles_staff":
                    t.bind(t.elite?20:d.id.equals("gorgon_charm")?40:20,t.elite?.15:1);break;
                case "hel_staff":t.bind(60,.2);break;
                case "uas_staff":case "thunder_drum":{
                    double u=t.x-x,v=t.z-z;
                    double f=(d.id.equals("uas_staff")?.72:.58)/max(.3,hypot(u,v));
                    t.push(u*f,.11,v*f);break;
                }
                default:break;
            }
            splash(p,t);return true;
        }
        private void chain(Hero p,Target primary,int radius,int a,int b){
            List<Target> around=p.targets(primary.x,primary.core(),primary.z,radius,false);
            around.sort(Comparator.comparingDouble(t->t.gap(primary.x,primary.core(),primary.z)));
            Target from=primary;int count=0;
            for(Target t:around){
                if(t.id.equals(primary.id)||t.gap(primary.x,primary.core(),primary.z)>radius||
                    !Sight.clear(p.world(),from.x,from.core(),from.z,t.x,t.core(),t.z,false)||
                    !Sight.clear(p.world(),primary.x,primary.core(),primary.z,t.x,t.core(),t.z,false))continue;
                if(!apply(p,t,count==0?a:b,true))continue;
                p.show(new Flourish(d.id,BEAM,p.now(),9,from.x,from.core(),from.z,t.x,t.core(),t.z));
                if(++count==2)break;
                if(d.id.equals("olympian_javelin"))from=t;
            }
        }
        private void fan(Hero p,int degrees,double length,int cap,int damage,boolean magic){
            List<Target> around=p.targets(x,y,z,length,false);
            around.sort(Comparator.comparingDouble(t->t.gap(x,y,z)));
            double limit=cos(toRadians(degrees*.5)),yaw=p.heading();
            double frontX=-sin(yaw),frontZ=cos(yaw);
            for(Target t:around){
                double a=t.x-x,b=t.z-z,h=hypot(a,b);
                if(t.gap(x,y,z)>length||a*frontX+b*frontZ<limit*h-1e-8)continue;
                if(!Sight.clear(p.world(),x,y,z,t.x,t.core(),t.z,d.id.equals("gorgon_charm")))continue;
                if(apply(p,t,damage,magic)&&++hits>=cap)break;
            }
            p.show(new Flourish(d.id,degrees==360?WAVE:ARC,p.now(),12,
                x,y,z,x+frontX*length,y,z+frontZ*length));
        }
        private double along(Target t){
            double horizontal=(t.x-x)*dx+(t.z-z)*dz;
            double near=horizontal/max(.0001,1-dy*dy);
            double best=max(t.y,min(t.y+t.height,y+dy*near));
            return horizontal+dy*(best-y);
        }
        private double line(Hero p,double first,double last,double width,int power,int cap,boolean magic){
            boolean slice=d.id.equals("kusanagi"),cut=false;
            double mid=(first+last)/2;
            List<Target> around=p.targets(x+dx*mid,y+dy*mid,z+dz*mid,(last-first)/2+width+1,slice);
            around.sort(Comparator.comparingDouble(this::along));
            for(Target t:around){
                if(pierced.contains(t.id)||!t.projectile&&hits>=cap)continue;
                double n=along(t);
                if(n+t.radius<first||n-t.radius>last||n<-.05)continue;
                n=max(first,min(n,last));
                if(t.gap(x+dx*n,y+dy*n,z+dz*n)>t.radius+width)continue;
                if(!Sight.clear(p.world(),x,y,z,t.x,t.core(),t.z,false))continue;
                if(t.projectile){
                    if(slice&&!cut){t.cut();cut=true;splash(p,t);}
                    continue;
                }
                pierced.add(t.id);
                int damage=d.id.equals("ra_staff")&&hits>0?6:power;
                if(!apply(p,t,damage,magic))continue;
                if(d.id.equals("olympian_javelin"))chain(p,t,4,5,3);
                hits++;
                if(hits>=cap&&!slice)return n;
            }
            return last;
        }
        private double range(Hero p,double max){
            return Sight.reach(p.world(),x,y,z,dx,dy,dz,max);
        }
        private void launch(Hero p,int range){
            reach=range(p,range);speed=Flourish.speed(d.id);
            p.state().pending=this;
            trail(p,FLY,max(1,(int)ceil(reach/speed)),reach);
        }
        private boolean update(Hero p){
            if(!p.alive()||p.world().dimension()!=dim)return true;
            if(p.observer()&&speed!=0){trail(p,CANCEL,1,0);return true;}
            if(returning)return p.now()>=until;
            if(speed==0){
                if(p.observer()||p.selected()!=slot||!p.hand().equals(d.id)||!p.ready(d.id)
                        ||grip==null||!p.stillHolding(grip)){
                    trail(p,CANCEL,1,0);
                    p.overlay(p.tr("§7Подготовка прервана","§7Preparation interrupted"));return true;
                }
                if(p.now()<when)return false;
                aim(p);release(p);
                return speed==0;
            }
            double next=min(reach,step+speed);
            double end=step+Sight.reach(p.world(),x+dx*step,y+dy*step,z+dz*step,dx,dy,dz,next-step);
            boolean spear=d.id.equals("gungnir"),trident=d.id.equals("poseidon_trident");
            int cap=spear?3:1;
            step=line(p,step,end,spear?.61:.4,spear?10:trident||d.id.equals("olympian_javelin")?9:8,
                cap,d.id.equals("olympian_javelin"));
            if(end>=next-.02&&step<reach-.02&&hits<cap)return false;
            double tx=x+step*dx,ty=y+step*dy,tz=z+step*dz;
            returning=trident||d.id.equals("mjolnir");
            int ticks=returning?max(3,(int)ceil(step/1.82)):5;
            until=p.now()+ticks;
            boolean back=returning&&abs(p.x()-tx)+abs(p.eye()-ty)+abs(p.z()-tz)<90;
            // A piercing hit can make several bursts. Only this event
            // retires the flying mesh, also when a new obstacle stopped it.
            p.show(new Flourish(d.id,back?BACK:STOP,p.now(),ticks,tx,ty,tz,
                back?p.x():tx,back?p.eye():ty+.4,back?p.z():tz));
            return !returning;
        }
        private void release(Hero p){
            if(!pay(p,d))return;
            p.attack();
            switch(d.id){
                case "mjolnir":launch(p,18);break;
                case "poseidon_trident":launch(p,20);break;
                case "olympian_javelin":launch(p,20);break;
                case "gungnir":launch(p,24);break;
                case "hel_staff":fan(p,60,8,3,6,true);break;
                case "uas_staff":fan(p,70,8,3,5,true);break;
                case "gorgon_charm":fan(p,60,8,3,0,false);break;
                case "oni_kanabo":fan(p,100,4,3,6,false);break;
                case "thunder_drum":fan(p,360,4,4,7,true);break;
                case "lion_blade":
                    p.state().rage=0;fan(p,66,3.3,1,10,false);break;
                case "veles_staff":case "kusanagi":case "ares_spear":case "ra_staff":{
                    boolean root=d.id.equals("veles_staff"),light=d.id.equals("ra_staff"),water=d.id.equals("kusanagi");
                    double length=range(p,root?10:light?20:water?8:7);
                    double end=line(p,0,length,root?.75:light?.5:water?1.5:1,root?5:light?10:8,light?2:3,light);
                    trail(p,root?THORN:BEAM,root?20:11,end);
                    break;
                }
                default:throw new IllegalStateException("Missing action for "+d.id);
            }
        }
    }
}
