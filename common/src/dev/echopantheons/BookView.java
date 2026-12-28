package dev.echopantheons;

import static dev.echopantheons.Page.*;
import java.util.*;

/** One pixel-accurate layout shared by both Minecraft font and graphics backends. */
public final class BookView {
    public interface Canvas {
        int width(String text);
        void box(int x,int y,int w,int h,int argb);
        void text(String label,int x,int y,int argb);
        void texture(String name,int x,int y,int w,int h);
        void item(String key,int x,int y);
        void clip(int x,int y,int w,int h);
        void unclip();
        // loadSkin returns ARGB pixels from the active pack. A missing
        // texture leaves the ordinary bestiary portrait usable.
        Portrait.Skin loadSkin(String kind);
        void draw(Picture tile,int x,int y,int size);
    }
    static final class Picture {
        final int size;
        final int[] pixels;
        int revision;
        Picture(int size){this.size=size;pixels=new int[size*size];}
    }
    private static final int PAPER=0xffffe9ab,INK=0xff412c33,RUST=0xff853727,FADE=0xff73543e,
        GREEN=0xff1f6048,GOLD=0xffffcd68,BLUE=0xff253b5a;
    public static final int W=316,H=222;
    private static final int TOP=37,BOTTOM=187,X=106,WIDTH=183,HEIGHT=BOTTOM-TOP;
    private final Page page;
    private PreferencePage prefs;
    static abstract class Panel {
        abstract void advance();
        abstract void seek(int to);
        abstract void adjust(int by);
        abstract int end();
        abstract boolean dragging();
        abstract void drag(int x,int y);
        abstract void click(int x,int y);
        abstract String draw(Canvas g,int x,int y,int mouseX,int mouseY);
    }
    private Panel replay;
    public boolean viewing(){return replay!=null;}
    public boolean panel(){return settings()||viewing();}
    public void tick(){if(replay!=null)replay.advance();}
    public boolean leavePanel(){
        if(viewing()){replay=null;return true;}
        return leaveSettings();
    }
    private boolean localEnglish;
    public void language(boolean en){localEnglish=en;}
    public boolean settings(){return prefs!=null;}
    public boolean leaveSettings(){if(prefs==null)return false;prefs=null;return true;}
    public void adjust(int dx){
        if(prefs!=null)prefs.change(dx);
        else if(viewing())replay.adjust(dx);
    }
    private final List<Line> lines=new ArrayList<>();
    private boolean initial=true;
    private int leaf(){return scroll/HEIGHT;}
    public void turn(int by){
        if(!laidOut||prefs!=null)return;
        if(viewing()){replay.adjust(by*10);return;}
        scroll=Math.min(max,Math.max(0,scroll+by*HEIGHT));
    }
    private int scroll,max,selected=CLOSE;
    private int mx,my,offsetX,offsetY,knobY,knobHeight;
    private String tooltip="";
    private boolean laidOut;
    private static final int PASS=-15,UP=-16,DOWN=-17,SLIDER=-18;

