package dev.echopantheons;

import dev.echopantheons.Archive.*;
import dev.echopantheons.Regions.Bearing;
import java.io.*;
import java.util.LinkedHashSet;

/** Per-login survey and marker delivery. No references to worlds or players
 * live here. A saved marker survives death, leaving a server and changing
 * language. Searching for another place never demands a chunk. */
final class Directions {
    static final int PACKET=6;
    private Regions.Search pending;
    private final LinkedHashSet<String> skipped=new LinkedHashSet<>();
    private long advanced,checkAt;
    private boolean sent;
    private int dimension=Integer.MIN_VALUE;

    boolean searching(){return pending!=null;}
    boolean skipping(){return !skipped.isEmpty();}
    void resetSkipped(){skipped.clear();}
    void stop(Pilgrim p){
        if(pending!=null)p.world().archive().survey.cancel(pending);
        pending=null;
    }
    static String search(Pilgrim p,int group,Content.Rite target){
        return search(p,group,target,"");
    }
    static String farther(Pilgrim p,String previous){
        Bearing here=read(p);
        if(here==null||here.certain||previous.isEmpty()||!previous.equals(here.lot))
            return p.tr("Указатель изменился. Проверьте карту.","Marker changed. Check the map.");
        Content.Rite rite=Content.RITES.get(here.title);
        int group=rite==null?here.region():rite.kind.group;
        return search(p,group,rite,previous);
    }
    private static String search(Pilgrim p,int group,Content.Rite target,String skip){
        if(p.world().dimension()!=0)return p.tr("Поиск доступен в обычном мире.","Search is available in the Overworld.");
        Profile d=p.data();
        if(d.delay("search",p.now())>0)return p.tr("Подождите немного перед новым поиском.","Wait a moment before searching again.");
        Rules rules=p.world().rules();
        if(!rules.school(group)||target!=null&&(target.finale()||!rules.enabled(target.kind.id)))
            return p.tr("Отключено на сервере","Disabled by the server");
        Directions state=d.effects.directions;
        if(skip.isEmpty()&&state.pending!=null&&state.pending.school==group&&state.pending.target==target)
            return p.tr("Поиск уже идёт. Стрелка появится при успехе.","Still searching. An arrow will appear on success.");
        d.cooldown("search",p.now(),40);
        state.stop(p);
        if(!skip.isEmpty()){
            if(state.skipped.size()>=32)state.skipped.remove(state.skipped.iterator().next());
            state.skipped.add(skip);
            pin(p,null);
        }
        state.pending=new Regions.Search(p,group,true,target,state.skipped);
        state.advanced=p.now();
        Bearing answer=state.pending.next(p);
        if(answer!=null){
            pin(p,answer);
            return answer.describe(p.pos(),p.lang());
        }
        if(!state.pending.pending()){
            state.stop(p);
            return absent(p);
        }
        return p.tr("Ищу дальше. Закройте книгу, чтобы увидеть результат на экране.",
                    "Searching farther out. Close the book to see the result on screen.");
    }

    private static String absent(Pilgrim p){
        if(p.world().rules().frequency==0)return p.tr("Новых мест не возникает. Постройте святилище по схеме.",
            "New sites are disabled. Build a shrine using the plan.");
        return p.tr("В радиусе 4096 м следов не найдено. Поищите дальше или откройте схему постройки.",
                    "No signs found within 4096 m. Travel farther or use the building plan.");
    }

    static void pin(Pilgrim p,Bearing target){
        Directions state=p.data().effects.directions;
        state.stop(p);
        state.replace(p,target);
    }
    private void replace(Pilgrim p,Bearing target){
        Profile d=p.data();
        enter(p,d.effects);
        d.set("track",target==null?"":target.pos.toString());
        d.set("trackName",target==null?"":target.title);
        d.set("trackLot",target==null?"":target.lot);
        d.flag("estimated",target!=null&&!target.certain);
        send(p,target);
    }

