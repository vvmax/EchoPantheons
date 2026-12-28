package dev.echopantheons;

import dev.echopantheons.BookView.Canvas;
import dev.echopantheons.Content.Def;
import dev.echopantheons.Roster.Kind;
import java.util.*;
import static java.lang.Math.*;

/** Local inspection of Chronicle illustrations. The page still belongs to
 * the server. No item or entity is created, equipped or sent back to it. */
final class Showcase extends BookView.Panel {
    private static final int PAPER=0xffffeabe,GOLD=0xffffcd68,INK=0xff412c33,RUST=0xff823521;
    private static final int LEFT=13,W=71,X=119,Y=36,SIZE=160;
    private static final int RUN=-1;
    private static final List<String> HANDS=new ArrayList<>(Content.HELD.keySet());
    static {HANDS.add(0,"");}

    private final String key,art;
    private final Language lang;
    private final Kind kind;
    private final Def item;
    private final boolean equipment;
    private final List<Handling> studies;
    private final RigView.Transform grip=new RigView.Transform();
    private final List<Integer> poses=new ArrayList<>();
    private final Performance player=new Performance();
    private Portrait stage;
    private Fitting.Layer original;
    private Fitting suit;
    private boolean fitting,crown,flat,light,running,pan,drag,dirty=true,layout=true;
    private int school,hand,tick,mode;
    private double angle,pitch,zoom,tx,ty;
    private int startX,startY;
    private double prevAngle,prevPitch,prevX,prevY;
    private int ox,oy,mx,my;
    private String help;

    static boolean accepts(Page.Row row){
        if(row.kind==Page.PORTRAIT)return Roster.ALL.containsKey(row.icon)||row.icon.equals("heavens");
        if(row.kind!=Page.PICTURE)return false;
        Def d=Content.ITEMS.get(row.icon);
        return d!=null&&(!d.block||d.seed);
    }

    Showcase(Page.Row row,Language language){
        key=row.icon;lang=language;
        art=(row.kind==Page.PICTURE?"item/":"bestiary/")+key;
        kind=Roster.ALL.get(key);
        item=Content.ITEMS.get(key);
        crown=key.equals("heavens");
        hand=max(0,HANDS.indexOf(key));
        studies=Handling.of(key);
        equipment=crown||hand!=0||item!=null&&item.armor;
        school=item==null?0:item.group%Content.SCHOOL.length;
        flat=!equipment&&kind==null;
        if(kind!=null){
            poses.add(0);poses.add(RUN);
            if(kind.flying)poses.add(Flight.AIR);
            if(kind.aquatic)poses.add(Swim.WATER);
            for(int i=Performance.HELLO;i<=Performance.ARRIVE;i++)if(MotionBook.take(key,i)!=null)poses.add(i);
        }
        running=kind!=null&&!ClientPrefs.LOCAL.steady();
        reset();
    }

