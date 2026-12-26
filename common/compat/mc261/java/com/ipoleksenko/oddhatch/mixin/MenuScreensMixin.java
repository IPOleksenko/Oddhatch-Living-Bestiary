package com.ipoleksenko.oddhatch.mixin;

import com.ipoleksenko.oddhatch.client.AdvancedIncubatorScreen;
import com.ipoleksenko.oddhatch.client.EggRecyclerScreen;
import com.ipoleksenko.oddhatch.client.IncubatorScreen;
import com.ipoleksenko.oddhatch.content.OddhatchRegistry;
import net.minecraft.client.gui.screens.MenuScreens;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** MC 26.1-26.3 lazy registration of incubator screens on first {@code selfTest} / constructor lookup. */
@Mixin(MenuScreens.class)
public abstract class MenuScreensMixin {
    private static boolean oddhatch$registered = false;

    @Inject(method = "getConstructor", at = @At("HEAD"))
    private static void oddhatch$ensureRegistered(CallbackInfoReturnable<?> cir) {
        if (oddhatch$registered) return;
        if (OddhatchRegistry.INCUBATOR_MENU_TYPE != null
            && OddhatchRegistry.ADVANCED_INCUBATOR_MENU_TYPE != null
            && OddhatchRegistry.EGG_RECYCLER_MENU_TYPE != null) {
            oddhatch$registered = true;
            MenuScreens.register(OddhatchRegistry.INCUBATOR_MENU_TYPE, IncubatorScreen::new);
            MenuScreens.register(OddhatchRegistry.ADVANCED_INCUBATOR_MENU_TYPE, AdvancedIncubatorScreen::new);
            MenuScreens.register(OddhatchRegistry.EGG_RECYCLER_MENU_TYPE, EggRecyclerScreen::new);
        }
    }
}