    static Bearing read(Pilgrim p){
        Profile d=p.data();
        if(!d.has("track"))return null;
        Point q;
        try{q=Point.parse(d.get("track"));}
        catch(IllegalArgumentException|IndexOutOfBoundsException ignored){return null;}
        String token=d.get("trackName");
        if(token.isEmpty())token="pin";
        if(token.startsWith("road")){
            int slot=Waystones.index(d,q);
            if(slot<0||!Waystones.known(p,slot))return null;
            token="road"+slot;
        }
        return new Bearing(q,token,!d.has("estimated"),d.get("trackLot"));
    }

    private void send(Pilgrim p,Bearing b){
        if(p instanceof Hero&&p.world().dimension()==0){
            ((Hero)p).meter(b==null?new byte[]{PACKET}:encode(b));
            sent=b!=null;
            checkAt=p.now()+20;
        }
    }

    // Final placement can be several blocks off the predicted centre.
    // Wait for Construction to commit the chest and altar before announcing.
    private void resolve(Hero p,Profile d){
        Row r=p.world().archive().existing(d.get("trackLot"));
        if(r==null||!r.has("done"))return;
        Site s=r.has("pos")?p.world().archive().site(Point.parse(r.get("pos"))):null;
        Bearing before=read(p);
        if(before==null)return;
        String token=before.title;
        boolean named=Content.RITES.containsKey(token);
        if(s!=null&&s.named()&&s.found()&&p.world().rules().enabled(s.id())&&
           (named?token.equals(s.id()):before.region()==s.number("school")-1)){
            Bearing result=new Bearing(s.pos,s.id(),true);
            replace(p,result);
            p.notice(p.tr("§6Найдено • §f","§6Located • §f")+result.describe(p.pos(),p.lang()));
        }else{
            replace(p,null);
            p.notice(p.tr("§eЗдесь нет искомого святилища. Повторите поиск в Летописи.",
                          "§eThis site did not match. Search again in the Chronicle."));
        }
    }

    private void enter(Pilgrim p,Condition c){
        int level=p.world().dimension();
        if(level!=dimension){
            dimension=level;
            c.lastMeter=null;c.nextMeter=0;
            sent=false;checkAt=0;
        }
    }
    void tick(Hero p,Condition c,long now){
        enter(p,c);
        if(dimension!=0){stop(p);return;}
        if(pending!=null){
            int before=pending.progress();
            Bearing answer=pending.next(p);
            if(pending.progress()!=before)advanced=now;
            if(answer!=null){
                pin(p,answer);
                p.notice("§6"+answer.describe(p.pos(),p.lang()));
            }else if(!pending.pending()||now-advanced>200){
                boolean busy=pending.pending();
                stop(p);
                p.notice(busy?p.tr("§eПоиск занят. Повторите чуть позже.","§eSearch is busy. Please try again shortly."):"§e"+absent(p));
            }
        }
        if(now<checkAt)return;
        checkAt=now+20;
        Profile d=p.data();
        if(!d.has("track"))return;
        if(!sent){
            Bearing current=read(p);
            if(current!=null)send(p,current);
        }
        if(d.has("trackLot"))resolve(p,d);
        else if(sent&&d.get("trackName").startsWith("road")&&read(p)==null)send(p,null);
    }

    static byte[] encode(Bearing target){
        try{
            ByteArrayOutputStream data=new ByteArrayOutputStream();
            DataOutputStream out=new DataOutputStream(data);
            out.writeByte(PACKET);out.writeBoolean(target.certain);
            out.writeInt(target.pos.x);out.writeInt(target.pos.z);out.writeUTF(target.title);
            if(data.size()>96)throw new IllegalArgumentException("Invalid route");
            return data.toByteArray();
        }catch(IOException impossible){throw new AssertionError(impossible);}
    }
    static Bearing decode(byte[] wire){
        if(wire.length==0||wire.length>96||wire[0]!=PACKET)throw new IllegalArgumentException("Invalid route");
        if(wire.length==1)return null;
        try{
            DataInputStream in=new DataInputStream(new ByteArrayInputStream(wire));
            in.readByte();
            int exact=in.readUnsignedByte(),x=in.readInt(),z=in.readInt();
            String id=in.readUTF();
            if(exact>1||in.available()!=0||!id.matches("[a-z_0-9]{1,64}"))throw new IOException();
            return new Bearing(new Point(x,0,z),id,exact==1);
        }catch(IOException e){throw new IllegalArgumentException("Invalid route",e);}
    }
}
