package com.shootingstar.client;

import com.shootingstar.ShootingStarMod;
import com.shootingstar.StellarRemoteItem;
import net.minecraft.client.Minecraft;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = ShootingStarMod.MODID, value = Dist.CLIENT)
public final class ClientEvents {
    private ClientEvents() {}

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) return;

        while (ClientSetup.OPEN_REMOTE.consumeClick()) {
            if (mc.screen == null && StellarRemoteItem.isHolding(mc.player)) {
                mc.setScreen(new StellarRemoteScreen());
            }
        }
    }
}
