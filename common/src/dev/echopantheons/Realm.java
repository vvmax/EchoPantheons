package dev.echopantheons;

import java.util.*;

/** Services implemented by both server runtimes. World reads never force chunk generation. */
public interface Realm extends Garden.Soil,Blueprint.Terrain {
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
    /** Horizontal broad phase only. Keep the actual height, visibility and
     * shape checks at the call site. The native adapters filter before they
     * allocate a player view. Never cache entities across ticks or portals. */
    default List<Pilgrim> nearby(double x,double z,double reach){
        List<Pilgrim> result=new ArrayList<>();
        for(Pilgrim p:players())if(inside(p.x(),p.z(),x,z,reach))result.add(p);
        return result;
    }
    static boolean inside(double px,double pz,double x,double z,double reach){
        return Math.abs(px-x)<=reach&&Math.abs(pz-z)<=reach;
    }
    /** Stop before reading a block in an absent chunk. Native adapters can
     * check the coordinates and use the same chunk for collision. */
    default boolean blocksRay(int x,int y,int z,boolean gaze){
        Point p=new Point(x,y,z);
        return !loaded(p)||barrier(p,gaze);
    }
    default boolean barrier(Point p,boolean gaze){
        if(!solid(p))return false;
        String id=at(p);
        return !gaze||!id.contains("glass")&&!id.equals("ice");
    }
    /** Called with an already loaded cell above the player's head. */
    default boolean covered(Point at){
        int top=this instanceof Land?((Land)this).ceiling():255;
        for(int y=at.y;y<=top;y++){
            Point q=new Point(at.x,y,at.z);
            if(solid(q)&&Sight.shade(at(q)))return true;
        }
        return false;
    }
    default boolean desert(Point p){return false;}
    /** Only tested after the block was identified as water. */
    default boolean source(int x,int y,int z){return mode(x,y,z)==0;}
    /** Check the intended body, including occupied cells. Called only on
     * loaded terrain, before the single, cancellable summon attempt. */
    boolean canArrive(Roster.Kind kind,Point feet);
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
