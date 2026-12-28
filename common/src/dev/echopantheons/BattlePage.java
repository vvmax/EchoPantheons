package dev.echopantheons;

import dev.echopantheons.Roster.Kind;
import static dev.echopantheons.BattleMap.*;
import static java.lang.Math.*;

/** Local inspector for a previously revealed attack. It deliberately sends
 * no journal click, even when choosing another phase or moving the probe. */
final class BattlePage extends BookView.Panel {
    private static final int PAPER=0xffffeabe,INK=0xff412c33,RUST=0xff823521,TEAL=0xff1d665e;
    private static final int X=108,Y=39,TRACK=107,WIDTH=185;
    private static final int[] RATES={1,2,4};
    private static final String[] SPEED={"1x","1/2x","1/4x"};
    private final Kind kind;
    private final int action;
    private final Language lang;
    private final BattleMap map=new BattleMap();
    private Rehearsal record;
    private int[] samples;
    private String sequence="";
    private final boolean several;
    private int frame,phase,variant,step,rate=1;
    private boolean running;
    private double px,pz;
    private int drag;
    private int ox,oy,mx,my;
    private String help;
    private static final int MOUSE=1,TIME=2,ROTATE=3,SMALL=46,THUMB_X=26,THUMB_Y=36;
    private static final double YAW=29,PITCH=8;
    private int startX,startY;
    private double angle=YAW,tilt=PITCH,fromAngle,fromTilt;
    private boolean large,wide,loaded;
    private Portrait portrait,detail;
    private Portrait.Skin skin;
    static BattlePage open(Page.Row row,boolean english){
        Kind k=Roster.ALL.get(row.icon);
        if(k==null||row.button>=0)return null;
        int n=-row.button;
        if(n>k.moves.length&&!Rehearsal.available(k,n,1))return null;
        return new BattlePage(k,-row.button,Language.of(english));
    }
    BattlePage(Kind kind,int action,Language lang){
        this.kind=kind;this.action=action;this.lang=lang;
        phase=1;
        while(phase<=kind.phase(0)&&!Rehearsal.available(kind,action,phase))phase++;
        if(phase>kind.phase(0))throw new IllegalArgumentException("Invalid move");
        several=multiple();
        running=!ClientPrefs.LOCAL.steady();
        restart();
    }
    private void restart(){
        record=new Rehearsal(kind,action,phase,variant);
        map.fit(record.bounds);
        samples=new int[record.frames.size()];
        step=frame=0;px=Double.NaN;point(0,record.target);
        sequence=record.order(lang);
    }
    private void point(double x,double z){
        if(px==x&&pz==z)return;
        px=x;pz=z;
        for(int i=0;i<samples.length;i++)samples[i]=record.zone(i,x,z);
    }
    private boolean multiple(){
        for(int p=1;p<=kind.phase(0);p++)if(p!=phase&&Rehearsal.available(kind,action,p))return true;
        return false;
    }
    private void cyclePhase(){
        if(!several)return;
        do phase=phase%kind.phase(0)+1;while(!Rehearsal.available(kind,action,phase));
        variant%=Rehearsal.directions(kind,action,phase);
        restart();
    }
    private void cycleVariant(){
        int n=Rehearsal.directions(kind,action,phase);
        if(n>1){variant=(variant+1)%n;restart();}
    }
    void advance(){
        if(!running)return;
        if(++step<RATES[rate])return;
        step=0;
        frame=frame+1<samples.length?frame+1:0;
        // Hold the final frame briefly, particularly for one-tick strikes.
        if(frame==samples.length-1)step=-9;
    }
    void seek(int to){
        frame=max(0,min(samples.length-1,to));step=0;running=false;
    }
    void adjust(int by){
        if(by==0){running=!running;return;}
        seek(frame+by);
    }
    int index(){return frame;}
    int end(){return samples.length-1;}
    private boolean over(int x,int y,int w,int h){return mx>=x&&mx<x+w&&my>=y&&my<y+h;}
    private boolean near(int x,int y,int w){return over(x,y,w,16);}
    boolean dragging(){return drag!=0;}
    void drag(int x,int y){
        if(drag==MOUSE)point(map.worldX(max(0,min(SIZE-1,x-X))),map.worldZ(max(0,min(SIZE-1,y-Y))));
        if(drag==ROTATE){
            angle=(fromAngle+(x-startX)*2.5)%360;
            tilt=max(-82,min(82,fromTilt+(y-startY)*1.6));
        }
        if(drag==TIME)seek((int)round((x-TRACK)*end()/(double)(WIDTH-1)));
    }
    private boolean hazard(int i){return samples[i]==HAZARD||samples[i]==IMPACT;}
    private int next(){
        for(int i=1;i<=samples.length;i++){
            int at=(frame+i)%samples.length;
            if(hazard(at)&&(at==0||!hazard(at-1)))return at;
        }
        return -1;
    }
    void click(int x,int y){
        mx=x;my=y;drag=0;
        if(portrait!=null&&over(THUMB_X,THUMB_Y,SMALL,SMALL))large=!large;
        else if(portrait!=null&&over(12,THUMB_Y,14,SMALL))angle-=45;
        else if(portrait!=null&&over(72,THUMB_Y,14,SMALL))angle+=45;
        else if(large&&near(242,75,51))large=false;
        else if(large&&near(242,94,51))wide=!wide;
        else if(large&&near(242,113,51)){angle=YAW;tilt=PITCH;wide=false;}
        else if(large&&over(X,Y,SIZE,SIZE)){
            drag=ROTATE;fromAngle=angle;fromTilt=tilt;startX=x;startY=y;
        }
        else if(over(X,Y,SIZE,SIZE)){drag=MOUSE;drag(x,y);}
        else if(over(TRACK-1,192,WIDTH+2,18)){drag=TIME;drag(x,y);}
        else if(near(13,86,71))adjust(0);
        else if(near(13,105,22))adjust(-1);
        else if(near(38,105,21))seek(record.wind);
        else if(near(62,105,22))adjust(1);
        else if(near(13,124,71)){rate=(rate+1)%3;step=0;}
        else if(near(13,143,71))cyclePhase();
        else if(near(13,162,71))cycleVariant();
        else if(!large&&near(242,125,51))point(0,record.target);
        else if(near(242,144,51)){int at=next();if(at>=0)seek(at);}
    }
    private void box(BookView.Canvas g,int x,int y,int w,int h,int color){g.box(ox+x,oy+y,w,h,color);}
    private void text(BookView.Canvas g,String text,int x,int y,int width,int color){
        g.text(BookView.fit(g,text,width),ox+x,oy+y,color);
    }
    private void center(BookView.Canvas g,String text,int x,int y,int width,int color){
        String label=BookView.fit(g,text,width);
        g.text(label,ox+x+(width-g.width(label))/2,oy+y,color);
    }
    private void button(BookView.Canvas g,int x,int y,int width,String label,boolean enabled,String tip){
        boolean over=near(x,y,width);
        if(over)help=tip;
        boolean left=x<X;
        int fill=enabled?over?0xff316a6e:left?0xff324566:0xff254956:left?0xff21334f:0x338a512b;
        box(g,x,y,width,15,fill);
        box(g,x,y+14,width,1,over&&enabled?GOLD:left?INK:0x55452d22);
        center(g,label,x+1,y+3,width-2,enabled?over?GOLD:PAPER:left?0xff91a2ae:RUST);
    }
    private void cursor(BookView.Canvas g,int x,int y,int color){
        for(int i=-1;i<=1;i+=2){
            box(g,x-1,y+i*4-1,3,3,INK);box(g,x+i*4-1,y-1,3,3,INK);
            box(g,x,y+i*4-1,1,3,color);box(g,x+i*4-1,y,3,1,color);
        }
        box(g,x-1,y-1,3,3,INK);box(g,x,y,1,1,color);
    }
    private int pos(int i){return TRACK+(WIDTH-1)*i/end();}
    private void track(BookView.Canvas g){
        box(g,TRACK,194,WIDTH,13,BLUE);
        box(g,TRACK+1,196,WIDTH-2,8,0xff3d546d);
        int hit=pos(record.wind);
        if(hit>TRACK+1)box(g,TRACK+1,196,hit-TRACK-1,8,0xff895734);
        for(int i=0;i<samples.length;i++)if(hazard(i)||samples[i]==SAFE||samples[i]==HEAL)
            box(g,pos(i),198,i==end()?1:max(1,pos(i+1)-pos(i)),5,hazard(i)?FIRE:MINT);
        box(g,hit,193,1,5,GOLD);box(g,hit,203,1,5,GOLD);
        int here=pos(frame);
        box(g,here-2,193,5,4,INK);box(g,here-1,192,3,4,CREAM);
        box(g,here,196,1,11,CREAM);box(g,here-1,205,3,4,CREAM);
    }
    private String result(boolean en){
        if(frame<record.wind)return en?"Wind-up":"Замах";
        switch(samples[frame]){
            case HAZARD:case IMPACT:return en?"In zone":"В зоне";
            case HEAL:return en?"Healing":"Лечение";
            case SAFE:return en?"Safe":"Укрытие";
            default:return en?"Outside":"Вне зоны";
        }
    }
    private void pictures(BookView.Canvas g,boolean en){
        if(!loaded){
            loaded=true;
            skin=g.loadSkin(kind.id);
            if(skin!=null)portrait=new Portrait(Mesh.mob(kind),skin,false);
        }
        map.render(record.frames.get(frame),ClientPrefs.LOCAL.contrast());
        if(large&&detail==null)detail=new Portrait(portrait.mesh,skin,true);
        Portrait chosen=large?detail:portrait;
        boolean visible=chosen==null||chosen.render(record,frame,angle,tilt,wide);
        box(g,X-1,Y-1,SIZE+2,SIZE+2,INK);
        g.draw(large?detail.picture:map.picture,ox+X,oy+Y,SIZE);
        int sx=map.x(px),sz=map.z(pz);
        if(large){
            button(g,242,75,51,en?"Map":"Схема",true,en?"Show the floor":"Открыть схему атаки");
            button(g,242,94,51,wide?en?"Closer":"Ближе":en?"Wide":"Шире",true,
                en?"Fit the entire move or zoom in":"Показать весь приём или приблизить");
            button(g,242,113,51,en?"Reset":"Сброс",true,en?"Reset camera":"Вернуть камеру");
            if(!visible)center(g,en?"Hidden":"В тени",X,Y+60,SIZE,CREAM);
        }else{
            cursor(g,X+sx,Y+sz,hazard(frame)?GOLD:CREAM);
            symbol(g,75,EMBER,en?"Tell":"Замах");symbol(g,87,FIRE,en?"Danger":"Угроза");
            symbol(g,99,MINT,en?"Safe":"Защита");symbol(g,111,GOLD,en?"Object":"Знак");
            button(g,242,125,51,en?"Target":"Цель",true,en?"Reset to the aimed point":"Вернуть прицел на цель");
        }
        if(portrait==null){
            g.texture("bestiary/"+kind.id,ox+29,oy+40,40,40);return;
        }
        boolean over=over(THUMB_X,THUMB_Y,SMALL,SMALL);
        if(over)help=large?en?"Enlarge map":"Увеличить схему":en?"Enlarge and turn the model":"Увеличить и повернуть модель";
        box(g,THUMB_X-1,THUMB_Y-1,SMALL+2,SMALL+2,over?GOLD:0xff38516c);
        g.draw(large?map.picture:portrait.picture,ox+THUMB_X,oy+THUMB_Y,SMALL);
        if(large)cursor(g,THUMB_X+sx*SMALL/SIZE,THUMB_Y+sz*SMALL/SIZE,hazard(frame)?GOLD:CREAM);
        else if(!visible)center(g,en?"Hidden":"В тени",THUMB_X,THUMB_Y+19,SMALL,CREAM);
        for(int i=0;i<2;i++){
            int u=i==0?12:72;
            boolean pick=over(u,THUMB_Y,14,SMALL);
            if(pick)help=en?"Rotate model by 45 degrees":"Повернуть модель на 45 градусов";
            center(g,i==0?"<":">",u,THUMB_Y+19,14,pick?GOLD:PAPER);
        }
        int a=THUMB_X+SMALL-6,b=THUMB_Y+SMALL-6;
        box(g,a-4,b-4,9,9,INK);box(g,a-2,b,5,1,CREAM);box(g,a,b-2,1,5,CREAM);
    }
    String draw(BookView.Canvas g,int x,int y,int mouseX,int mouseY){
        ox=x;oy=y;mx=mouseX;my=mouseY;help="";
        boolean en=lang==Language.EN;
        String move=action>=Cue.PHASE?lang.extra(kind,action):BattleWords.move(record.first.cue,en);
        text(g,move,107,10,170,INK);
        text(g,lang.mob(kind)+(large?" • 3D":en?" • top view":" • вид сверху"),107,21,172,RUST);
        if(over(107,8,170,12))help=move;
        pictures(g,en);
        button(g,13,86,71,running?en?"Pause":"Пауза":en?"Play":"Пуск",true,
            en?"Play or pause with Space":"Пробел запускает или ставит на паузу");
        button(g,13,105,22,"<",true,en?"Previous tick":"Тик назад");
        button(g,38,105,21,"0",true,en?"End of wind-up":"К концу замаха");
        button(g,62,105,22,">",true,en?"Next tick":"Тик вперёд");
        button(g,13,124,71,SPEED[rate],true,
            en?"Playback speed. One tick is 0.05 s.":"Скорость показа. Один тик равен 0,05 с.");
        button(g,13,143,71,(en?"Phase ":"Фаза ")+phase,several,several?
            en?"Change phase":"Сменить фазу":en?"Only phase for this move":"Единственная фаза приёма");
        String mode=record.label(lang);
        if(!mode.isEmpty())button(g,13,162,71,mode,true,
            Sequence.secondary(kind,action,phase)?
                en?"Compare this attack alone and as a follow-up":"Сравнить отдельную атаку с продолжением серии":
                en?"Next pattern":"Следующий рисунок");
        int sample=samples[frame],delta=frame-record.wind;
        int tone=hazard(frame)?FIRE:sample==SAFE||sample==HEAL?MINT:CREAM;
        // No floating tooltip over the playing surface or the scrubber.
        center(g,(delta>0?"+":"")+delta+(en?" t":" т."),241,40,53,RUST);
        box(g,242,54,51,14,BLUE);
        center(g,result(en),243,57,49,frame<record.wind?EMBER:tone);
        if(over(242,39,51,29))help=en?"Open floor, fixed target. Height, obstacles, facing and prior hits can change the outcome.":
            "Цель неподвижна, пол ровный. В бою учитываются высота, укрытия, направление взгляда и предыдущие попадания.";
        button(g,242,144,51,en?"Risk":"Риск",next()>=0,en?"Jump to the next danger at this point":"К следующей опасности в этой точке");
        String note=sequence.isEmpty()?lang.tr("Щёлкните по точке на поле","Click the floor to test a spot"):sequence;
        if(large)note=lang.tr("Тяните мышью для поворота","Drag to turn the model");
        else if(over(X,Y,SIZE,SIZE)){
            int a=(int)round(10*map.worldX(mx-X)),b=(int)round(10*map.worldZ(my-Y));
            note=lang.tr("ЛКМ • проверить ","Check spot • ")+"X "+decimal(a)+"  Z "+decimal(b);
        }
        else if(over(TRACK-1,192,WIDTH+2,18))note=lang.tr("Красный • риск в прицеле","Red = risk at the crosshair");
        else if(over(107,169,187,16))help=note;
        text(g,note,107,174,187,TEAL);
        track(g);
        return help;
    }
    private String decimal(int value){
        return (value<0?"-":"")+abs(value)/10+lang.tr(",",".")+abs(value)%10;
    }
    private void symbol(BookView.Canvas g,int y,int color,String text){
        box(g,243,y,8,8,INK);box(g,244,y+1,6,6,color);text(g,text,254,y,40,INK);
    }
}
