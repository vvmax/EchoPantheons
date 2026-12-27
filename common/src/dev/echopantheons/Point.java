package dev.echopantheons;

import java.util.Objects;

/** Integer block coordinates. Storage is scoped to the current world save. */
public final class Point {
    public final int x,y,z;
    public Point(int x,int y,int z){this.x=x;this.y=y;this.z=z;}
    public Point plus(int dx,int dy,int dz){return new Point(x+dx,y+dy,z+dz);}
    public Point offset(int dx,int dz){return plus(dx,0,dz);}
    public long distanceSq(Point p){
        long a=p.x-x,b=p.y-y,c=p.z-z;
        return a*a+b*b+c*c;
    }
    public double distanceSq(double px,double py,double pz){
        double a=px-x-.5,b=py-y,c=pz-z-.5;
        return a*a+b*b+c*c;
    }
    @Override public boolean equals(Object obj){
        if(!(obj instanceof Point))return false;
        Point p=(Point)obj;
        return x==p.x&&y==p.y&&z==p.z;
    }
    @Override public int hashCode(){return (x*239+y)*137+z;}
    @Override public String toString(){return x+","+y+","+z;}
    public static Point parse(String s){
        String[] parts=s.split(",",-1);
        if(parts.length!=3)throw new IllegalArgumentException(s);
        return new Point(Integer.parseInt(parts[0]),Integer.parseInt(parts[1]),Integer.parseInt(parts[2]));
    }
    public String label(){return x+"  "+y+"  "+z;}
}
