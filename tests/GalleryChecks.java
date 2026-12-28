package dev.echopantheons;

import dev.echopantheons.BookView.Picture;
import java.io.*;
import java.util.*;
import static dev.echopantheons.Page.*;
import static dev.echopantheons.SandboxWorld.check;

/** Test the actual page, standalone portraits and every equipment combination. */
public final class GalleryChecks {
    private static File out;
    private static final class Screen extends JournalChecks.Layout {
        Picture tile;
        final Set<String> seen=new HashSet<>();
        final Set<String> labels=new HashSet<>();
        final Map<String,Portrait.Skin> skins=new HashMap<>();
        int count;
        public void text(String label,int x,int y,int c){
            super.text(label,x,y,c);labels.add(label);
        }
        public void draw(Picture frame,int x,int y,int size){
            super.draw(frame,x,y,size);
            check(tile==null,"multiple uploads");
            tile=frame;
        }
        public Portrait.Skin loadSkin(String key){
            count++;
            seen.add(key);
            try{
                if(!skins.containsKey(key))skins.put(key,PortraitChecks.skin(key));
                return skins.get(key);
            }catch(IOException e){throw new AssertionError(e);}
        }
        int render(Showcase v,String file)throws IOException{
            labels.clear();tile=null;
            v.draw(this,0,0,0,0);
            check(tile!=null&&tile.revision>0,file+" no image");
            check(tile.size==256,file);
            int revision=tile.revision;
            int n=count;
            int hash=Arrays.hashCode(tile.pixels);
            if(file!=null)PortraitChecks.write(out,file,tile);
            tile=null;
            v.draw(this,0,0,0,0);
            check(revision==tile.revision&&count==n,file+" double frame");
            return hash;
        }
    }
    private static Showcase open(String id){
        Page.Row row=new Page.Row(Content.ITEMS.containsKey(id)?PICTURE:PORTRAIT,id,"",-1);
        check(Showcase.accepts(row),"missing card "+id);
        return new Showcase(row,Language.RU);
    }
    private static void items(Screen g)throws IOException{
        int count=0,flat=0;
        for(Content.Def d:Content.ITEMS.values()){
            if(d.block&&!d.seed){
                check(!Showcase.accepts(new Page.Row(PICTURE,d.id,"",-1)),"no sprite "+d.id);
                continue;
            }
            Showcase v=open(d.id);
            if(d.armor||Content.HELD.containsKey(d.id)){
                int single=g.render(v,"piece-"+d.id);
                if(!Handling.of(d.id).isEmpty()){
                    for(Handling study:Handling.of(d.id)){
                        v.click(43,139);
                        check(v.end()==study.frames-1,d.id+" clock");
                        int rest=g.render(v,null); // Each clip has a fixed camera fitted to its entire path.
                        v.seek(Handling.PAD+study.lead+3);
                        check(g.render(v,"move-"+d.id+"-"+study.kind)!=rest,d.id+" static");
                        v.seek(v.end());
                        check(g.render(v,null)==rest,d.id+" drift");
                        v.adjust(0);v.advance();
                        check(g.render(v,null)==rest,d.id+" loop");
                    }
                    v.click(43,139);
                    check(g.render(v,null)==single,d.id+" study cycle");
                }
                v.click(42,40);g.render(v,"stand-"+d.id);
                v.click(42,40);check(single==g.render(v,null),"reset "+d.id);
                v.click(44,119);count++;
            }
            g.tile=null;
            v.draw(g,0,0,0,0);
            check(g.tile==null,"sprite "+d.id);
            flat++;
        }
        check(flat==205&&count==49,"inventory "+count+" / "+flat);
        for(String bad:new String[]{"","stone","../","bronze","relic/na"}){
            for(int kind:new int[]{PICTURE,PORTRAIT,CARD})
                check(!Showcase.accepts(new Page.Row(kind,bad,"",-1)),"invalid card "+bad);
        }
    }
    private static int creatures(Screen g)throws IOException{
        int n=0;
        Set<Integer> unique=new HashSet<>();
        for(Roster.Kind k:Roster.ALL.values()){
            Showcase v=open(k.id);
            int initial=g.render(v,"mob-"+k.id);
            check(unique.add(initial),"repeated "+k.id);
            int poses=2+(k.aquatic?1:0)+(k.flying?1:0);
            for(int i=Performance.HELLO;i<=Performance.ARRIVE;i++)if(MotionBook.take(k.id,i)!=null)poses++;
            for(int i=0;i<poses;i++){
                v.seek(11);g.render(v,"move-"+k.id+"-"+i);
                v.click(53,138);
                n++;
            }
            check(g.render(v,null)==initial,"cycle "+k.id);
        }
        return n;
    }
    private static void fitting(Screen g)throws IOException{
        Showcase v=open("heavens");
        g.render(v,"crown");
        v.click(55,43);
        Set<Integer> unique=new HashSet<>();
        int first=g.render(v,null);
        for(int i=0;i<5;i++){
            int seen=g.count;
            for(int j=0;j<30;j++){
                String name=Content.SCHOOL[i]+"-"+j;
                int a=g.render(v,"wear-"+name);
                check(unique.add(a),"crowned "+name);
                v.click(55,120);
                int b=g.render(v,null);
                check(unique.add(b),"plain "+name);
                v.click(55,120);
                v.click(73,98);
            }
            check(g.count-seen==(i==0?29:33),"reloading identical armour "+(g.count-seen));
            v.click(77,67);
        }
        check(unique.size()==300&&g.render(v,null)==first,"outfit cycle");
        check(g.seen.size()==124,"missing texture "+g.seen.size());
        for(int i=0;i<30;i++){
            for(int j=0;j<3;j++){
                v.seek(v.end()/4);
                g.render(v,"stride-"+i+"-"+j);
                v.click(50,139);
            }
            v.click(76,99);
        }
        v.click(75,95);
        v.seek(0);
        int start=g.render(v,null);
        v.click(152,98);check(v.dragging(),"drag");
        v.drag(210,133);check(start!=g.render(v,"spin"),"turn");
        v.click(49,177);check(start==g.render(v,null),"recentre");
        v.click(77,178);check(start!=g.render(v,null),"zoom");
        v.click(154,203);v.click(130,100);v.drag(110,90);
        check(start!=g.render(v,null),"pan");
        v.click(49,177);check(start==g.render(v,null),"restore");
    }
    private static void book(Screen g){
        ClientPrefs.LOCAL.refresh(false,true);
        Showcase steady=open("nameless");
        g.tile=null;steady.draw(g,0,0,0,0);Picture first=g.tile;
        int n=first.revision;
        steady.advance();g.tile=null;steady.draw(g,0,0,0,0);
        check(g.tile==first&&first.revision==n,"reduced motion ignored");
        steady.adjust(0);steady.advance();g.tile=null;steady.draw(g,0,0,0,0);
        check(first.revision==n+1,"cannot unpause");
        ClientPrefs.LOCAL.refresh(false,false);
        for(boolean en:new boolean[]{false,true}){
            for(String key:new String[]{"sacred_owl","mjolnir","heavens","linen_strip"}){
                Page page=new Page();
                int type=Content.ITEMS.containsKey(key)?PICTURE:PORTRAIT;
                page.english=en;page.nonce=777;
                page.add(type,key,key,-1);
                for(int i=0;i<15;i++)page.text("...");
                BookView b=new BookView(Page.decode(page.encode()));
                for(int[] wh:new int[][]{{320,240},{427,240},{550,350},{854,480}}){
                    int w=wh[0],h=wh[1],x=(w-316)/2,y=(h-222)/2;
                    b.draw(g,w,h,x+135,y+76);
                    b.click(x+175,y+62);check(!b.viewing(),"not a picture");
                    int r=b.click(x+144,y+52);
                    check(r<0&&r!=BACK&&r!=CLOSE&&b.viewing(),"local click "+key);
                    for(int i=0;i<2;i++){
                        g.tile=null;b.draw(g,w,h,0,0);
                        b.tick();b.scroll(1);b.first();b.last();b.turn(-1);
                        if(i==0)b.click(x+52,y+44);
                    }
                    b.click(x+43,y+196);
                    check(!b.viewing()&&b.nonce()==777&&b.scroll()==0,"back to page");
                }
            }
        }
        open("sacred_owl").draw(new JournalChecks.Layout(),0,0,0,0);
        Showcase empty=open("mjolnir");
        empty.click(55,43);
        empty.draw(new JournalChecks.Layout(),0,0,0,0);
    }
    public static void main(String[] args)throws Exception{
        if(args.length>0){out=new File(args[0]);out.mkdirs();}
        Screen g=new Screen();
        int n=creatures(g);
        items(g);fitting(g);book(g);
        System.out.println("73 creatures in "+n+" poses, 205 sprites, 50 pieces and 300 outfits in the book");
    }
}
