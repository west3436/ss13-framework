package io.github.west3436.ss13.client;

import io.github.west3436.ss13.api.FrameworkApi;
import io.github.west3436.ss13.window.WindowSkins;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;

/** Forgets a server's window skins when the player leaves it: the next server may have none to send. */
@EventBusSubscriber(modid = FrameworkApi.MOD_ID, value = Dist.CLIENT)
public final class WindowSkinReset {
    private WindowSkinReset() {}

    @SubscribeEvent
    public static void loggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
        WindowSkins.forgetReceived();
    }
}