    static final class Line {
        final Row row;
        final List<String> words;
        final int top,height;
        Line(Row row,List<String> words,int top,int height){
            this.row=row;this.words=words;this.top=top;this.height=height;
        }
    }
    public BookView(Page data){page=data;localEnglish=data.english;}
    public int nonce(){return page.nonce;}
    public void invalidate(){laidOut=false;}
    public int scroll(){return scroll;}
    public int range(){return max;}
    public void scroll(int pixels){
        if(prefs!=null){prefs.move(Integer.signum(pixels));return;}
        if(viewing()){if(pixels!=0)replay.adjust(Integer.signum(pixels));return;}
        turn(Integer.signum(pixels));
    }
    public void first(){if(viewing())replay.seek(0);else scroll=0;}
    public void last(){if(viewing())replay.seek(replay.end());else scroll=max;}
    public void drag(int x,int y){
        if(viewing())replay.drag(x-offsetX,y-offsetY);
        else drag(y);
    }
    public void drag(int y){
        int range=HEIGHT-knobHeight;
        if(range>0){
            int at=Math.min(range,Math.max(0,y-offsetY-TOP-knobHeight/2));
            scroll=HEIGHT*((at*(max/HEIGHT)+range/2)/range);
        }
    }
    public boolean slider(){return viewing()?replay.dragging():selected==SLIDER;}
    private boolean layerButton(int y){return over(X+125,y+26,58,16);}
    public int click(int x,int y){
        mx=x-offsetX;my=y-offsetY;selected=PASS;
        if(!laidOut)return PASS;
        if(over(282,10,14,14))selected=CLOSE;
        if(over(12,192,74,19)){
            if(leavePanel())return PASS;
            if(!page.back||mx>=64){prefs=new PreferencePage(ClientPrefs.LOCAL);return PASS;}
            selected=BACK;
        }
        if(viewing()){
            if(selected==CLOSE)return CLOSE;
            replay.click(mx,my);
            return PASS;
        }
        for(int i=0;i<TABS.length;i++)if(over(12,42+i*18,75,17))selected=TAB+i;
        if(prefs!=null){
            if(selected==CLOSE||selected>=0){prefs=null;return selected;}
            prefs.click(mx,my);
            return PASS;
        }
        if(over(X,TOP,WIDTH,HEIGHT)){
            int a=my-TOP+scroll;
            for(Line line:lines)if(a>=line.top&&a<line.top+line.height-1){
                if(line.row.kind==REPLAY){replay=BattlePage.open(line.row,page.english);return PASS;}
                if(Showcase.accepts(line.row)&&over(X,TOP+line.top-scroll+2,62,62)){
                    replay=new Showcase(line.row,Language.of(page.english));return PASS;
                }
                if(line.row.button<0)continue;
                if(line.row.kind==PLAN&&!layerButton(TOP+line.top-scroll))continue;
                selected=line.row.button;break;
            }
        }
        if(max>0){
            if(over(289,TOP,8,HEIGHT))selected=SLIDER;
            if(over(X,193,22,14)&&scroll>0)selected=UP;
            if(over(272,193,22,14)&&scroll<max)selected=DOWN;
        }
        if(selected==UP)turn(-1);
        if(selected==DOWN)turn(1);
        if(selected==SLIDER)drag(my+offsetY);
        return selected==CLOSE||selected==BACK||selected>=0?selected:PASS;
    }
    static String fit(Canvas g,String label,int w){
        if(g.width(label)<=w)return label;
        int n=label.length();
        while(n>0&&g.width(label.substring(0,n)+"..")>w)n--;
        return label.substring(0,n)+"..";
    }
    static List<String> wrap(Canvas g,String label,int width){
        ArrayList<String> out=new ArrayList<>();
        for(String paragraph:label.split("\n")){
            String line="";
            for(String word:paragraph.split(" ")){
                String combined=line.isEmpty()?word:line+" "+word;
                if(g.width(combined)>width&&!line.isEmpty()){out.add(line);line="";}
                while(g.width(word)>width&&word.length()>1){
                    int j=1;
                    while(j<word.length()&&g.width(word.substring(0,j+1))<=width)j++;
                    out.add(word.substring(0,j));word=word.substring(j);
                }
                line=line.isEmpty()?word:line+" "+word;
            }
            if(!line.isEmpty())out.add(line);
        }
        return out;
    }
    private void measure(Canvas g){
        lines.clear();
        List<Line> entries=new ArrayList<>(page.rows.size());
        for(Row r:page.rows){
            int w=WIDTH-4;
            if(r.kind==PORTRAIT||r.kind==PICTURE)w-=72;
            if(r.kind==GOOD||r.kind==BAD)w-=12;
            if(r.kind==HEAD)w-=5;
            if(r.kind==LINK||r.kind==CARD||r.kind==BUTTON||r.kind==WARN||r.kind==REPLAY)w-=r.icon.isEmpty()?14:35;
            List<String> words=r.kind==PLAN||r.kind==RECIPE?Collections.emptyList():wrap(g,r.text,w);
            int h=Math.max(12,words.size()*11+3);
            switch(r.kind){
                case HEAD:h+=5;break;
                case LINK:case CARD:case BUTTON:case WARN:case REPLAY:h=Math.max(r.icon.isEmpty()?18:22,h+4);break;
                case PORTRAIT:case PICTURE:h=Math.max(68,h+4);break;
                case PLAN:h=132;break;
                case RECIPE:h=65;break;
            }
            if(h<=HEIGHT)entries.add(new Line(r,words,0,h));
            else{
                // Long paragraphs such as lists of coordinates break at complete lines.
                for(int first=0;first<words.size();){
                    int count=Math.min(12,words.size()-first);
                    if(words.size()-first==count+1)count--;
                    List<String> part=words.subList(first,first+count);
                    int height=11*count+7;
                    if(r.kind==PORTRAIT||r.kind==PICTURE)height=Math.max(68,height);
                    entries.add(new Line(r,part,0,height));first+=count;
                }
            }
        }
        int y=0,focus=-1;
        for(int i=0;i<entries.size();i++){
            Line line=entries.get(i);
            int keep=line.height;
            int last=i;
            if(line.row.kind==HEAD&&i+1<entries.size()){
                last++;keep+=entries.get(last).height;
            }
            if(last+1<entries.size()&&(entries.get(last+1).row.kind==RECIPE||entries.get(last+1).row.kind==REPLAY))
                keep+=entries.get(last+1).height;
            // Prefer a complete move, including its replay, on one leaf.
            if(line.row.kind==HEAD){
                int group=line.height;
                for(int j=i+1;j<entries.size()&&j<=i+4;j++){
                    int type=entries.get(j).row.kind;
                    if(type!=TEXT&&type!=REPLAY)break;
                    group+=entries.get(j).height;
                    if(type==REPLAY&&group<=HEIGHT){keep=group;break;}
                }
            }
            if(keep>HEIGHT)keep=line.height;
            int used=y%HEIGHT;
            if(used+keep>HEIGHT)y+=HEIGHT-used;
            if(focus<0&&page.focus>=0&&line.row.button==page.focus)focus=y/HEIGHT;
            lines.add(new Line(line.row,line.words,y,line.height));y+=line.height;
        }
        max=Math.max(0,(y-1)/HEIGHT)*HEIGHT;
        if(initial&&focus>=0)scroll=focus*HEIGHT;
        initial=false;
        scroll=Math.min(scroll,max);
        laidOut=true;
    }
    private boolean over(int x,int y,int w,int h){return mx>=x&&mx<x+w&&my>=y&&my<y+h;}
    private void box(Canvas g,int x,int y,int w,int h,int color){g.box(offsetX+x,offsetY+y,w,h,color);}
    private void text(Canvas g,String label,int x,int y,int color){g.text(label,offsetX+x,offsetY+y,color);}
    private void icon(Canvas g,String id,int x,int y){
        if(id.isEmpty())return;
        if(id.startsWith("@"))g.texture("bestiary/"+id.substring(1),offsetX+x-1,offsetY+y-1,18,18);
        else g.item(id,offsetX+x,offsetY+y);
    }
    private void words(Canvas g,Line row,int x,int y,int color){
        for(String word:row.words){text(g,word,x,y,color);y+=11;}
    }
    private void row(Canvas g,Line f,int y){
        Row e=f.row;
        int h=f.height;
        boolean hover=(e.button>=0||e.kind==REPLAY)&&my>=TOP&&my<BOTTOM&&over(X,y,WIDTH,h-1);
        if(e.kind==PLAN)hover=hover&&layerButton(y);
        if(hover&&e.button>=0)selected=e.button;
        int mid=y+(h-f.words.size()*11)/2+1;
        switch(e.kind){
            case HEAD:
                box(g,X,y+2,2,h-7,0xffba702f);words(g,f,X+5,mid,RUST);break;
            case GOOD:case BAD:
                int c=e.kind==GOOD?GREEN:RUST;
                box(g,X+1,mid,8,8,c);
                text(g,e.kind==GOOD?"+":"!",X+(e.kind==GOOD?2:4),mid,PAPER);
                words(g,f,X+13,mid,c);break;
            case PORTRAIT:case PICTURE:
                boolean inspect=Showcase.accepts(e);
                boolean focus=inspect&&over(X,y+2,62,62);
                box(g,X,y+2,62,62,focus?GREEN:0xff986336);
                box(g,X+1,y+3,60,60,0xff1c2a43);
                box(g,X+5,y+5,52,1,0xff607389);
                box(g,X+5,y+60,52,1,0xff473d59);
                if(e.kind==PORTRAIT)g.texture("bestiary/"+e.icon,offsetX+X+3,offsetY+y+5,56,56);
                else g.texture("item/"+e.icon,offsetX+X+7,offsetY+y+9,48,48);
                if(inspect){
                    box(g,X+50,y+52,11,11,focus?GREEN:0xff314566);
                    box(g,X+52,y+57,7,1,GOLD);box(g,X+55,y+54,1,7,GOLD);
                    if(focus)tooltip=page.english?"Inspect":"Осмотреть";
                }
                words(g,f,X+68,y+6,INK);break;
            case REPLAY:
                box(g,X,y,WIDTH,h-1,hover?0xff316a6e:0xff254956);
                for(int i=0;i<5;i++)box(g,X+8+i,y+h/2-5+i,1,10-i*2,GOLD);
                words(g,f,X+24,mid,PAPER);break;
            case LINK:case BUTTON:case WARN:case CARD:
                boolean bold=e.kind==BUTTON||e.kind==WARN;
                int base=bold?(e.kind==WARN?0xff833d2e:0xff254956):(e.kind==CARD?0x336a733a:0x266b4734);
                box(g,X,y,WIDTH,h-1,hover?(bold?0xff316a6e:0x55c4722e):base);
                box(g,X,y+h-2,WIDTH,1,bold?0xff41343a:0x687a4e31);
                if(hover)box(g,X,y,2,h-1,0xffc77732);
                if(!e.icon.isEmpty())icon(g,e.icon,X+4,y+(h-16)/2-1);
                words(g,f,X+(e.icon.isEmpty()?5:25),mid,bold?0xffffefbb:INK);
                if(e.button>=0)text(g,">",X+WIDTH-10,y+(h-9)/2,bold?GOLD:RUST);
                break;
            case PLAN:plan(g,e,y);break;
            case RECIPE:recipe(g,e,y);break;
            default:words(g,f,X+1,y+2,INK);
        }
    }
    private void recipe(Canvas g,Row row,int y){
        int index=Integer.parseInt(row.icon);
        if(index<0||index>=Content.RECIPES.size())return;
        Content.Recipe r=Content.RECIPES.get(index);
        for(int i=0;i<9;i++){
            int x=X+14+19*(i%3),a=y+3+19*(i/3);
            box(g,x,a,18,18,0xff805532);box(g,x+1,a+1,17,17,0xffd0a669);
            if(i>=r.slots.length||r.slots[i].equals("."))continue;
            String key=r.slots[i];
            icon(g,key,x+1,a+1);
            if(my>=TOP&&my<BOTTOM&&over(x,a,18,18))tooltip=Language.of(page.english).item(key);
        }
        box(g,X+80,y+30,22,3,RUST);
        for(int i=0;i<6;i++)box(g,X+98+i,y+25+i,2,13-2*i,RUST);
        box(g,X+114,y+19,26,26,0xff7c4c30);
        box(g,X+115,y+20,24,24,0xffd6af6b);
        icon(g,r.output,X+119,y+24);
        if(my>=TOP&&my<BOTTOM&&over(X+114,y+19,26,26))tooltip=Language.of(page.english).item(r.output);
        text(g,"x"+r.count,X+144,y+28,INK);
    }
    private void plan(Canvas g,Row row,int y){
        Blueprint b=Blueprint.get(row.icon);if(b==null)return;
        int level=Integer.parseInt(row.text);
        int radius=b.planRadius();
        int unit=119/(radius*2+1),cx=X+61,cy=y+64;
        int edge=(radius*2+1)*unit;
        box(g,cx-edge/2-2,cy-edge/2-2,edge+3,edge+3,0xff745038);
        box(g,cx-edge/2-1,cy-edge/2-1,edge+1,edge+1,0xff344258);
        for(int x=-radius;x<=radius;x++)for(int z=-radius;z<=radius;z++){
            int a=cx+x*unit-unit/2,h=cy+z*unit-unit/2;
            boolean over=my>=TOP&&my<BOTTOM&&over(a,h,unit,unit);
            if(over)tooltip=x+","+level+","+z;
            box(g,a,h,unit-1,unit-1,over?0xff697e91:x==0||z==0?0xff4b6372:0xff27344a);
        }
        for(Blueprint.Cell c:b.cells){
            if(c.offset.y!=level)continue;
            int a=cx+c.offset.x*unit-unit/2,h=cy+c.offset.z*unit-unit/2;
            int color=Blueprint.INKS[c.symbol()];
            boolean over=my>=TOP&&my<BOTTOM&&over(a,h,unit,unit);
            box(g,a,h,unit-1,unit-1,over?0xffffffff:color);
            if(unit>=7)box(g,a+1,h+1,unit-3,1,0x88ffffff);
            if(over)tooltip=c.offset+"  "+c.label(Language.of(page.english));
        }
        int x=X+125;
        text(g,page.english?"North ^":"Север ^",x,y+3,INK);
        text(g,"Y = "+level,x,y+15,RUST);
        if(row.button>=0){
            boolean on=layerButton(y)&&my>=TOP&&my<BOTTOM;
            box(g,x,y+26,58,16,on?0xff316a6e:0xff254956);
            box(g,x,y+41,58,1,on?GOLD:INK);
            String caption=page.english?"Layer":"Этот слой";
            text(g,fit(g,caption,54),x+2,y+30,on?GOLD:PAPER);
            if(on)tooltip=(page.english?"Highlight only Y = ":"Подсветить только Y = ")+level;
        }
        String[] legend=page.english?new String[]{"Altar","Marker","Device","Seal","Block","Water"}:
            new String[]{"Алтарь","Знак","Обряд","Печать","Опора","Вода"};
        int[] colors=Blueprint.INKS;
        for(int i=0;i<6;i++){
            int h=y+48+13*i;
            box(g,x,h,8,8,INK);box(g,x+1,h+1,6,6,colors[i]);text(g,legend[i],x+11,h,INK);
        }
    }

