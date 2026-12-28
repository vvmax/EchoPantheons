package dev.echopantheons;

import dev.echopantheons.Roster.Kind;
import java.util.StringJoiner;
import static dev.echopantheons.BattleMap.*;
import static java.lang.Math.*;

/** Local inspector for a previously revealed attack. It deliberately sends
 * no journal click, even when choosing another phase or moving the probe. */
final class BattlePage {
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
    private static final int MOUSE=1,TIME=2;
    static BattlePage open(Page.Row row,boolean english){
        Kind k=Roster.ALL.get(row.icon);
        if(k==null||row.button>=0||-row.button>k.moves.length)return null;
        return new BattlePage(k,-row.button,Language.of(english));
    }
    BattlePage(Kind kind,int action,Language lang){
        this.kind=kind;this.action=action;this.lang=lang;
        phase=1;
        if(action<1||action>kind.moves.length)throw new IllegalArgumentException("Invalid move");
        while(phase<=kind.phase(0)&&!kind.inPhase(action,phase))phase++;
        several=multiple();
        running=!ClientPrefs.LOCAL.steady();
        restart();
    }
    private void restart(){
        record=new Rehearsal(kind,action,phase,variant);
        map.fit(record.bounds);
        samples=new int[record.frames.size()];
        step=frame=0;px=Double.NaN;point(0,record.target);
        Cue first=record.first.cue;
        switch(first.move.shape){
            case "rhythm":
                StringJoiner order=new StringJoiner(" > ");
                for(int i=0;i<(phase==1?3:4);i++)order.add(lang.dir(Japan.sector(first,i)));
                sequence=lang.tr("Барабаны  ","Drums  ")+order;break;
            case "scales":
                sequence=BattleWords.caption(Egypt.sequence(first),lang==Language.EN)
                    .replace("Весы   ","").replace("Scales   ","").replace("→",">").replace("  "," ");
                break;
            default:sequence="";
        }
    }
    private void point(double x,double z){
        if(px==x&&pz==z)return;
        px=x;pz=z;
        for(int i=0;i<samples.length;i++)samples[i]=record.zone(i,x,z);
    }
    private boolean multiple(){
        for(int p=1;p<=kind.phase(0);p++)if(p!=phase&&kind.inPhase(action,p))return true;
        return false;
    }
    private void cyclePhase(){
        if(!several)return;
        do phase=phase%kind.phase(0)+1;while(!kind.inPhase(action,phase));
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
        if(over(X,Y,SIZE,SIZE)){drag=MOUSE;drag(x,y);}
        else if(over(TRACK-1,192,WIDTH+2,18)){drag=TIME;drag(x,y);}
        else if(near(13,86,71))adjust(0);
        else if(near(13,105,22))adjust(-1);
        else if(near(38,105,21))seek(record.wind);
        else if(near(62,105,22))adjust(1);
        else if(near(13,124,71)){rate=(rate+1)%3;step=0;}
        else if(near(13,143,71))cyclePhase();
        else if(near(13,162,71))cycleVariant();
        else if(near(242,125,51))point(0,record.target);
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
    String draw(BookView.Canvas g,int x,int y,int mouseX,int mouseY){
        ox=x;oy=y;mx=mouseX;my=mouseY;help="";
        boolean en=lang==Language.EN;
        String move=lang.move(kind,action-1);
        text(g,move,107,10,170,INK);
        text(g,lang.mob(kind)+(en?" • top view":" • вид сверху"),107,21,172,RUST);
        if(over(107,8,170,12))help=move;
        g.texture("bestiary/"+kind.id,x+29,y+40,40,40);
        button(g,13,86,71,running?en?"Pause":"Пауза":en?"Play":"Пуск",true,
            en?"Play or pause with Space":"Пробел запускает или ставит на паузу");
        button(g,13,105,22,"<",true,en?"Previous tick":"Тик назад");
        button(g,38,105,21,"0",true,en?"End of wind-up":"К концу замаха");
        button(g,62,105,22,">",true,en?"Next tick":"Тик вперёд");
        button(g,13,124,71,SPEED[rate],true,
            en?"Playback speed. One tick is 0.05 s.":"Скорость показа. Один тик равен 0,05 с.");
        button(g,13,143,71,(en?"Phase ":"Фаза ")+phase,several,several?
            en?"Change phase":"Сменить фазу":en?"Only phase for this move":"Единственная фаза приёма");
        int count=Rehearsal.directions(kind,action,phase);
        if(Sequence.secondary(kind,action,phase))
            button(g,13,162,71,variant==0?en?"Standard":"Обычный":en?"Follow-up":"В связке",true,
                en?"Compare this attack alone and as a follow-up":"Сравнить отдельную атаку с продолжением серии");
        else if(count>1)button(g,13,162,71,(en?"Pattern ":"Рисунок ")+(variant+1),true,
            en?"Change direction":"Сменить направление");
        map.render(record.frames.get(frame),ClientPrefs.LOCAL.contrast());
        box(g,X-1,Y-1,SIZE+2,SIZE+2,INK);
        g.map(map,x+X,y+Y);
        int sample=samples[frame],delta=frame-record.wind;
        int tone=hazard(frame)?FIRE:sample==SAFE||sample==HEAL?MINT:CREAM;
        cursor(g,X+map.x(px),Y+map.z(pz),hazard(frame)?GOLD:CREAM);
        // No floating tooltip over the playing surface or the scrubber.
        center(g,(delta>0?"+":"")+delta+(en?" t":" т."),241,40,53,RUST);
        box(g,242,54,51,14,BLUE);
        center(g,result(en),243,57,49,frame<record.wind?EMBER:tone);
        if(over(242,39,51,29))help=en?"Open floor, fixed target. Height, obstacles, facing and prior hits can change the outcome.":
            "Цель неподвижна, пол ровный. В бою учитываются высота, укрытия, направление взгляда и предыдущие попадания.";
        symbol(g,75,EMBER,en?"Tell":"Замах");symbol(g,87,FIRE,en?"Danger":"Угроза");
        symbol(g,99,MINT,en?"Safe":"Защита");symbol(g,111,GOLD,en?"Object":"Знак");
        button(g,242,125,51,en?"Target":"Цель",true,en?"Reset to the aimed point":"Вернуть прицел на цель");
        button(g,242,144,51,en?"Risk":"Риск",next()>=0,en?"Jump to the next danger at this point":"К следующей опасности в этой точке");
        String note=sequence.isEmpty()?lang.tr("Щёлкните по точке на поле","Click the floor to test a spot"):sequence;
        if(over(X,Y,SIZE,SIZE)){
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
