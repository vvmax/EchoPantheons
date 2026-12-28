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
            if(ctx.client().player!=null)Meter.receive(msg.data());
        });
        ClientPlayNetworking.registerGlobalReceiver(BookPackets.Leaf.ID,(msg,ctx)->{
            Page leaf=Page.decode(msg.bytes());
            if(ctx.client().player==null)return;
            Hints.receive(leaf);
            if(!leaf.hide)ctx.client().gui.setScreen(new BookScreen(leaf));
            else if(ctx.client().gui.screen() instanceof BookScreen)ctx.client().gui.setScreen(null);
        });
        ClientPlayConnectionEvents.DISCONNECT.register((handler,client)->{
            Hints.reset();Honors.clear();
        });
        ClientTickEvents.END_CLIENT_TICK.register(client->{
            Signs.tick(client);
            if(client.player==null||client.gui.screen()!=null)return;
            while(journal.consumeClick())send(0,Page.OPEN);
            while(charm.consumeClick())send(0,Page.CHARM);
        });
    }
    private static void send(int nonce,int index){
        if(ClientPlayNetworking.canSend(BookPackets.Click.ID))
            ClientPlayNetworking.send(new BookPackets.Click(nonce,index));
    }
    private NativeImage image;
    private TextureResources diagram;
    private BattleMap uploaded;
    private int revision;
    @Override public void tick(){super.tick();book.tick();}
    @Override public void removed(){
        if(diagram!=null){diagram.close();diagram=null;uploaded=null;}
        if(image!=null){image.close();image=null;}
        super.removed();
    }
    public void map(BattleMap data,int x,int y){
        int n=BattleMap.SIZE;
        if(data!=uploaded||data.revision!=revision){
            if(image==null)image=new NativeImage(n,n,false);
            for(int j=0;j<n;j++)for(int i=0;i<n;i++)image.setPixel(i,j,data.pixels[j*n+i]);
            if(diagram==null)diagram=TextureResources.from2dImage(()->"EchoPantheons attack",image);
            else image.writeToGpuTexture(RenderSystem.getDevice().createCommandEncoder(),diagram.texture());
            uploaded=data;revision=data.revision;
        }
        gui.blit(diagram.textureView(),diagram.sampler(),x,y,x+n,y+n,0,1,0,1);
    }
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
        gui.fill(0,0,width,height,0x55202a3f);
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