    private String title(){
        if(fitting)return hand==0?lang.item(Content.SCHOOL[school]+"_helmet"):lang.item(HANDS.get(hand));
        if(kind!=null)return lang.mob(kind);
        return item==null?lang.tr(Honors.NAME,"Crown of Five Skies"):lang.item(key);
    }
    private String subtitle(){
        String dot="  •  ";
        if(fitting)return lang.region(school)+dot+lang.tr("Примерка","Fitting room")+(crown?dot+lang.tr("Венец","Crown"):"");
        if(kind!=null)return lang.region(kind.group)+dot+kind.hp+" HP";
        if(item==null)return lang.tr("Украшение","Cosmetic");
        String detail=lang.use(item);
        if(item.durability>0)detail=lang.tr("Прочность ","Durability ")+item.durability;
        return lang.region(item.group)+(detail.isEmpty()?"":dot+detail);
    }
    private Fitting.Layer source(Canvas g){
        if(original==null){
            Mesh m=kind!=null?Mesh.mob(kind):item==null?Mesh.diadem():item.armor?Mesh.worn(key):Mesh.held(key);
            original=new Fitting.Layer(m,g);
        }
        return original;
    }
    private boolean prepare(Canvas g){
        if(stage==null)stage=new Portrait();
        if(layout){
            if(fitting){
                List<Fitting.Layer> keep=suit!=null?suit.layers():original!=null?
                    Collections.singletonList(original):Collections.emptyList();
                suit=new Fitting(g,school,HANDS.get(hand),crown,keep);
            }else source(g);
            stage.layout();
            if(studying()){
                for(int i=0;i<=end();i++)scene(i);
            }else if(fitting||kind!=null){
                // Fix the bounds across the whole motion. Include the
                // extremes of the stride and the turn of the wrist.
                int samples=fitting?8:16;
                for(int i=0;i<samples;i++)scene(i*(end()+1)/samples);
            }else scene(0);
            layout=false;
            dirty=true;
        }
        if(fitting?!suit.ready():original.skin==null)return false;
        if(dirty){
            stage.begin(angle,pitch,zoom,tx,ty);
            scene(tick);
            dirty=false;
        }
        return true;
    }
    private void scene(int at){
        if(fitting){suit.render(stage,mode,at);return;}
        if(Content.HELD.containsKey(key)){
            Handling study=studying()?studies.get(mode-1):null;
            if(study==null)grip.set(0,24,0,0,0,0);
            else study.track(at,grip);
            stage.held(original.model.roots.get(0),original.skin,grip,study==null?Grip.REST:study.sample(at));
            return;
        }
        Mesh.Pose pose=null;
        if(kind!=null){
            int slot=poses.get(mode);
            int flags=slot==Flight.AIR||slot==Swim.WATER?slot:0;
            int action=gesture();
            float speed=slot==RUN||flags!=0?.23f:0;
            pose=new Mesh.Pose(kind,42+at,speed,0,at).with(flags);
            if(slot==Performance.ARRIVE)Performance.arrival(pose,at);
            else player.apply(pose,0,at,0,action,0,0);
        }
        stage.model(original.model,original.skin,pose);
    }
    private void reset(){
        angle=fitting?13:kind==null?24:29;pitch=8;zoom=1;tx=ty=0;pan=false;dirty=true;
    }
    private void magnify(double factor){
        double next=max(1,min(3,zoom*factor));
        tx=limit(tx*next/zoom,next);ty=limit(ty*next/zoom,next);
        zoom=next;
        if(zoom==1)pan=false;
        dirty=true;
    }
    private static double limit(double offset,double zoom){
        double max=(zoom-1)*.5;
        return max(-max,min(max,offset));
    }
    void advance(){
        if(!running||flat)return;
        // Wingbeats, breathing and the rotating crown do not share a
        // period. Run their native clock without a cut every six seconds.
        if(kind!=null&&!scripted())tick++;
        else if(fitting||kind!=null||studying())tick=tick==end()?0:tick+1;
        else angle=(angle+2)%360;
        dirty=true;
    }
    void seek(int to){
        running=false;
        tick=min(end(),max(0,to));
        if(!fitting&&kind==null&&!studying())angle=tick*2;
        dirty=true;
    }
    void adjust(int by){
        if(flat)return;
        if(by==0){running=!running;return;}
        if(kind!=null&&!scripted()){
            tick=max(0,tick+by);running=false;dirty=true;
        }else if(fitting||kind!=null||studying())seek(tick+by);
        else{running=false;angle=(angle+by*5)%360;dirty=true;}
    }
    private boolean studying(){return !fitting&&!studies.isEmpty()&&mode!=0;}
    private boolean scripted(){return poses.get(mode)>=Performance.HELLO&&poses.get(mode)<=Performance.ARRIVE;}
    private int gesture(){
        int slot=poses.get(mode);
        return slot>=Performance.HELLO&&slot<=Performance.GUIDE?Performance.signal(0,slot):0;
    }
    int end(){
        if(fitting)return mode==1?27:75;
        if(studying())return studies.get(mode-1).frames-1;
        return kind==null?179:poses.get(mode)==Performance.ARRIVE?Performance.ARRIVAL_TICKS:gesture()!=0?45:119;
    }
    boolean dragging(){return drag;}
    void drag(int x,int y){
        if(!drag)return;
        if(pan){
            tx=limit(prevX+(x-startX)/(double)SIZE,zoom);
            ty=limit(prevY+(y-startY)/(double)SIZE,zoom);
        }else{
            angle=(prevAngle+(x-startX)*2.25)%360;
            pitch=max(-85,min(85,prevPitch+(y-startY)*1.45));
        }
        dirty=true;
    }
    private boolean over(int x,int y,int width,int h){
        return mx>=x&&my>=y&&mx<x+width&&my<y+h;
    }
    private boolean row(int y){return over(LEFT,y,W,16);}
    private int arrow(int y){
        if(over(LEFT,y,19,25))return -1;
        if(over(LEFT+W-19,y,19,25))return 1;
        return 0;
    }
    void click(int x,int y){
        mx=x;my=y;drag=false;
        if(equipment&&row(36)){
            fitting=!fitting;flat=false;mode=tick=0;
            running=fitting&&!ClientPrefs.LOCAL.steady();
            reset();layout=true;
        }else if(fitting&&arrow(56)!=0){
            school=floorMod(school+arrow(56),Content.SCHOOL.length);layout=true;
        }else if(fitting&&arrow(85)!=0){
            hand=floorMod(hand+arrow(85),HANDS.size());layout=true;
        }else if(fitting&&row(114)){
            crown=!crown;layout=true;
        }else if(!fitting&&equipment&&row(114)){
            flat=!flat;dirty=true;
        }else if(flat){
            if(row(134))light=!light;
        }else if((kind!=null||fitting||!studies.isEmpty())&&row(134)){
            mode=(mode+1)%(fitting?3:kind==null?studies.size()+1:poses.size());
            tick=0;layout=true;
            if(!fitting&&kind==null)running=studying()&&!ClientPrefs.LOCAL.steady();
        }else if(over(X,Y,SIZE,SIZE)){
            drag=true;startX=x;startY=y;prevAngle=angle;prevPitch=pitch;prevX=tx;prevY=ty;
            if(!fitting&&kind==null)running=false;
        }else if(zoom>1&&over(107,197,185,13))pan=!pan;
        else if(row(153)){
            if(x<LEFT+17){angle=(angle-45)%360;dirty=true;}
            else if(x>=LEFT+W-17){angle=(angle+45)%360;dirty=true;}
            else adjust(0);
        }else if(row(172)){
            if(x<LEFT+17)magnify(.8);
            else if(x>=LEFT+W-17)magnify(1.25);
            else reset();
        }
    }
    private void label(Canvas g,String text,int x,int y,int width,int color,boolean center){
        String visible=BookView.fit(g,text,width);
        if(!visible.equals(text)&&over(x,y,width,10))help=text;
        g.text(visible,ox+x+(center?(width-g.width(visible))/2:0),oy+y,color);
    }
    private void button(Canvas g,int x,int y,int w,int h,String text,String note){
        boolean hot=over(x,y,w,h);
        g.box(ox+x,oy+y,w,h,hot?0xff316a6e:0xff314566);
        label(g,text,x+1,y+(h-8)/2,w-2,hot?GOLD:PAPER,true);
        if(hot&&!note.isEmpty())help=note;
    }
    private void choose(Canvas g,int y,String key,boolean armor){
        String tip=armor?lang.tr("Доспехи","Armour"):lang.tr("В руке","In hand");
        button(g,LEFT,y,19,25,"<",tip);
        button(g,LEFT+W-19,y,19,25,">",tip);
        g.box(ox+LEFT+21,oy+y,29,25,0xff121e31);
        if(key.isEmpty())label(g,"-",LEFT+21,y+9,29,PAPER,true);
        else g.texture("item/"+key,ox+LEFT+23,oy+y,25,25);
        if(over(LEFT+21,y,29,25)){
            help=key.isEmpty()?lang.tr("Без оружия","Empty hand"):lang.item(key);
            if(armor)help+="\n2/4   "+lang.setBonus(school,2)+"\n4/4   "+lang.setBonus(school,4);
        }
    }
    private String motion(){
        if(fitting){
            if(mode==1)return lang.tr("Шаг","Walking");
            if(mode==2)return lang.tr("Осмотр","Inspect");
        }else if(kind==null){
            if(!studying())return lang.tr("Приём","Action");
            Handling study=studies.get(mode-1);
            return lang.tr(study.ru,study.en);
        }else{
            switch(poses.get(mode)){
                case RUN:return lang.tr("В движении","Moving");
                case Flight.AIR:return lang.tr("Полёт","Flight");
                case Swim.WATER:return lang.tr("Плавание","Swimming");
                case Performance.HELLO:return lang.tr("Приветствие","Greeting");
                case Performance.ACCEPT:return lang.tr("Обмен","Trade");
                case Performance.GUIDE:return lang.tr("Указание","Pointing");
                case Performance.ARRIVE:return lang.tr("Выход","Entrance");
            }
        }
        return lang.tr("Стойка","Idle");
    }
    private void split(Canvas g,int y,String a,String b,String c,String hint){
        button(g,LEFT,y,16,16,a,"");
        button(g,LEFT+18,y,W-36,16,b,hint);
        button(g,LEFT+W-16,y,16,16,c,"");
    }
    String draw(Canvas g,int x,int y,int mouseX,int mouseY){
        ox=x;oy=y;mx=mouseX;my=mouseY;help="";
        label(g,title(),106,10,171,INK,false);
        label(g,subtitle(),106,21,174,RUST,false);
        if(equipment)button(g,LEFT,36,W,16,fitting?lang.tr("Предмет","Item"):lang.tr("Примерка","Try on"),"");
        if(fitting){
            choose(g,56,Content.SCHOOL[school]+"_helmet",true);
            choose(g,85,HANDS.get(hand),false);
            button(g,LEFT,114,W,16,lang.tr("Венец ","Crown ")+(crown?"+":"-"),lang.tr(Honors.NAME,"Crown of Five Skies"));
        }else{
            g.texture(art,ox+21,oy+(equipment?54:42),56,56);
            if(equipment)button(g,LEFT,114,W,16,flat?"3D":lang.tr("Значок","Icon"),"");
            if(kind!=null){
                label(g,lang.tr("Рост","Height"),LEFT,102,W,GOLD,true);
                String height=Float.toString(round(kind.height*100)/100f);
                label(g,lang==Language.RU?height.replace('.',',')+" м":height+" m",LEFT,114,W,PAPER,true);
            }
        }
        g.box(ox+X-1,oy+Y-1,SIZE+2,SIZE+2,0xff996333);
        if(flat||!prepare(g)){
            g.box(ox+X,oy+Y,SIZE,SIZE,light?0xfffdefc9:0xff172841);
            g.texture(art,ox+X+16,oy+Y+16,128,128);
            if(flat)button(g,LEFT,134,W,16,lang.tr("Сменить фон","Background"),"");
            label(g,flat?lang.tr("В инвентаре","Inventory"):lang.tr("Нет текстуры 3D","Missing 3D texture"),107,200,185,RUST,true);
        }else{
            g.draw(stage.picture,ox+X,oy+Y,SIZE);
            if(fitting||kind!=null||!studies.isEmpty())button(g,LEFT,134,W,16,motion(),
                fitting||kind!=null?lang.tr("Сменить позу","Change pose"):lang.tr("Показать приём","Show ability"));
            split(g,153,"<",running?lang.tr("Пауза","Pause"):lang.tr("Пуск","Play"),">",lang.tr("Пробел","Space"));
            split(g,172,"-",round(zoom*100)+"%","+",lang.tr("Сбросить вид","Reset view"));
            boolean hot=zoom>1&&over(107,197,185,13);
            String hint=zoom<=1?lang.tr("Тяните мышь для поворота","Drag to rotate"):
                pan?lang.tr("Сдвиг  •  Сменить на поворот","Pan  •  Switch to rotate"):
                    lang.tr("Поворот  •  Сменить на сдвиг","Rotate  •  Switch to pan");
            label(g,hint,107,200,185,hot?INK:RUST,true);
        }
        return help;
    }
}
