package com.kettle.pml;

import com.jinqinxixi.trinketsandbaubles.config.ModConfig;

import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.config.ModConfigEvent;


// An example config class. This is not required, but it's a good idea to have one to keep your config organized.
// Demonstrates how to use Forge's config APIs
@Mod.EventBusSubscriber(modid = PML.MODID, bus = Mod.EventBusSubscriber.Bus.MOD)
public class PMLCommonConfig
{
    private static final ForgeConfigSpec.Builder BUILDER = new ForgeConfigSpec.Builder();

    private static final ForgeConfigSpec.BooleanValue RLCRAFT_TWEAKS = BUILDER
            .comment("Activates some tweaks related to a modpack mechanic, by default is set to false")
            .define("RLCraft Tweaks", false);
    private static final ForgeConfigSpec.BooleanValue DEBUG = BUILDER
            .comment("Activates debug to track down damage modification")
            .define("debug", false);

    static final ForgeConfigSpec SPEC = BUILDER.build();

    public static boolean rlcraft_tweaks;
    public static boolean isFirstAidLoaded;
    public static boolean isBountifulBaublesLoaded;
    public static boolean isTrinketsandBaublesLoaded;
    public static boolean poisonStoneFix;
    public static boolean spartanloaded;
    public static boolean debug;

    @SubscribeEvent
    static void onLoad(final ModConfigEvent event)
    {
        rlcraft_tweaks = RLCRAFT_TWEAKS.get();
        isFirstAidLoaded = ModList.get().isLoaded("firstaid");
        isBountifulBaublesLoaded = ModList.get().isLoaded("bountifulbaubles");
        isTrinketsandBaublesLoaded = ModList.get().isLoaded("trinketsandbaubles");
        spartanloaded =  ModList.get().isLoaded("spartanweaponry");
        if (event.getConfig().getFileName().equals("trinketsandbaubles-common.toml")) {
        	poisonStoneFix = ModConfig.POISON_STONE_ACTIVATE_DAMAGE_EVENT.get();
        }
        debug = DEBUG.get();
    }
}
