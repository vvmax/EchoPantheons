package dev.echopantheons;

import java.util.*;
import static dev.echopantheons.Page.*;
import static dev.echopantheons.SandboxWorld.*;

public final class JournalChecks {
    static int pages,largest;
    static final class Layout implements BookView.Canvas {
        private boolean clipped;
        private int limit,top,bottom;
        private void inside(int y,int height){
            if(clipped)check(y>=top&&y+height<=bottom,"row crosses a page boundary "+y+" + "+height+" outside "+top+".."+bottom);
        }
        final Set<String> resources=new HashSet<>();
        public int width(String text){return text.length()*6;}
        public void box(int x,int y,int w,int h,int color){check(w>0&&h>0,"invalid rectangle");inside(y,h);}
        public void text(String t,int x,int y,int color){
            inside(y,9);
            if(clipped)check(x+width(t)<=limit,"overflow "+t+" "+(x+width(t)-limit));
        }
        public void texture(String name,int x,int y,int w,int h){
            inside(y,h);
            if(name.startsWith("item/")||name.startsWith("bestiary/")||name.equals("chronicle")){
                String path="/assets/echopantheons/textures/"+(name.startsWith("item/")?"":"gui/")+name+".png";
                if(resources.add(name))check(getClass().getResource(path)!=null,"missing "+path);
            }else throw new AssertionError(name);
        }
        public void item(String id,int x,int y){inside(y,16);check(Content.ITEMS.containsKey(id)||Content.VANILLA.containsKey(id),"icon "+id);}
        public void clip(int x,int y,int w,int h){
            check(!clipped,"nested clip");clipped=true;limit=x+w;top=y;bottom=y+h;
        }
        public void unclip(){check(clipped,"clip lost");clipped=false;}
    }
    static final Layout layout=new Layout();
    static void render(Page page){
        check(page!=null&&!page.hide&&!page.rows.isEmpty(),page==null?"null":"empty page "+page.title);
        largest=Math.max(largest,page.encode().length);pages++;
        for(int[] size:new int[][]{{320,240},{427,240},{550,350},{854,480}}){
            int w=size[0],h=size[1],x=(w-316)/2,y=(h-222)/2;
            BookView view=new BookView(page);
            view.draw(layout,w,h,0,0);
            for(int i=0;i<8;i++)check(view.click(x+15,y+44+i*18)==TAB+i,"unreachable tab");
            check(view.click(x+283,y+11)==CLOSE,"close");
            do{
                view.draw(layout,w,h,x+140,y+80);
                if(view.scroll()==view.range())break;
                int old=view.scroll();view.scroll(109);
                check(view.scroll()>old,"stuck turning a page");
            }while(true);
            check(!layout.clipped,"scissor leak");view.first();check(view.scroll()==0,"scrolling");
        }
    }
    static int find(Page page,String title){
        for(Page.Row row:page.rows)if(row.button>=0&&row.text.contains(title))return row.button;
        throw new AssertionError(page.title+" missing button "+title);
    }
    static void click(Guest p,String label){
        p.world.now++;
        Journal.click(p,p.page.nonce,find(p.page,label));
    }
    static void pages(){pages(Language.RU);}
    static void pages(Language language){
        SandboxWorld w=new SandboxWorld();Guest p=w.guest();p.language=language;
        for(String id:Roster.ALL.keySet()){
            p.data().meet(id);
            Journal.open(p,"creature:"+id,null);LanguageChecks.validate(p.page,p.lang());render(p.page);
            if(Content.RITES.containsKey(id)){
                p.data().win(id);
                for(String path:new String[]{"plan:","rite:","select:"}){
                    Journal.open(p,path+id,null);LanguageChecks.validate(p.page,p.lang());render(p.page);
                }
            }
        }
        for(String id:Content.ITEMS.keySet()){
            Journal.open(p,"item:"+id,null);LanguageChecks.validate(p.page,p.lang());render(p.page);p.data().owe(id,1);
            for(String source:Content.SOURCES.getOrDefault(id,Collections.emptySet()))
                find(p.page,language.mob(Roster.ALL.get(source)));
            if(id.equals("thor_seal"))find(p.page,language.mob(Roster.ALL.get("odin")));
            if(id.equals("shell_chip"))find(p.page,language.item("cucumber"));
            if(id.equals("honey_offering"))find(p.page,language.mob(Roster.ALL.get("thor")));
        }
        for(String key:Content.VANILLA.keySet())p.data().owe(key,1);
        for(String id:new String[]{"home","regions","bestiary","rituals","recipes","map","charm","claims","school:challenges"}){
            Journal.open(p,id,null);LanguageChecks.validate(p.page,p.lang());render(p.page);
        }
        for(int i=0;i<12;i++){
            Journal.open(p,"group:"+i,null);LanguageChecks.validate(p.page,p.lang());render(p.page);
        }
        for(int i=0;i<6;i++)for(String mode:new String[]{"region","bestiary","rituals"}){
            Journal.open(p,"school:"+mode+i,null);LanguageChecks.validate(p.page,p.lang());render(p.page);
        }
    }

