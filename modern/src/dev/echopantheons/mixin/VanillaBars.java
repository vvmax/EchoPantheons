package dev.echopantheons.mixin;

import java.util.Map;
import java.util.UUID;
import net.minecraft.client.gui.components.BossHealthOverlay;
import net.minecraft.client.gui.components.LerpingBossEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Leave space for withers, dragons and bars owned by other mods. */
@Mixin(BossHealthOverlay.class)
public interface VanillaBars {
    @Accessor("events") Map<UUID,LerpingBossEvent> echopantheons$events();
}
