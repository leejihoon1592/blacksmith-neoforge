package io.github.leejihoon1592.blacksmith;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;

public final class WorkstationMenus {
    private WorkstationMenus() {}

    public static void closeInvalid(Level level) {
        if (!(level instanceof ServerLevel server)) return;
        for (var player : server.players()) {
            var menu = player.containerMenu;
            if (menu == player.inventoryMenu) continue;
            net.minecraft.world.inventory.MenuType<?> type;
            try {
                type = menu.getType();
            } catch (UnsupportedOperationException ignored) {
                // Some menus have no registered type, so they do not belong to this mod.
                continue;
            }
            var key = BuiltInRegistries.MENU.getKey(type);
            if (key != null && key.getNamespace().equals(BlacksmithMod.MODID) && !menu.stillValid(player)) {
                player.closeContainer();
            }
        }
    }
}
