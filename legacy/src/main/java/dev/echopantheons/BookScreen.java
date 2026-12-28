package dev.echopantheons;

import java.util.*;
import net.minecraft.util.MovementInput;
import net.minecraft.client.entity.EntityPlayerSP;
import cpw.mods.fml.client.registry.ClientRegistry;
import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import net.minecraft.client.*;
import net.minecraft.client.gui.*;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.renderer.texture.TextureUtil;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import org.lwjgl.input.*;
import org.lwjgl.opengl.GL11;

public final class BookScreen extends GuiScreen implements BookView.Canvas {
    private static final String CATEGORY="key.categories.echopantheons";
    private static final KeyBinding journal=new KeyBinding("key.echopantheons.journal",Keyboard.KEY_J,CATEGORY);
    private static final KeyBinding charm=new KeyBinding("key.echopantheons.charm",Keyboard.KEY_V,CATEGORY);
    private static final Map<String,ResourceLocation> textures=new HashMap<>();
    private final Map<String,ItemStack> icons=new HashMap<>();
    private final BookView book;
    private final Panels fills=new Panels();
    private boolean scrollDrag;
    private int scaleFactor;

    static void setup(){
        ClientPrefs.LOCAL.open(Minecraft.getMinecraft().mcDataDir);
        Signs.setup();
        ClientRegistry.registerKeyBinding(journal);
        ClientRegistry.registerKeyBinding(charm);
        FMLCommonHandler.instance().bus().register(new Keys());
    }
    // EntityPlayerSP scales every using-item input by .2. Delegate to the active
    // controls for as long as a mod shield is raised, compensating only that factor.
    static final class GuardInput extends MovementInput {
        final MovementInput controls;
        GuardInput(MovementInput controls){this.controls=controls;}
        public void updatePlayerMoveState(){
            controls.updatePlayerMoveState();
            moveStrafe=controls.moveStrafe*3.25f;moveForward=controls.moveForward*3.25f;
            jump=controls.jump;sneak=controls.sneak;
        }
    }
    public static final class Keys {
        private void shield(EntityPlayerSP p){
            if(p==null||p.movementInput==null)return;
            Content.Def d=p.isUsingItem()?Content.ITEMS.get(ForgeContent.key(p.getItemInUse())):null;
            boolean protect=d!=null&&d.shield()&&!p.isRiding();
            if(p.movementInput instanceof GuardInput){
                if(!protect)p.movementInput=((GuardInput)p.movementInput).controls;
            }else if(protect)p.movementInput=new GuardInput(p.movementInput);
        }
        @SubscribeEvent public void frame(TickEvent.RenderTickEvent event){
            HeldRelic.partial=event.renderTickTime;
        }
        @SubscribeEvent public void update(TickEvent.ClientTickEvent event){
            if(event.phase!=TickEvent.Phase.END){shield(Minecraft.getMinecraft().thePlayer);return;}
            Minecraft game=Minecraft.getMinecraft();
            Signs.tick(game);
            boolean online=game.thePlayer!=null&&game.theWorld!=null&&!game.isSingleplayer();
            int request=CombatClock.CLIENT.poll(online?game.theWorld:null,
                online?(int)game.theWorld.getTotalWorldTime():0,System.nanoTime(),Traces.CLIENT.view().length>0);
            if(request!=0)BookPackets.NET.sendToServer(new BookPackets.Pulse(request));
            if(game.thePlayer==null){Hints.reset();Honors.clear();return;}
            if(game.currentScreen!=null)return;
            if(journal.isPressed())send(0,Page.OPEN);
            if(charm.isPressed())send(0,Page.CHARM);
        }
    }
    static void receive(Page page){
        Minecraft mc=Minecraft.getMinecraft();
        mc.func_152344_a(()->{
            if(mc.thePlayer==null)return;
            Hints.receive(page);
            if(!page.hide)mc.displayGuiScreen(new BookScreen(page));
            else if(mc.currentScreen instanceof BookScreen)mc.displayGuiScreen(null);
        });
    }
    private static void send(int nonce,int index){BookPackets.NET.sendToServer(new BookPackets.Click(nonce,index));}
    BookScreen(Page page){book=new BookView(page);}
    private static final class Tile {
        // The picture already owns an ARGB raster. Send it directly, keeping
        // just one GPU texture per size for the lifetime of the screen.
        final int texture=TextureUtil.glGenTextures();
        BookView.Picture uploaded;
        int revision;
        Tile(int n){TextureUtil.allocateTexture(texture,n,n);}
        void bind(BookView.Picture data){
            if(data!=uploaded||data.revision!=revision){
                TextureUtil.uploadTexture(texture,data.pixels,data.size,data.size);
                uploaded=data;revision=data.revision;
            }
            GL11.glBindTexture(GL11.GL_TEXTURE_2D,texture);
        }
        void close(){
            TextureUtil.deleteTexture(texture);
        }
    }
    private final Map<Integer,Tile> tiles=new HashMap<>();
    @Override public void updateScreen(){book.tick();}
    @Override public void onGuiClosed(){
        for(Tile tile:tiles.values())tile.close();
        tiles.clear();super.onGuiClosed();
    }
    public Portrait.Skin loadSkin(String kind){
        ResourceLocation id=new ResourceLocation(Roster.DOMAIN,"textures/entity/"+kind+".png");
        try(java.io.InputStream in=mc.getResourceManager().getResource(id).getInputStream()){
            java.awt.image.BufferedImage image=javax.imageio.ImageIO.read(in);
            if(image==null)return null;
            int w=image.getWidth(),h=image.getHeight();
            return new Portrait.Skin(w,h,image.getRGB(0,0,w,h,null,0,w));
        }catch(java.io.IOException e){return null;}
    }
    public void draw(BookView.Picture data,int x,int y,int size){
        fills.flush();
        int n=data.size;
        GL11.glColor4f(1,1,1,1);
        tiles.computeIfAbsent(n,Tile::new).bind(data);
        func_152125_a(x,y,0,0,n,n,size,size,n,n);
    }
    @Override public boolean doesGuiPauseGame(){return false;}
    @Override public void initGui(){
        // In 1.7 a click whose release occurs inside a newly opened GUI can
        // leave useItem down after closing, immediately reopening the chest.
        KeyBinding use=mc.gameSettings.keyBindUseItem;
        KeyBinding.setKeyBindState(use.getKeyCode(),false);
        while(use.isPressed()){ /* consume queued repeats */ }
        book.language(!mc.gameSettings.language.startsWith("ru"));
        book.invalidate();
        scaleFactor=new ScaledResolution(mc,mc.displayWidth,mc.displayHeight).getScaleFactor();
    }
    @Override protected void keyTyped(char letter,int code){
        if(book.panel()){
            switch(code){
                case Keyboard.KEY_ESCAPE:case Keyboard.KEY_BACK:book.leavePanel();return;
                case Keyboard.KEY_LEFT:book.adjust(-1);return;
                case Keyboard.KEY_RETURN:case Keyboard.KEY_SPACE:book.adjust(book.viewing()?0:1);return;
                case Keyboard.KEY_RIGHT:book.adjust(1);return;
                default:break;
            }
        }
        if(code==journal.getKeyCode()||code==Keyboard.KEY_ESCAPE){mc.displayGuiScreen(null);return;}
        switch(code){
            case Keyboard.KEY_BACK:send(book.nonce(),Page.BACK);break;
            case Keyboard.KEY_PRIOR:book.turn(-1);break;
            case Keyboard.KEY_NEXT:book.turn(1);break;
            case Keyboard.KEY_DOWN:book.scroll(20);break;
            case Keyboard.KEY_UP:book.scroll(-20);break;
            case Keyboard.KEY_HOME:book.first();break;
            case Keyboard.KEY_END:book.last();break;
            default:super.keyTyped(letter,code);
        }
    }
    @Override public void handleMouseInput(){
        super.handleMouseInput();
        int wheel=Mouse.getEventDWheel();
        if(wheel!=0)book.scroll(wheel<0?25:-25);
    }
    @Override protected void mouseClicked(int x,int y,int button){
        if(button==1){if(!book.leavePanel())send(book.nonce(),Page.BACK);return;}
        if(button!=0)return;
        int choice=book.click(x,y);scrollDrag=book.slider();
        if(choice==Page.CLOSE)mc.displayGuiScreen(null);
        else if(choice>=0||choice==Page.BACK)send(book.nonce(),choice);
    }
    @Override protected void mouseClickMove(int x,int y,int button,long dt){if(scrollDrag&&button==0)book.drag(x,y);}
    @Override protected void mouseMovedOrUp(int x,int y,int button){if(button==0)scrollDrag=false;}
    @Override public void drawScreen(int mouseX,int mouseY,float dt){
        drawDefaultBackground();
        GL11.glPushAttrib(GL11.GL_ENABLE_BIT|GL11.GL_COLOR_BUFFER_BIT|GL11.GL_CURRENT_BIT|GL11.GL_SCISSOR_BIT);
        try{
            GL11.glDisable(GL11.GL_DEPTH_TEST);
            GL11.glDisable(GL11.GL_LIGHTING);
            book.draw(this,width,height,mouseX,mouseY);
            fills.flush();
        }finally{fills.discard();GL11.glPopAttrib();}
    }
    public int width(String text){return fontRendererObj.getStringWidth(text);}
    public void box(int x,int y,int w,int h,int argb){fills.add(x,y,w,h,argb);}
    public void text(String label,int x,int y,int argb){fills.flush();fontRendererObj.drawString(label,x,y,argb);}
    public void texture(String name,int x,int y,int w,int h){
        fills.flush();
        ResourceLocation texture=textures.computeIfAbsent(name,v->new ResourceLocation(Roster.DOMAIN,
            "textures/"+(v.startsWith("item/")?"items/"+v.substring(5):"gui/"+v)+".png"));
        GL11.glColor4f(1,1,1,1);
        GL11.glEnable(GL11.GL_BLEND);GL11.glBlendFunc(GL11.GL_SRC_ALPHA,GL11.GL_ONE_MINUS_SRC_ALPHA);
        mc.getTextureManager().bindTexture(texture);
        func_146110_a(x,y,0f,0f,w,h,w,h);
        GL11.glDisable(GL11.GL_BLEND);
    }
    private static ItemStack displayItem(String key){
        if(!key.startsWith("minecraft:"))return ForgeContent.stack(key,1);
        String[] parts=key.split("#",2);
        net.minecraft.item.Item item=(net.minecraft.item.Item)net.minecraft.item.Item.itemRegistry.getObject(parts[0]);
        if(item!=null){
            try{
                int variant=parts.length<2?0:Integer.parseInt(parts[1]);
                if(variant>=0&&variant<32768)return new ItemStack(item,1,variant);
            }catch(NumberFormatException ignored){}
        }
        return ForgeContent.stack("return_cache",1);
    }
    public void item(String key,int x,int y){
        fills.flush();
        GL11.glPushAttrib(GL11.GL_ENABLE_BIT|GL11.GL_COLOR_BUFFER_BIT|GL11.GL_CURRENT_BIT);
        try{
            GL11.glColor4f(1,1,1,1);
            GL11.glEnable(GL11.GL_DEPTH_TEST);
            RenderHelper.enableGUIStandardItemLighting();
            itemRender.renderItemAndEffectIntoGUI(fontRendererObj,mc.getTextureManager(),
                icons.computeIfAbsent(key,BookScreen::displayItem),x,y);
            RenderHelper.disableStandardItemLighting();
        }finally{GL11.glPopAttrib();}
    }
    public void clip(int x,int y,int w,int h){
        fills.flush();
        int f=scaleFactor;
        GL11.glEnable(GL11.GL_SCISSOR_TEST);GL11.glScissor(x*f,mc.displayHeight-(y+h)*f,w*f,h*f);
    }
    public void unclip(){fills.flush();GL11.glDisable(GL11.GL_SCISSOR_TEST);}
}