    public void draw(Canvas g,int w,int h,int mouseX,int mouseY){
        offsetX=(w-W)/2;offsetY=(h-H)/2;mx=mouseX-offsetX;my=mouseY-offsetY;
        if(!laidOut)measure(g);
        tooltip="";selected=PASS;
        g.texture("chronicle",offsetX,offsetY,W,H);
        icon(g,"pantheon_codex",14,14);
        text(g,page.english?"Chronicle":"Летопись",34,18,GOLD);
        if(!viewing())for(int i=0;i<TABS.length;i++){
            int y=42+i*18;
            boolean on=over(12,y,75,17);
            if(on)selected=TAB+i;
            if(on||i==page.tab){
                box(g,12,y,72,17,on?0xff435475:0xff304362);
                box(g,12,y,2,17,on?PAPER:GOLD);
            }
            icon(g,ICONS[i],14,y);
            String name=Language.of(page.english).tab(i);
            text(g,fit(g,name,55),32,y+5,i==page.tab?GOLD:0xfffcebc8);
        }
        boolean close=over(282,10,14,14);
        if(close)selected=CLOSE;
        box(g,282,10,14,14,close?RUST:0x44844c2f);text(g,"x",286,13,close?PAPER:INK);
        boolean back=(page.back||panel())&&over(12,192,panel()?74:52,19);
        if(back)selected=BACK;
        if(page.back||panel())text(g,(settings()?localEnglish:page.english)?"< Back":"< Назад",16,198,back?PAPER:GOLD);
        if(settings()){
            prefs.draw(g,offsetX,offsetY,mx,my,localEnglish);
            return;
        }
        if(viewing()){
            tooltip=replay.draw(g,offsetX,offsetY,mx,my);
            hover(g,w,h);return;
        }
        boolean gear=over(page.back?64:12,192,page.back?22:74,19);
        box(g,page.back?64:12,192,page.back?21:73,19,gear?0xff455a79:0xff2a3a56);
        int color=gear?PAPER:GOLD;
        for(int i=0;i<3;i++){
            int y=197+4*i;
            box(g,69,y,11,1,color);
            box(g,i==1?71:75,y-1,3,3,color);
        }
        String options=localEnglish?"Settings":"Настройки";
        if(!page.back)text(g,fit(g,options,55),14,198,color);
        if(page.back&&gear)tooltip=options;
        String title=fit(g,page.title,171),sub=fit(g,page.subtitle,174);
        text(g,title,X,10,INK);
        text(g,sub,X,21,FADE);
        if(over(X,9,175,11)&&!title.equals(page.title))tooltip=page.title;
        if(over(X,20,175,11)&&!sub.equals(page.subtitle))tooltip=page.subtitle;
        g.clip(offsetX+X,offsetY+TOP,WIDTH,HEIGHT);
        for(Line line:lines){
            int y=TOP+line.top-scroll;
            if(y+line.height>TOP&&y<BOTTOM)row(g,line,y);
        }
        g.unclip();
        if(max>0){
            knobHeight=Math.max(10,HEIGHT*HEIGHT/(max+HEIGHT));
            knobY=TOP+(HEIGHT-knobHeight)*scroll/max;
            box(g,292,TOP,2,HEIGHT,0x66805423);
            if(over(289,TOP,8,HEIGHT))selected=SLIDER;
            box(g,291,knobY,4,knobHeight,selected==SLIDER?RUST:0xff996333);
            for(int i=0;i<2;i++){
                int x=i==0?X:272;
                boolean active=i==0?scroll>0:scroll<max;
                boolean focus=active&&over(x,193,22,14);
                if(focus)selected=i==0?UP:DOWN;
                box(g,x,193,22,14,focus?RUST:0x4481431f);
                text(g,i==0?"<":">",x+8,196,focus?PAPER:active?INK:0x88745943);
            }
            String counter=(leaf()+1)+" / "+(1+max/HEIGHT);
            text(g,counter,198-g.width(counter)/2,196,FADE);
        }else{
            String footer=page.english?"Echo Pantheons":"Эхо пантеонов";
            text(g,footer,199-g.width(footer)/2,196,FADE);
        }
        hover(g,w,h);
    }
    private void hover(Canvas g,int w,int h){
        if(!tooltip.isEmpty()){
            List<String> notes=wrap(g,tooltip,Math.min(w-16,246));
            int width=1;
            for(String s:notes)width=Math.max(width,g.width(s));
            int x=Math.max(4-offsetX,Math.min(w-9-offsetX-width,mx+6));
            int height=notes.size()*11+2;
            int y=my-height-1;
            if(y+offsetY<3)y=my+11;
            box(g,x-3,y-2,width+7,height,0xff192133);
            for(String s:notes){text(g,s,x,y,PAPER);y+=11;}
        }
    }
}
