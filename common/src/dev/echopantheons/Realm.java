package dev.echopantheons;

import java.util.*;

/** Services implemented by both server runtimes. World reads never force chunk generation. */
public interface Realm extends Garden.Soil {
    Archive archive();
    Rules rules();
    long now();
    long clock();
    int difficulty();
    int dimension(); // 0 overworld, 1 Interworld, -1 unsupported
    boolean raining();
    boolean thunder();
    boolean sky(Point pos);
    boolean solid(Point pos);
    List<Pilgrim> players();
    default boolean barrier(Point p,boolean gaze){
        if(!solid(p))return false;
        String id=at(p);
        return !gaze||!id.contains("glass")&&!id.equals("ice");
    }
    default boolean desert(Point p){return false;}
    /** Only tested after the block was identified as water. */
    default boolean source(int x,int y,int z){return mode(x,y,z)==0;}
    /** A created, reversible encounter. A null result means the world refused the spawn. */
    interface Arrival {
        void cancel();
        default String uid(){return "";}
    }
    Arrival summon(Archive.Site altar,Point spawn,UUID encounter,Pilgrim owner);
    default String at(Point p){return block(p.x,p.y,p.z);}
    default int mode(Point p){return mode(p.x,p.y,p.z);}
    default boolean place(Point p,String id,int mode){return set(p.x,p.y,p.z,id,mode);}
    default boolean loaded(Point p){return !at(p).equals("unloaded");}
    default int day(){return (int)Math.floorMod(clock(),24000L);}
    default Pilgrim player(UUID uuid){
        for(Pilgrim p:players())if(p.id().equals(uuid))return p;
        return null;
    }
}
