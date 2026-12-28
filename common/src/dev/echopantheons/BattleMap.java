package dev.echopantheons;

import static java.lang.Math.*;

/**
 * An orthographic floor diagram. One reusable texture for the open book,
 * rasterized only when the displayed tick changes. Physical queries still
 * use the continuous server shapes in Zones.Test, never the pixel colors.
 */
final class BattleMap extends Rehearsal.Stencil {
    static final int SIZE=128;
    static final int BLUE=0xff162534,SKY=0xff82edff,EMBER=0xffff9a65,FIRE=0xffff6860,
        MINT=0xff78f4c8,GOLD=0xffffdf7f,CREAM=0xfffff8dd,INK=0xff10192a;
    private static final int[] EDGE={FIRE,MINT,0xff89a8bf,0xffa4c0db,MINT,GOLD,SKY,FIRE,0xffe6c696};
    private static final int[] FILL={0xffa73b44,0xff176c68,0xff314355,0xff304765,0xff146a51,0xff845439,
        0xff236085,0xffb84a40,0xff514044};
    final BookView.Picture picture=new BookView.Picture(SIZE);
    final int[] pixels=picture.pixels;
    private final int[] grid=new int[pixels.length];
    private double centerX,centerZ,scale;
    private boolean warning,contrast;
    private Rehearsal.Frame shown;
    private static final double MID=(SIZE-1)*.5;
    void fit(Rehearsal.Bounds b){
        shown=null;
        scale=(SIZE-9)/b.side();
        centerX=MID-b.x()*scale;
        centerZ=MID-b.z()*scale;
        for(int z=0;z<SIZE;z++)for(int x=0;x<SIZE;x++){
            double a=worldX(x),v=worldZ(z);
            int i=z*SIZE+x;
            int color=(floor(a)+floor(v))%2==0?BLUE:0xff192a3b;
            if(min(abs(a-rint(a)),abs(v-rint(v)))*scale<.46)color=0xff293a4c;
            if(min(abs(a),abs(v))*scale<.56)color=0xff43576c;
            grid[i]=color;
        }
    }
    int x(double a){return (int)round(centerX+a*scale);}
    int z(double b){return (int)round(centerZ+b*scale);}
    double worldX(int x){return (x-centerX)/scale;}
    double worldZ(int y){return (y-centerZ)/scale;}
    private void dot(int x,int y,int color){
        if(x>=0&&x<SIZE&&y>=0&&y<SIZE)pixels[y*SIZE+x]=color;
    }
    void render(Rehearsal.Frame frame,boolean strong){
        if(shown==frame&&strong==contrast)return;
        picture.revision++;shown=frame;contrast=strong;warning=frame.time<0;
        System.arraycopy(grid,0,pixels,0,pixels.length);
        frame.draw(this);
        int a=x(frame.x),b=z(frame.z);
        int noseX=a-(int)round(4*sin(frame.yaw)),noseZ=b+(int)round(4*cos(frame.yaw));
        for(int i=-4;i<=4;i++)for(int j=-4;j<=4;j++){
            int d=abs(i)+abs(j);
            if(d<=4)dot(a+i,b+j,d==4?INK:d==3?CREAM:0xff4a4961);
        }
        dot(a,b,GOLD);dot(noseX,noseZ,GOLD);
    }
    // A warning is warm and hatched. Solid scarlet uses a second,
    // opposing hatch in high contrast. Safe spaces always have dots.
    private void ink(int x,int y,int style,boolean edge){
        int i=x+y*SIZE;
        boolean hot=style==HAZARD||style==IMPACT;
        int color=EDGE[style];
        if(warning&&hot)color=EMBER;
        if(edge){
            if((style==NEXT||style==PATH)&&((x+2*y)%7)>4)return;
            pixels[i]=color;return;
        }
        if(hot){
            if(warning){
                pixels[i]=((x+y)%6)<(contrast?2:1)?0xffc67946:0xff664337;
            }else pixels[i]=contrast&&((x-y)&7)==0?0xffffa45c:FILL[style];
        }else if(style==SAFE||style==HEAL){
            pixels[i]=(x%5==2&&y%5==2)?MINT:FILL[style];
        }else if(style!=PATH&&style!=NEXT||pixels[i]==grid[i]){
            if(style!=PATH&&style!=NEXT||((x+y)&3)==0)pixels[i]=FILL[style];
        }
    }
    @Override void line(double x,double z,double endX,double endZ,double radius,int style){
        double a=centerX+x*scale,b=centerZ+z*scale;
        double u=centerX+endX*scale,v=centerZ+endZ*scale;
        double dx=u-a,dz=v-b,length=hypot(dx,dz);
        if(length<.0001)return;
        dx/=length;dz/=length;
        double r=max(.56,radius*scale);
        int x0=max(0,(int)floor(min(a,u)-r)),x1=min(SIZE-1,(int)ceil(max(a,u)+r));
        int y0=max(0,(int)floor(min(b,v)-r)),y1=min(SIZE-1,(int)ceil(max(b,v)+r));
        for(int j=y0;j<=y1;j++)for(int i=x0;i<=x1;i++){
            double along=dx*(i-a)+dz*(j-b);
            if(along<-.18||along>length+.18)continue;
            double across=abs(dx*(j-b)-dz*(i-a));
            if(across<=r+.1)ink(i,j,style,min(r-across,min(along,length-along))<(contrast?1.4:.94));
        }
    }
    @Override void sector(double x,double z,double inner,double outer,double angle,double half,int style){
        double a=centerX+x*scale,b=centerZ+z*scale;
        double r=max(.67,outer*scale),low=max(0,min(r-1,inner*scale));
        double dx=cos(angle),dz=sin(angle),sine=sin(half),cosine=cos(half);
        boolean wedge=half<PI-1e-8;
        int x0=max(0,(int)floor(a-r)),x1=min(SIZE-1,(int)ceil(a+r));
        int y0=max(0,(int)floor(b-r)),y1=min(SIZE-1,(int)ceil(b+r));
        double rim=contrast?1.45:1;
        for(int j=y0;j<=y1;j++)for(int i=x0;i<=x1;i++){
            double u=i-a,v=j-b,d=u*u+v*v;
            if(d>r*r||d<low*low)continue;
            double dot=dx*u+dz*v;
            if(wedge&&dot<sqrt(d)*cosine)continue;
            boolean edge=r<rim||d>(r-rim)*(r-rim)||low>0&&d<(low+rim)*(low+rim);
            if(wedge&&sine*dot-cosine*abs(dx*v-dz*u)<rim)edge=true;
            ink(i,j,style,edge);
        }
    }
    @Override void pointer(double x,double z,double length,double angle,int style){
        double a=centerX+x*scale,b=centerZ+z*scale;
        double l=length*scale,u=cos(angle),v=sin(angle),size=min(3.2,l*.4);
        int color=style==HAZARD||style==IMPACT?warning?EMBER:CREAM:EDGE[style];
        for(double t=0;t<=l;t+=.6)dot((int)round(a+t*u),(int)round(b+t*v),color);
        for(double t=0;t<size;t+=.55){
            dot((int)round(a+(l-t)*u+v*t),(int)round(b+(l-t)*v-u*t),color);
            dot((int)round(a+(l-t)*u-v*t),(int)round(b+(l-t)*v+u*t),color);
        }
    }
}
