package dev.echopantheons;

/** Intentional chunk requests are limited to the four arenas, their registered
 * return points, world spawn and the traveler's own saved waystones. */
public interface Transit extends Land {
    Transit other(int dimension,boolean start);
    Point spawnPoint();
    /** May schedule a load, never waits for a future on the server thread. */
    boolean request(Point point,int radius);
    default void release(Point point,int radius){}
    boolean border(Point p);
    default boolean cross(Pilgrim passenger,Point to,float yaw){return cross(passenger,to,yaw,0);}
    boolean cross(Pilgrim passenger,Point to,float yaw,float pitch);
}
