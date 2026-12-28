package dev.echopantheons;

import dev.echopantheons.BossGauge.Canvas;
import dev.echopantheons.Regions.Bearing;
import static java.lang.Math.*;

/** The only coordinates used by the needle are the server's horizontal
 * destination and the local camera. No player traffic while travelling. */
final class Compass {
    static final Compass CLIENT=new Compass();
    static final int ARRIVED=16;
    private static final String[] ROSE=new String[ARRIVED+1];
    static{for(int i=0;i<ROSE.length;i++)ROSE[i]="battle/needle"+i;}
    private Bearing target;
    private Language language;
    private String label,caption;
    private long metres;
    private String fitted="";
    private int nameRoom=-1,captionWidth;
    void set(Bearing point){
        target=point;
        language=null;
    }
    static int angle(double x,double z,double yaw){
        return (int)floor((atan2(-x,z)-toRadians(yaw%360))*8/PI+.5)&15;
    }
    void draw(Canvas g,int width,boolean en,double x,double z,double yaw){
        if(target==null||width<256||Meter.encounter()!=0||Meter.gaze()>0||
           Lookout.CLIENT.primary()!=-1||BossGauge.CLIENT.current()!=null)return;
        double dx=target.pos.x+.5-x,dz=target.pos.z+.5-z;
        double distance=sqrt(dx*dx+dz*dz);
        int direction=distance<5?ARRIVED:angle(dx,dz,yaw);
        long shown=direction==ARRIVED?0:round(distance);
        if(metres!=shown||language!=Language.of(en)){
            if(language!=Language.of(en)){
                language=Language.of(en);
                label=target.region()<0?target.label(language):language.region(target.region());
                nameRoom=-1;
            }
            metres=shown;
            caption=(target.certain?"":"? ")+(shown>0?shown+(en?" m":" м"):
                target.certain?(en?"Here":"Здесь"):(en?"Survey":"Поиск"));
            captionWidth=g.width(caption);
        }
        // Leave the left of the screen for the equipped charm and the
        // right for vanilla effects, even at the largest GUI scale.
        int gap=captionWidth,room=min(182,width-154);
        if(room<gap+33)return;
        if(nameRoom!=room-gap){
            nameRoom=room-gap;
            fitted=nameRoom>=66?BossGauge.fit(g,label,nameRoom-42):"";
        }
        String name=fitted;
        int span=(name.isEmpty()?0:g.width(name)+9)+gap+33;
        int left=(width-span)/2,edge=left+span;
        int metal=target.certain?0xff94e6d4:0xffffcf76;
        g.box(left+9,6,span-11,18,0xdc111927);
        g.box(edge-2,8,2,14,0xdc111927);
        g.box(left+11,6,span-14,1,0x966b818f);
        g.box(left+11,23,span-14,1,0x88798ea3);
        g.box(edge-2,11,1,8,metal);
        g.texture(ROSE[direction],left,3,24,24);
        if(!name.isEmpty()){
            g.text(left+27,11,name,0xffffefcf);
            g.box(edge-gap-11,12,1,6,0xff556577);
        }
        g.text(edge-gap-6,11,caption,metal);
    }
}
