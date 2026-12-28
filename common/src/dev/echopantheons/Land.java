package dev.echopantheons;

import java.util.Map;

/** Extra overworld queries. Surface returns the first air cell above the
 * heightmap, or UNLOADED without requesting a chunk. */
public interface Land extends Realm {
    int UNLOADED=Integer.MIN_VALUE;
    long seed();
    int surface(int x,int z);
    String climate(Point at);
    /** Generator's estimate, never an actual chunk request. */
    default String forecast(Point at){return "";}
    boolean container(Point at);
    boolean stock(Point chest,Map<String,Integer> items);
    default int light(Point p){return 15;}
    default boolean wildlife(){return true;}
    /** A conservative default for worlds without a loaded-entity query. */
    default boolean actorExists(Point center,int radius,String token,String uid){return true;}
    default boolean resident(Point site,int room,String ticket,String id,Point position){return false;}
    default int bottom(){return 0;}
    default int ceiling(){return 255;}
    default boolean ready(int x,int z){return surface(x,z)!=UNLOADED;}
    /** Terrain and entities can finish loading separately. A section with
     * only blocks must not receive helpers or confirm the loss of a boss. */
    default boolean actorsReady(int x,int z){return ready(x,z);}
    /** Replacement is intentionally narrower than air-or-replaceable. */
    default boolean decorate(Point p,String id,int mode){return place(p,id,mode);}
}
