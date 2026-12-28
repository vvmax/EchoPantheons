package dev.echopantheons;

import java.util.UUID;
import static java.lang.Math.*;

/** A one-query snapshot. Server adapters filter friends, bystanders, pets and
 * protected projectiles here. Combat state never holds native entity handles. */
abstract class Target {
    final UUID id;
    final double x,y,z,height,radius;
    final boolean elite,projectile;
    Target(UUID id,double x,double y,double z,double height,double width,boolean elite,boolean shot){
        this.id=id;this.x=x;this.y=y;this.z=z;
        this.height=height;radius=max(.1,min(1.75,width*.5));this.elite=elite;projectile=shot;
    }
    double core(){return y+height*.57;}
    double gap(double px,double py,double pz){
        double dx=px-x,dy=max(0,max(y-py,py-y-height)),dz=pz-z;
        return sqrt(dx*dx+dy*dy+dz*dz);
    }
    abstract boolean hurt(float amount,boolean magic);
    abstract void push(double x,double y,double z);
    abstract void bind(int ticks,double percent);
    abstract void cut();
}
