package dev.echopantheons;

import static java.lang.Math.*;

/** Local first-person poses around the model's real grip. Unit lengths
 * are blocks before applying the item's normal hand display transform. */
final class Grip {
    final float x,y,z,pitch,roll;
    private Grip(double x,double y,double z,double pitch,double roll){
        this.x=(float)x;this.y=(float)y;this.z=(float)z;
        this.pitch=(float)pitch;this.roll=(float)roll;
    }
    static Grip draw(String key,double t){
        if(t<=0)return null;
        switch(key){
            case "gungnir":return new Grip(-.12*t,.18*t,.065*t,-14*t,-28*t);
            case "ra_staff":return new Grip(-.07*t,.17*t,.12*t,15*t,-9*t);
            case "oni_kanabo":return new Grip(.09*t,.25*t,.06*t,27*t,-26*t);
            case "thunder_drum":
                double beat=sin(t*PI*2);
                return new Grip(-.12*t,.26*t+.041*beat,.09*t,8*t+7*beat,-16*t);
            default:return null;
        }
    }
}
