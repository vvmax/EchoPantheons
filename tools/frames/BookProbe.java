package dev.echopantheons;

/** Inserted solely in the optional --chronicle build of a test client.
 * Measure the submitted UI work separately from the full frame interval. */
final class BookProbe {
    private static long time,bytes;
    private static FrameProbe probe;
    private static int stage,scene;
    private static Object current;
    static boolean active(Object screen){return current!=null&&screen==current;}
    static BookScreen create(FrameProbe p,int index){
        probe=p;scene=index;stage=0;
        p.pagesOpen=index>=0;
        if(index<0){current=null;return null;}
        if(ClientPrefs.LOCAL.steady())throw new IllegalStateException("Open a test profile allowing motion");
        Page page=new Page();
        page.back=true;page.tab=2;page.title="Бестиарий";page.subtitle="Встречи и поведение";
        if(scene==1)page.add(Page.REPLAY,"raijin","Разобрать приём",-2);
        else if(scene==2||scene==3)page.add(Page.REPLAY,"susanoo","Разобрать приём",-3);
        else if(scene==5)page.add(Page.PICTURE,"tengu_fan","Веер тэнгу",-1);
        else{
            page.add(Page.PORTRAIT,"nameless","Безымянный", -1);
            page.status(true,"Встречено");page.status(true,"Победа");
            page.add(Page.LINK,"pantheon_codex","Ритуал и схема",0);
        }
        BookScreen screen=new BookScreen(page);
        current=screen;
        return screen;
    }
    static void start(Object screen){
        if(!active(screen))return;
        bytes=allocated();time=System.nanoTime();
    }
    private static long allocated(){
        return probe.threads.getThreadAllocatedBytes(Thread.currentThread().getId());
    }
    static void end(Object screen,BookView view,int w,int h){
        if(!active(screen))return;
        probe.painted=System.nanoTime()-time;
        probe.volume=allocated()-bytes;
        probe.drawn++;
        if(scene==0||stage>=2)return;
        int x=(w-BookView.W)/2,y=(h-BookView.H)/2;
        if(stage++==0){
            view.click(x+129,y+48);
            if(!view.viewing())throw new IllegalStateException("Cannot enter panel");
        }else if(scene<=3){
            view.click(x+40,y+148);
            view.click(x+40,y+130);view.click(x+40,y+130);
            if(scene>1)view.click(x+42,y+55);
            if(scene==3)view.click(x+45,y+113);
        }else if(scene==5){
            view.click(x+42,y+42);
            view.click(x+42,y+120);
            view.click(x+42,y+140);
        }
    }
}
