package dev.echopantheons.mixin;

import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.MusicManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Read the owning namespace before yielding Minecraft's field music to a fight. */
@Mixin(MusicManager.class)
public interface VanillaMusic {
    @Accessor("currentMusic") SoundInstance echopantheons$current();
}
