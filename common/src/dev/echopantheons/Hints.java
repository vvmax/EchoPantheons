package dev.echopantheons;

import java.util.*;

/** The overlay is local to the reader. A single message carries up to 64 cells,
 * even when a client draws at a high frame rate. */
public final class Hints {
    static volatile List<Point> blocks=Collections.emptyList();
    private static List<Point> all=Collections.emptyList();
    private static int duration;
    private static Blueprint pattern;
    private static Point origin;
    interface Probe {
        boolean matches(Point p,Blueprint.Cell cell,boolean floor);
    }
    static void reset(){
        all=blocks=Collections.emptyList();
        duration=0;pattern=null;origin=null;
    }
    static void receive(Page page){
        if(page.clear)reset();
        if(!page.marks.isEmpty()){
            all=blocks=Collections.unmodifiableList(new ArrayList<>(page.marks));
            duration=1200;
            pattern=Blueprint.get(page.pattern);origin=page.origin;
        }
    }
    static void tick(Probe probe){
        if(duration<=0)return;
        if(--duration==0){reset();return;}
        if(duration%10!=0||pattern==null||origin==null)return;
        ArrayList<Point> pending=new ArrayList<>(all.size());
        for(Point p:all){
            Blueprint.Cell c=pattern.relative(origin,p);
            if(!probe.matches(p,c,p.y<origin.y))pending.add(p);
        }
        blocks=Collections.unmodifiableList(pending);
        if(pending.isEmpty())reset();
    }
    static boolean same(String key,int state,Blueprint.Cell c,boolean floor,boolean solid){
        if(c==null)return floor?solid||key.equals("water"):key.equals("air");
        if(c.block.equals("solid"))return solid;
        if(!c.matches(key))return false;
        // A placed empty bowl or unmarked sign is still a pending interaction.
        if(Ritual.markedBowl(c.role))return state==2;
        if(c.role.equals("rune")||c.role.equals("statue"))return state==c.index+1;
        return c.mode<0||state==c.mode;
    }
}