    static void buttons(){
        SandboxWorld w=new SandboxWorld();Guest p=w.guest(),friend=w.guest();
        p.login();p.login();check(p.count("pantheon_codex")==1,"repeat login");
        check(Journal.use(p),"codex");
        Page home=p.page;int index=find(home,"Первый призыв");
        Journal.click(p,home.nonce+1,index);check(home==p.page,"wrong nonce");
        w.now++;Journal.click(p,home.nonce,99999);check(home==p.page,"bad index");
        w.now++;Journal.click(p,home.nonce,index);check(p.page.title.equals("Тор"),"navigation");
        w.now++;Journal.click(p,p.page.nonce,BACK);check(p.page.title.equals(home.title),"back");
        Journal.open(p,"rite:thor",null);
        for(Row row:p.page.rows)check(!row.text.contains("Скопировать"),"unearned page");
        p.data().discover("thor");p.give("paper",2,"");Journal.open(p,"rite:thor",null);
        Page issued=p.page;int copy=find(issued,"Скопировать");click(p,"Скопировать");
        check(p.count("paper")==1,"paper price");
        w.now++;Journal.click(p,issued.nonce,copy);check(p.count("paper")==1,"copy replay");
        p.hold("copied_page");friend.give("copied_page",1,p.tag());
        check(Journal.use(friend)&&friend.data().known("thor")&&!friend.data().defeated("thor")
            &&friend.count("thor_seal")==0,"leaked victory");
        p.data().disconnect();w.now++;Journal.click(p,p.page.nonce,copy);check(p.count("paper")==1,"closed session");
        Journal.open(p,"rite:thor",null);w.now+=12001;click(p,"Скопировать");check(p.count("paper")==1,"expired session");
        w.place(CENTER,"runic_altar",0);
        check(Journal.block(p,CENTER),"altar not opened");
        p.position=CENTER.offset(11,0);
        Journal.open(p,"rite:thor",null);click(p,"недостающие блоки");
        check(p.page.hide&&p.page.marks.size()==8,"missing blueprint");
        Hints.receive(p.page);
        check(Hints.blocks.size()==8,"hints missing");
        final int[] vertices={0};
        Glyphs.blueprint((x,y,z,c)->vertices[0]++,Hints.blocks,p.x(),p.y(),p.z(),45);
        check(vertices[0]>0&&vertices[0]%4==0,"invalid geometry");
        for(int i=0;i<10;i++)Hints.tick((q,c,f)->c.index==0);
        check(Hints.blocks.size()==7,"fixed cells not hidden");
        for(int i=0;i<1190;i++)Hints.tick((q,c,f)->false);
        check(Hints.blocks.isEmpty(),"overlay not timed out");
        p.position=CENTER.offset(0,2);Journal.block(p,CENTER);
        p.position=CENTER.offset(9,0);click(p,"Снять алтарь");
        check(w.at(CENTER).equals("runic_altar")&&p.count("runic_altar")==0,"remote packing");
        p.position=CENTER.offset(0,2);Journal.block(p,CENTER);p.denied=true;
        click(p,"Снять алтарь");check(w.at(CENTER).equals("runic_altar"),"protection bypass");
    }
    static void gallery(){
        SandboxWorld w=new SandboxWorld();
        Guest p=w.guest(),observer=w.guest();
        Journal.open(p,"claims",null);
        click(p,"Галерея побед");LanguageChecks.validate(p.page,p.lang());render(p.page);
        Honors.toggle(p);check(!Honors.worn(p.data()),"cannot wear an unearned award");
        p.data().win("nameless");p.data().flag("heavens",true);
        p.data().win("thor");p.data().win("thor");
        Journal.open(p,"home",null);
        render(p.page);click(p,"Галерея побед");LanguageChecks.validate(p.page,p.lang());render(p.page);
        check(p.page.subtitle.contains("2/41"),"count each rite once");
        Page entry=p.page;int btn=find(entry,"Надеть венец");
        click(p,"Надеть венец");LanguageChecks.validate(p.page,p.lang());render(p.page);
        w.now++;Journal.click(p,entry.nonce,btn);
        check(Honors.worn(p.data())&&!Honors.worn(observer.data()),"personal cosmetic and replay");
        w.archive.read(w.archive.snapshot());
        check(Honors.worn(p.data()),"saved choice");
        for(int i=0;i<6;i++){
            Journal.open(p,"gallery:"+i,null);LanguageChecks.validate(p.page,p.lang());render(p.page);
            if(i==0)find(p.page,"Тор  ×2");
        }
        Journal.open(p,"gallery",null);click(p,"Скрыть венец");
        check(!Honors.worn(p.data())&&p.data().has("heavens"),"hide without losing unlock");
        check(Mesh.diadem().roots.get(0).children.get(0).vertices.length>100,"worn model");
        Meter.receive(Honors.encode(73,true));Meter.receive(Honors.encode(81,true));
        check(Honors.shows(73)&&Honors.shows(81)&&!Honors.shows(0),"visible owners");
        Meter.receive(Honors.encode(73,false));
        check(!Honors.shows(73)&&Honors.shows(81),"stop tracking");
        Honors.clear();check(!Honors.shows(81),"disconnect");
    }
    static void shopping(){
        Guest p=new SandboxWorld().guest();
        p.give("stone_bricks",5,"");
        for(Language language:new Language[]{Language.RU,Language.EN})for(boolean creative:new boolean[]{false,true}){
            p.language=language;p.creative=creative;
            Journal.open(p,"supplies:thor",null);
            render(p.page);
            boolean count=false,hint=false;
            for(Row r:p.page.rows){
                if(r.text.contains(creative?"x16":"5/16"))count=true;
                if(r.text.contains(language==Language.EN?"In bag /":"В сумке /"))hint=true;
            }
            check(count&&hint!=creative,"supply hints and quantities");
        }
    }
    static void backToItem(){
        SandboxWorld w=new SandboxWorld();
        Guest p=w.guest();
        Journal.open(p,"group:4",null);
        Row last=null;
        for(Row r:p.page.rows)if(r.button>=0)last=r;
        check(last!=null&&last.button>12,"short item list");
        w.now++;Journal.click(p,p.page.nonce,last.button);
        w.now++;Journal.click(p,p.page.nonce,BACK);
        check(p.page.focus==last.button,"lost the selected link");
        BookView view=new BookView(p.page);
        view.draw(layout,320,240,1,1);
        check(view.scroll()>0,"returned to start");
        boolean reachable=false;
        for(int y=46;y<196;y++)if(view.click(122,y)==last.button)reachable=true;
        check(reachable,"click the row after returning");
        view.first();view.invalidate();view.draw(layout,320,240,1,1);
        check(view.scroll()==0,"resize undid user input");
    }
    public static void main(String[] args){
        pages();buttons();gallery();backToItem();shopping();
        System.out.println("Journal PASS "+pages+" pages × 4 viewports. Largest payload "+largest+" bytes.");
    }
}
