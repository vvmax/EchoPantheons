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
    public static void main(String[] args){
        losses();
        System.out.println("Recovery PASS ownership, keepInventory, large NBT, partial transfer, repeated death and replay");
    }
}
