package dev.echopantheons;

import dev.echopantheons.Archive.Site;
import dev.echopantheons.Blueprint.Cell;

/** A held right click repeats the normal block interaction every four ticks
 * in both engines. Only a validated use of the same block renews this lease.
 * No tick counter, target ID or completion is ever accepted from a client. */
final class Channel {
    private Point at;
    private long start,last;
    private int dimension;
    private String job;
    private double x,y,z;
    void cancel(){at=null;}
    void check(Pilgrim p){
        if(at==null)return;
        double a=p.x()-x,b=p.z()-z;
        if(a*a+b*b>.0025||Math.abs(p.y()-y)>.1||p.now()-last>6)cancel();
    }

    boolean hold(Pilgrim p,Point pos,String task,int length){
        check(p);
        long now=p.now();
        if(!pos.equals(at)||!task.equals(job)||p.world().dimension()!=dimension||now<last||now-last>6){
            start=now;at=pos;job=task;dimension=p.world().dimension();
            x=p.x();y=p.y();z=p.z();
        }
        last=now;
        if(now-start>=length){at=null;return true;}
        if(p instanceof Hero)((Hero)p).overlay("§eУдерживайте • "+(now-start)*100/length+"%");
        return false;
    }
    static String use(Pilgrim p,Site s,Cell cell,Point point,int mode){
        Encounter fight=Encounter.resume(p.world(),s.get("active"));
        if(fight==null||!fight.accepts(p.id())||!fight.involved(p)||fight.preparing())return "Подождите начала боя.";
        if(p.distance(point)>9)return "Подойдите на три блока.";
        if(!Sight.clear(p.world(),p.x(),p.y()+1.47,p.z(),point.x+.5,point.y+1.04,point.z+.5,false))
            return "Путь перекрыт.";
        boolean bowl=cell.role.equals("cup");
        if(bowl){
            if(mode!=2)return "Чаша уже пуста.";
            if(!fight.record.has("fury"))return "Сехмет спокойна.";
            if(fight.record.time("drink")>p.now())return "Другая чаша ещё недоступна.";
        }else if(mode==1)return "Светильник уже горит.";
        if(!p.data().effects.channel.hold(p,point,fight.token,bowl||s.id().equals("hades")?16:20))return "";
        // Re-evaluate the block on every interaction, including the final one.
        if(!p.world().place(point,cell.block,bowl?0:1))return "Не удалось изменить состояние.";
        if(bowl){
            fight.record.add("fury",-Math.min(50,fight.record.number("fury")));
            fight.record.set("drink",p.now()+160);
            fight.record.flag("calm",true);
        }else fight.record.set("dark",0);
        fight.objective(p.id());
        return bowl?"Сехмет успокоилась • ярость −50":"Светильник зажжён";
    }
}
