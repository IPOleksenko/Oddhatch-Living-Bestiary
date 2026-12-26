package com.ipoleksenko.oddhatch.mixin;

import com.ipoleksenko.oddhatch.client.AdvancedIncubatorScreen;
import com.ipoleksenko.oddhatch.client.EggRecyclerScreen;
import com.ipoleksenko.oddhatch.client.IncubatorScreen;
import com.ipoleksenko.oddhatch.content.OddhatchRegistry;
import com.ipoleksenko.oddhatch.content.incubator.AdvancedIncubatorMenu;
import com.ipoleksenko.oddhatch.content.incubator.IncubatorMenu;
import com.ipoleksenko.oddhatch.content.recycler.EggRecyclerMenu;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * MC 26.4+ timing-safe lookup for incubator container screens (Fabric &amp; Forge).
 * Avoids {@code bootstrap} running before mod entrypoints populate {@link OddhatchRegistry}.
 */
@Mixin(MenuScreens.class)
public abstract class MenuScreensMixin {
    @SuppressWarnings({"unchecked", "rawtypes"})
    @Inject(method = "getConstructor", at = @At("HEAD"), cancellable = true)
    private static <T extends AbstractContainerMenu> void oddhatch$resolveIncubatorScreen(
        MenuType<T> menuType,
        CallbackInfoReturnable<MenuScreens.ScreenConstructor<T, ?>> cir
    ) {
        if (menuType != null && menuType == OddhatchRegistry.INCUBATOR_MENU_TYPE) {
            MenuScreens.ScreenConstructor<IncubatorMenu, IncubatorScreen> ctor = IncubatorScreen::new;
            cir.setReturnValue((MenuScreens.ScreenConstructor) ctor);
        } else if (menuType != null && menuType == OddhatchRegistry.ADVANCED_INCUBATOR_MENU_TYPE) {
            MenuScreens.ScreenConstructor<AdvancedIncubatorMenu, AdvancedIncubatorScreen> ctor = AdvancedIncubatorScreen::new;
            cir.setReturnValue((MenuScreens.ScreenConstructor) ctor);
        } else if (menuType != null && menuType == OddhatchRegistry.EGG_RECYCLER_MENU_TYPE) {
            MenuScreens.ScreenConstructor<EggRecyclerMenu, EggRecyclerScreen> ctor = EggRecyclerScreen::new;
            cir.setReturnValue((MenuScreens.ScreenConstructor) ctor);
        }
    }
}
