package io.github.leejihoon1592.blacksmith.smelting;

import java.util.List;
import java.util.Map;

public final class MetalPalette {
    // Median opaque pixel colors from the corresponding ingot textures.
    private static final Map<String, Integer> INGOT_COLORS = Map.ofEntries(
            Map.entry("accutyrone", 0x704B60),
            Map.entry("biklis", 0x618F2C),
            Map.entry("brackstal", 0x585863),
            Map.entry("charvin", 0x615962),
            Map.entry("clinsor", 0x777A41),
            Map.entry("conductite", 0x962539),
            Map.entry("criminaltalloi", 0x2A3491),
            Map.entry("duracilium", 0x5E3685),
            Map.entry("durathorn", 0x426479),
            Map.entry("edgastium", 0x8C2F4E),
            Map.entry("enduri", 0x1A59A1),
            Map.entry("flexarite", 0x318A34),
            Map.entry("ginspa", 0x819328),
            Map.entry("granteron", 0x5D308B),
            Map.entry("liselborn", 0x407B6B),
            Map.entry("lumesor", 0x5B5368),
            Map.entry("sprinal", 0x5A6259),
            Map.entry("stevalite", 0x9C1F4B),
            Map.entry("tenaloct", 0x5DA516),
            Map.entry("voltarite", 0x5B5368)
    );


    private static final List<String> METALS = INGOT_COLORS.keySet().stream().sorted().toList();

    private MetalPalette() {}

    public static int color(String metal) { return INGOT_COLORS.getOrDefault(metal, 0x858585); }

    public static int indexForIngot(String path) {
        return path.endsWith("_ingot") ? METALS.indexOf(path.substring(0, path.length() - 6)) + 1 : 0;
    }

    public static int colorForIndex(int index) {
        return index > 0 && index <= METALS.size() ? color(METALS.get(index - 1)) : 0x858585;
    }
}
