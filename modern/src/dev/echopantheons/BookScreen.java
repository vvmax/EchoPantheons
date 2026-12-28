package dev.echopantheons;

import java.util.*;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.networking.v1.*;
import net.minecraft.client.*;
import net.minecraft.client.gui.*;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.renderer.texture.TextureResources;

final class BookScreen extends Screen implements BookView.Canvas {
    private static KeyMapping journal,charm;
    private static final Map<String,Identifier> textures=new HashMap<>();
    private final Map<String,ItemStack> icons=new HashMap<>();
    private final BookView book;
    private GuiGraphicsExtractor gui;
    private boolean scrollDrag;

    BookScreen(Page page){
        super(Component.literal(page.title));
        book=new BookView(page);book.language(!Minecraft.getInstance().options.languageCode.startsWith("ru"));
    }
    static void setup(){
        ClientPrefs.LOCAL.open(Minecraft.getInstance().gameDirectory);
        Signs.setup();
        var category=KeyMapping.Category.register(EchoFabric.id("controls"));
        journal=KeyMappingHelper.registerKeyMapping(new KeyMapping("key.echopantheons.journal",InputConstants.KEY_J,category));
        charm=KeyMappingHelper.registerKeyMapping(new KeyMapping("key.echopantheons.charm",InputConstants.KEY_V,category));
        ClientPlayNetworking.registerGlobalReceiver(BookPackets.Glimpse.ID,(msg,ctx)->{
            var level=ctx.client().level;
            if(ctx.client().player==null||level==null||msg.data().length==0)return;
            Trails.enter(level);
            if(msg.data()[0]==CombatClock.PACKET)
                CombatClock.CLIENT.receive(level,(int)level.getGameTime(),System.nanoTime(),msg.data());
            else Meter.receive(msg.data());
        });
        ClientPlayNetworking.registerGlobalReceiver(BookPackets.Leaf.ID,(msg,ctx)->{
            Page leaf=Page.decode(msg.bytes());
            if(ctx.client().player==null)return;
            Hints.receive(leaf);
            if(!leaf.hide)ctx.client().gui.setScreen(new BookScreen(leaf));
            else if(ctx.client().gui.screen() instanceof BookScreen)ctx.client().gui.setScreen(null);
        });
        ClientPlayConnectionEvents.DISCONNECT.register((handler,client)->{
            Trails.enter(null);Hints.reset();Honors.clear();
        });
        ClientTickEvents.END_CLIENT_TICK.register(client->{
            Signs.tick(client);
            var level=client.level;
            boolean online=client.player!=null&&level!=null&&!client.hasSingleplayerServer()
                    &&!level.tickRateManager().isFrozen()&&level.tickRateManager().tickrate()==20;
            int request=CombatClock.CLIENT.poll(online?level:null,online?(int)level.getGameTime():0,
                System.nanoTime(),Traces.CLIENT.view().length>0);
            if(request!=0&&ClientPlayNetworking.canSend(BookPackets.Pulse.ID))
                ClientPlayNetworking.send(new BookPackets.Pulse(request));
            if(client.player==null||client.gui.screen()!=null)return;
            while(journal.consumeClick())send(0,Page.OPEN);
            while(charm.consumeClick())send(0,Page.CHARM);
        });
    }
    private static void send(int nonce,int index){
        if(ClientPlayNetworking.canSend(BookPackets.Click.ID))
            ClientPlayNetworking.send(new BookPackets.Click(nonce,index));
    }
    private static final class Tile {
        final NativeImage image;
        TextureResources texture;
        BookView.Picture uploaded;
        int revision;
        Tile(int n){image=new NativeImage(n,n,false);}
        void update(BookView.Picture data){
            if(data==uploaded&&data.revision==revision)return;
            int n=data.size;
            for(int j=0;j<n;j++)for(int i=0;i<n;i++)image.setPixel(i,j,data.pixels[j*n+i]);
            if(texture==null)texture=TextureResources.from2dImage(()->"EchoPantheons Chronicle",image);
            else image.writeToGpuTexture(RenderSystem.getDevice().createCommandEncoder(),texture.texture());
            uploaded=data;revision=data.revision;
        }
        void close(){
            if(texture!=null)texture.close();
            image.close();
        }
    }
    private final Map<Integer,Tile> tiles=new HashMap<>();
    @Override public void tick(){super.tick();book.tick();}
    @Override public void removed(){
        for(Tile tile:tiles.values())tile.close();
        tiles.clear();super.removed();
    }
    public Portrait.Skin loadSkin(String kind){
        var id=EchoFabric.id("textures/entity/"+kind+".png");
        try(var in=Minecraft.getInstance().getResourceManager().open(id);var png=NativeImage.read(in)){
            return new Portrait.Skin(png.getWidth(),png.getHeight(),png.getPixels());
        }catch(java.io.IOException e){return null;}
    }
    public void draw(BookView.Picture data,int x,int y,int size){
        Tile tile=tiles.computeIfAbsent(data.size,Tile::new);
        tile.update(data);
        var tex=tile.texture;
        gui.blit(tex.textureView(),tex.sampler(),x,y,x+size,y+size,0,1,0,1);
    }
    // The Chronicle is a live overlay like the inventory. Use the
    // in-world gradient, keeping the surroundings visible during combat.
    @Override public boolean isInGameUi(){return true;}
    @Override public boolean isPauseScreen(){return false;}
    @Override public boolean keyPressed(KeyEvent key){
        if(book.panel()){
            switch(key.key()){
                case InputConstants.KEY_ESCAPE,InputConstants.KEY_BACKSPACE -> {return book.leavePanel();}
                case InputConstants.KEY_LEFT -> {book.adjust(-1);return true;}
                case InputConstants.KEY_RETURN,InputConstants.KEY_SPACE -> {book.adjust(book.viewing()?0:1);return true;}
                case InputConstants.KEY_RIGHT -> {book.adjust(1);return true;}
            }
        }
        if(journal.matches(key)||key.key()==InputConstants.KEY_ESCAPE){onClose();return true;}
        switch(key.key()){
            case InputConstants.KEY_BACKSPACE -> send(book.nonce(),Page.BACK);
            case InputConstants.KEY_PAGEUP -> book.turn(-1);
            case InputConstants.KEY_PAGEDOWN -> book.turn(1);
            case InputConstants.KEY_DOWN -> book.scroll(20);
            case InputConstants.KEY_UP -> book.scroll(-20);
            case InputConstants.KEY_HOME -> book.first();
            case InputConstants.KEY_END -> book.last();
            default -> {return super.keyPressed(key);}
        }
        return true;
    }
    @Override public boolean mouseScrolled(double x,double y,double dx,double dy){
        book.scroll((int)(-dy*25));return true;
    }
    @Override public boolean mouseClicked(MouseButtonEvent e,boolean twice){
        if(e.isRightMouse()){if(!book.leavePanel())send(book.nonce(),Page.BACK);return true;}
        if(!e.isLeftMouse())return false;
        int button=book.click((int)e.x(),(int)e.y());scrollDrag=book.slider();
        if(button==Page.CLOSE)onClose();
        else if(button>=0||button==Page.BACK)send(book.nonce(),button);
        return true;
    }
    @Override public boolean mouseDragged(MouseButtonEvent e,double dx,double dy){
        if(scrollDrag)book.drag((int)e.x(),(int)e.y());return scrollDrag;
    }
    @Override public boolean mouseReleased(MouseButtonEvent e){scrollDrag=false;return true;}
    @Override public void extractRenderState(GuiGraphicsExtractor graphics){
        gui=graphics;
        book.draw(this,width,height,graphics.mouseX(),graphics.mouseY());
    }
    public int width(String text){return font.width(text);}
    public void box(int x,int y,int w,int h,int argb){gui.fill(x,y,x+w,y+h,argb);}
    public void text(String label,int x,int y,int argb){gui.text(font,label,x,y,argb,false);}
    public void texture(String name,int x,int y,int w,int h){
        Identifier tex=textures.computeIfAbsent(name,v->EchoFabric.id("textures/"+(v.startsWith("item/")?"":"gui/")+v+".png"));
        gui.blit(GuiPipeline.TEXTURED,tex,x,y,0f,0f,w,h,w,h);
    }
    private static ItemStack displayItem(String key){
        if(!key.startsWith("minecraft:"))return FabricContent.stack(key,1);
        Identifier id=Identifier.tryParse(key);
        if(id!=null){
            var item=net.minecraft.core.registries.BuiltInRegistries.ITEM.getValue(id);
            if(item!=null&&item!=net.minecraft.world.item.Items.AIR)return item.getDefaultInstance();
        }
        return FabricContent.stack("return_cache",1);
    }
    public void item(String key,int x,int y){gui.item(icons.computeIfAbsent(key,BookScreen::displayItem),x,y);}
    public void clip(int x,int y,int w,int h){gui.enableScissor(x,y,x+w,y+h);}
    public void unclip(){gui.disableScissor();}
}
