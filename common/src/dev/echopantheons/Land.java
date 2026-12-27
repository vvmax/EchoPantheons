package dev.echopantheons;

import java.util.Map;

/** Extra overworld queries. Surface returns the first air cell above the
 * heightmap, or UNLOADED without requesting a chunk. */
public interface Land extends Realm {
    int UNLOADED=Integer.MIN_VALUE;
    long seed();
    int surface(int x,int z);
    String climate(Point at);
    boolean container(Point at);
    boolean stock(Point chest,Map<String,Integer> items);
    default int bottom(){return 0;}
    default int ceiling(){return 255;}
    default boolean ready(int x,int z){return surface(x,z)!=UNLOADED;}
    /** Replacement is intentionally narrower than air-or-replaceable. */
    default boolean decorate(Point p,String id,int mode){return place(p,id,mode);}
}
