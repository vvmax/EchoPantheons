package dev.echopantheons;

import java.util.*;
import static java.lang.Math.*;

/** The floor plan is shared by the five channels, the attacks and the builder.
 * Coordinates are centered within a chunk, so even the outer cornice fits
 * inside nine chunks. Positive Z faces the exit. */
final class Observatory {
    static final int COUNT=4,LEVEL=80;
    static final int[][] PYLONS={{0,-12},{11,-4},{7,10},{-7,10},{-11,-4}};
    static final int[][] COVER={{5,-6},{8,2},{3,6},{-8,2},{-5,-6}};
    static final String FLOOR="rift_floor",WALL="rift_wall",PYLON="rift_pylon";
    static Point origin(int room){
        if(room<0||room>=COUNT)throw new IllegalArgumentException("Invalid hall");
        return new Point(8+(room%2==0?-128:128),LEVEL,8+(room<2?-128:128));
    }
    static Point pillar(Point c,int i){return c.offset(PYLONS[i][0],PYLONS[i][1]);}
    static Point pad(Point c){return c.offset(0,16);}
    static Point gate(Point c){return c.offset(0,19);}
    static Point cache(Point c){return c.offset(3,18);}
    static boolean inside(Point c,Point p){
        return abs(c.x-p.x)<=20&&abs(c.z-p.z)<=20&&p.y>=c.y-1&&p.y<c.y+13;
    }
    static boolean ready(Transit w,Point center){
        for(int x=-16;x<=16;x+=16)for(int z=-16;z<=16;z+=16)
            if(!w.actorsReady(center.x+x,center.z+z))return false;
        return true;
    }
    static final class Cell {
        final Point offset;
        final String id;
        final int mode;
        Cell(Point p,String id,int mode){offset=p;this.id=id;this.mode=mode;}
        Point at(Point c){return c.plus(offset.x,offset.y,offset.z);}
    }
    // Lazy initialization on the first opening, never in the render loop.
    static Cell[] plan(){return Layout.PLAN;}
    private static final class Layout {
        static final Cell[] PLAN=new Layout().draw();
        final Map<Point,Cell> cells=new LinkedHashMap<>();
        void put(int x,int y,int z,String id,int mode){
            if(max(abs(x),abs(z))>23)throw new IllegalStateException("Approach crosses a chunk boundary");
            Point p=new Point(x,y,z);
            cells.put(p,new Cell(p,id,mode));
        }
        void stone(int x,int y,int z,int mode){put(x,y,z,FLOOR,mode);}
        void side(int u,int h,int v,String id,int mode){
            put(u,h,v,id,mode);put(-v,h,u,id,mode);put(-u,h,-v,id,mode);put(v,h,-u,id,mode);
        }
        int tile(int x,int z){
            int d=max(abs(x),abs(z));
            if(d==20)return 5;
            if(d==19)return (x+z)%4==0?7:4;
            double r=hypot(x,z);
            for(int i=0;i<5;i++){
                int a=PYLONS[i][0],b=PYLONS[i][1];
                int x1=abs(x-a),z1=abs(z-b);
                if(x1+z1<=1)return 8+i;
                if(x1+z1==2)return 6;
                if(r>2.7&&r<11&&x*a+z*b>0&&abs(x*b-z*a)<=6)return r>=5&&r<7?8+i:3;
            }
            if(r<=1.2)return 7;
            if(abs(r-2.25)<.54||abs(r-10.1)<.54||abs(r-14.9)<.53)return 6;
            if(r<3.7||abs(r-11)<.58||r>17.9)return 5;
            if(abs(r-6.05)<.51)return 4;
            return floorMod(31*x+7*z+(x^z)+x*z,3);
        }
        void surround(){
            // Four galleries, with a bright line at the base of the fog.
            for(int u=-21;u<21;u++){
                side(u,-1,21,FLOOR,5);
                for(int y=0;y<12;y++){
                    int star=floorMod(317*u+59*y+u*y,9);
                    side(u,y,21,WALL,star<2?3:floorMod(2*u+y*y,3));
                }
                for(int h:new int[]{0,1,2,10,11})side(u,h,21,FLOOR,h==1?4:h==2||h==10?6:5);
            }
            for(int j=-2;j<=2;j++){
                int x=j*9,height=abs(j)==2?14:12;
                for(int y=0;y<=height;y++){
                    side(x,y,21,FLOOR,y==2||y==9||y==height?6:5);
                    if(y<3||y>=height-2||y==8)for(int s=-1;s<=1;s+=2)side(x+s,y,21,FLOOR,y==8?4:5);
                    if(y<8&&y>2)side(x,y,21,WALL,y==5?4:3);
                    if(y>=3&&y<=11){
                        side(x,y,20,FLOOR,y==7||y==3?6:y==4?7:5);
                        if(y>=7)for(int s=-1;s<=1;s+=2)side(x+s,y,20,FLOOR,y==9?6:4);
                        if(y>=8)for(int s=-2;s<=2;s+=4)side(x+s,y,20,FLOOR,y==8?6:5);
                        if(y>=9)for(int s=-3;s<=3;s+=6)side(x+s,y,20,FLOOR,y==9?6:5);
                    }
                }
                for(int v=0;v<=2;v++)side(x,10+v,20-v,FLOOR,v==1?7:5);
                if(j<2)for(int s=4;s<=5;s++){
                    side(x+s,10,20,FLOOR,6);side(x+s,11,20,FLOOR,5);
                }
            }
            // Two open aisles lead to the gate. The overhead lintel frames
            // the portal without adding collision at eye level.
            for(int s=-1;s<=1;s+=2){
                for(int h=0;h<=4;h++)stone(2*s,h,19,h==0||h==4?6:5);
                stone(s,4,19,7);
            }
            stone(0,4,19,6);
            stone(0,3,19,5);
            put(0,5,19,WALL,4);
            for(int s=-1;s<=1;s+=2){
                stone(s,2,19,5);stone(s,3,19,6);
                stone(3*s,0,19,4);stone(3*s,1,19,5);
            }
        }
        void pylons(){
            for(int i=0;i<5;i++){
                int x=PYLONS[i][0],z=PYLONS[i][1];
                put(x,0,z,PYLON,i+1);
                put(x,1,z,PYLON,i+9);
                // Suspended school emblem, clear of the player's eye line.
                put(x,6,z,WALL,5+i);
                stone(x,7,z,6);
                for(int v=8;v<=11;v++)stone(x,v,z,v==9?8+i:5);
                stone(x,12,z,6);
                int a=COVER[i][0],b=COVER[i][1],sx=abs(b)>abs(a)?1:0,sz=1-sx;
                for(int t=-1;t<=1;t++)for(int h=0;h<2;h++)
                    stone(a+t*sx,h,b+t*sz,h==0?5:t==0?8+i:4);
            }
        }
        void eclipse(){
            // Concentric rings separated by empty sky, never a ceiling over
            // the player. The colored stones match the five lower pedestals.
            for(int x=-15;x<=15;x++)for(int z=-15;z<=15;z++){
                double r=hypot(x,z);
                if(abs(r-4.1)<.57)stone(x,15,z,7);
                if(abs(r-5.3)<.52)stone(x,16,z,5);
                if(abs(r-11.9)<.58)stone(x,14,z,(x+z)%2==0?6:4);
                if(r<3.37)stone(x,18,z,5);
            }
            for(int i=0;i<5;i++){
                int x=PYLONS[i][0],z=PYLONS[i][1];
                for(int j=6;j<12;j++)stone((int)round(x*j/12.),14,(int)round(z*j/12.),j%3==0?8+i:5);
                stone(x,13,z,7);
            }
        }
        Cell[] draw(){
            for(int x=-20;x<=20;x++)for(int z=-20;z<=20;z++)stone(x,-1,z,tile(x,z));
            surround();pylons();eclipse();
            put(0,0,0,"rift_heart",0);
            put(0,0,19,"rift_gate",0);put(0,1,19,"rift_gate",1);
            put(3,0,18,"return_cache",0);
            return cells.values().toArray(new Cell[0]);
        }
    }
}
