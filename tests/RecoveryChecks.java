package dev.echopantheons;

import dev.echopantheons.Archive.*;
import java.util.*;
import static dev.echopantheons.InterworldChecks.*;
import static dev.echopantheons.SandboxWorld.*;
import static dev.echopantheons.Observatory.*;

public final class RecoveryChecks {
    static int button(Page page,String label){
        for(Page.Row r:page.rows)if(r.text.startsWith(label)&&r.button>=0)return r.button;
        throw new AssertionError("No clickable row "+label);
    }
    static void losses(){
        Plane root=setup(),w=root.far;Guest p=root.guest();Guest stranger=root.guest();
        check(!Recovery.deposit(p,"dirt","A",10,"dirt|"),"overworld untouched");
        Site site=start(root,p);root.waitForRoom(0);Passages.enter(p,site);
        p.keep=true;check(!Recovery.deposit(p,"","A",1,"a|"),"keep inventory");
        p.keep=false;p.dead=true;Arrays.fill(p.counts,0); // death emptied the real inventory
        char[] text=new char[68000];Arrays.fill(text,'N');
        String large=new String(text);
        check(Recovery.deposit(p,"","§cInk\n§rpot",1,"book|"+large),"store modded stack");
        check(Recovery.deposit(p,"","Lost codec",1,"?"),"test removed mod");
        for(int i=1;i<=53;i++)check(Recovery.deposit(p,"mjolnir","Weapon "+i,1,"mjolnir|"+i),"second death "+i);
        check(Recovery.count(p.data())==55,"all 55");
        root.reload();Profile d=p.data();
        check(Recovery.label(d,1).equals("Inkpot")&&Recovery.items(d).size()==55,"label without formatting");
        Recovery.retrieve(p,1);Recovery.retrieve(stranger,1);
        check(Recovery.count(d)==55&&stranger.count("book")==0,"dead and foreign player");
        p.dead=false;p.position=pad(origin(0));
        check(Journal.block(p,cache(origin(0)))&&p.page.title.contains("возврата"),"physical chest");
        int take=button(p.page,"Inkpot");
        int nonce=p.page.nonce;
        Journal.click(p,nonce,take);
        check(Recovery.count(d)==54&&Arrays.asList(p.tags).contains(large),"large stack exact");
        root.tick(2);Journal.click(p,nonce,take);
        check(Recovery.count(d)==54,"old page does not claim another stack");
        p.position=pad(origin(0));Journal.block(p,gate(origin(0)));root.tick(1);
        check(p.world==root,"returned");
        Journal.open(p,"claims",null);
        Journal.click(p,p.page.nonce,button(p.page,"Сундук возврата"));root.tick(1);
        Journal.click(p,p.page.nonce,button(p.page,"Забрать всё"));
        check(Recovery.count(d)==19&&Arrays.asList(p.tags).contains("35"),"partial with unknown id");
        Recovery.retrieve(p,0);check(Recovery.count(d)==19,"full");
        Arrays.fill(p.counts,0);
        root.reload();Recovery.retrieve(p,0);
        check(Recovery.count(p.data())==1&&Recovery.items(p.data()).equals(Collections.singletonList(2L)),"unavailable stays");
        check(!p.data().has("recovery.stack.1#0"),"fragments released");
        check(Recovery.deposit(stranger,"dirt","Dirt",5,"dirt|")==false,"still in overworld");
    }
    private static void charmTransfer(){
        SandboxWorld w=new SandboxWorld();
        class Nested extends Guest {
            boolean refuse,invalid;
            int attempts;
            Nested(){super(w);}
            @Override protected String encode(int slot){
                if(invalid)return "";
                return super.encode(slot);
            }
            @Override protected void take(int i,int n){
                if(!data().movingCharm)throw new AssertionError("missing equip reservation");
                equip();
                super.take(i,n);
            }
            @Override protected boolean restore(String data,int damage,String tag,boolean drop){
                if(++attempts>2)throw new AssertionError("nested transfer");
                equip();remove(false);remove(true);Protection.died(this);
                check(damage==4&&tag.equals("sealed")&&data.equals("funerary_amulet|sealed"),"lost stack");
                return !refuse&&super.restore(data,damage,tag,drop);
            }
        }
        Nested p=new Nested();
        p.hold("funerary_amulet");p.tag(0,"sealed");
        p.invalid=true;p.equip();
        check(p.amount(0)==1&&p.data().charm().isEmpty(),"unencodable charm consumed");
        p.invalid=false;p.equip();
        check(p.amount(0)==0&&p.data().charm().equals("funerary_amulet"),"equip once");
        p.refuse=true;p.xp=200;Protection.died(p);
        check(p.attempts==1&&p.xp==100&&p.data().number("saved.xp")==100,"nested XP");
        check(p.amount(0)==0&&p.data().charm().equals("funerary_amulet"),"cancelled transfer");
        p.logout();w.archive.read(w.archive.snapshot());
        p.refuse=false;p.dead=true;p.remove(false);
        p.dead=false;p.observer=true;p.remove(false);
        p.observer=false;Arrays.fill(p.counts,1);p.remove(false);
        check(p.attempts==1&&!p.data().blob("slot").isEmpty(),"must keep when blocked");
        Arrays.fill(p.counts,0);p.remove(false);p.remove(false);
        check(p.attempts==2&&p.amount(0)==1&&p.amount(1)==0&&p.tag(0).equals("sealed")
            &&p.data().charm().isEmpty()&&p.data().blob("slot").isEmpty(),"return exactly once");
    }
    public static void main(String[] args){
        losses();charmTransfer();
        System.out.println("Recovery PASS ownership, keepInventory, large NBT, partial transfer, repeated death and replay");
    }
}
