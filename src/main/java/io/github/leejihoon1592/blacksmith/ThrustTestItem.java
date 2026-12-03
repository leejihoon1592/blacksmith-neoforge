package io.github.leejihoon1592.blacksmith;

import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tiers;

final class ThrustTestItem extends SwordItem {
    ThrustTestItem() {
        super(Tiers.IRON, new Properties().attributes(createAttributes(Tiers.IRON, 3, -2.3F)));
    }
}
