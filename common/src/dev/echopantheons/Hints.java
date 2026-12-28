package dev.echopantheons;

import dev.echopantheons.Archive.Site;
import dev.echopantheons.Blueprint.Cell;
import java.nio.ByteBuffer;
import java.util.*;

/** One snapshot per request. While following a puzzle, the server sends a
 * six-byte change only when the next step moves or the puzzle ends. */
public final class Hints {
    static final byte PACKET=4;
    private static final int TIME=1200;
    private Hints(){}

    /** Login-local state. The profile stores neither a player nor a world. */
    static final class Guide {
        final Point altar;
        final String pattern;
        final int nonce;
        final long until;
        private Point next;
        Guide(Site s,int nonce,Point step,long now){
            altar=s.pos;pattern=s.id();this.nonce=nonce;next=step;until=now+TIME;
        }
        boolean tick(Hero p){
            if(p.now()>=until||p.world().dimension()!=0)return false;
            Realm w=p.world();
            Site s=w.archive().site(altar);
            Cell cell=s!=null&&pattern.equals(s.id())&&Ritual.visible(p,s)?Ritual.instruction(w,s):null;
            Point q=cell==null?null:cell.at(altar);
            if(q!=null&&p.distance(q)>256)q=null;
            if(Objects.equals(q,next))return q!=null;
            next=q;
            int index=q==null?0:s.scheme().cells.indexOf(cell)+1;
            p.meter(ByteBuffer.allocate(6).put(PACKET).putInt(nonce).put((byte)index).array());
            return q!=null;
        }
    }

    /** Immutable render snapshot. A deferred render on Fabric can outlive
     * the screen that supplied the next plan. Resolve symbols once per scan. */
    static final class Frame {
        final List<Point> cells;
        final int[] symbols;
        final Point step;
        Frame(List<Point> points,Point step){
            this.step=step;cells=Collections.unmodifiableList(points);
            symbols=new int[cells.size()];
            for(int i=0;i<cells.size();i++){
                Point p=cells.get(i);
                Cell c=pattern.relative(origin,p);
                symbols[i]=c!=null?c.symbol():p.y<origin.y?Blueprint.SUPPORT:Blueprint.CLEAR;
            }
        }
        boolean empty(){return cells.isEmpty();}
    }
    private static final Frame NONE=new Frame(Collections.emptyList(),null);
    static volatile Frame frame=NONE;
    private static List<Point> all=Collections.emptyList();
    private static int duration,nonce;
    private static Blueprint pattern;
    private static Point origin,step;

    static void reset(){
        all=Collections.emptyList();
        duration=0;pattern=null;origin=null;step=null;frame=NONE;
    }
    static void receive(Page page){
        if(page.clear)reset();
        if(page.marks.isEmpty())return;
        all=Collections.unmodifiableList(new ArrayList<>(page.marks));
        duration=TIME;pattern=Blueprint.get(page.pattern);origin=page.origin;nonce=page.nonce;
        step=page.step<0?null:all.get(page.step);
        frame=new Frame(all,step);
    }
    static void advance(byte[] data){
        if(data.length!=6||data[0]!=PACKET)throw new IllegalArgumentException("Invalid guide update");
        if(pattern==null||ByteBuffer.wrap(data,1,4).getInt()!=nonce)return;
        int index=(data[5]&255)-1;
        if(index>=pattern.cells.size())throw new IllegalArgumentException("Invalid guide step");
        step=index<0?null:pattern.cells.get(index).at(origin);
    }
    static boolean due(){
        if(duration<=0)return false;
        if(--duration==0){reset();return false;}
        return duration%10==0;
    }
    static void scan(Blueprint.Terrain w){
        if(pattern==null)return;
        ArrayList<Point> pending=new ArrayList<>(all.size());
        if(step!=null)pending.add(step);
        for(Point p:all){
            if(pending.size()==Page.MAX_MARKS)break;
            if(!p.equals(step)&&!done(w,p,pattern.relative(origin,p)))pending.add(p);
        }
        if(pending.isEmpty())reset();
        else frame=new Frame(pending,step);
    }
    private static boolean done(Blueprint.Terrain w,Point p,Cell c){
        if(p.y<origin.y){
            if(c!=null&&!c.correct(w,p))return false;
            Point top=new Point(p.x,origin.y-1,p.z);
            return !p.equals(Ritual.floorProblem(w,top,pattern.rite.finale()));
        }
        if(c==null)return Ritual.empty(w.at(p));
        return installed(w,p,c);
    }
    static boolean installed(Blueprint.Terrain w,Point p,Cell c){
        if(!c.correct(w,p))return false;
        if(Ritual.markedBowl(c.role))return w.mode(p)==2;
        if(c.role.equals("rune")||c.role.equals("statue"))return w.mode(p)==c.index+1;
        return true;
    }
}
