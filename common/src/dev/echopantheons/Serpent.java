package dev.echopantheons;

import static java.lang.Math.*;

/** The skull follows the gameplay curve. Measure back along that curve
 * for each vertebra, rather than stretching the body across the bends. */
final class Serpent {
    final float[] x=new float[10],y=new float[10],z=new float[10],yaw=new float[10],size=new float[10];
    static Serpent cast(float t,int phase,float height){
        if(t<0||t>=24&&(phase==1||t<44||t>=68))return null;
        return new Serpent(t>=44?t-44:t,t>=44?-1:1,31/height);
    }
    static Serpent solar(float t,float height){
        return t>=0&&t<24?new Serpent(t,0,31/height):null;
    }
    private Serpent(float t,int dir,float scale){
        boolean solar=dir==0;
        double u=solar?Egypt.path(t):Slavic.advance(t,14);
        double height=solar?.72:.54;
        for(int i=0;i<10&&u>.01;i++){
            double w=1-i*i*.005;
            double v=solar?Egypt.cobra(u):Slavic.width(u,dir);
            x[i]=(float)(-v*scale);
            y[i]=(float)(-height*scale);
            z[i]=(float)(-u*scale);
            yaw[i]=(float)toDegrees(atan(solar?Egypt.tangent(u):Slavic.slope(u,dir)));
            size[i]=(float)(min(1,u*2.1)*w);
            // Three midpoint steps avoid spacing changes at tight turns.
            for(int j=0;j<3;j++){
                double step=w*.145;
                double derivative=solar?Egypt.tangent(u-step*.5):Slavic.slope(u-step*.5,dir);
                u-=step/sqrt(1+derivative*derivative);
            }
            height=solar?.228+.051*sin(t*.4-i*.64)-i*.012:.43+.081*sin(t*.4-i*.64)-i*.018;
        }
    }
}
