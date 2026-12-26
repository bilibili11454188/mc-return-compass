package com.returncompass;

import com.returncompass.command.ReturnCompassCommands;
import com.returncompass.config.ReturnCompassConfig;
import com.returncompass.item.ReturnCompassItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

@Mod(ReturnCompassMod.MOD_ID)
public class ReturnCompassMod {
    public static final String MOD_ID = "returncompass";

    public static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(ForgeRegistries.ITEMS, MOD_ID);

    public static final RegistryObject<Item> RETURN_COMPASS = ITEMS.register(
            "return_compass",
            () -> new ReturnCompassItem(new Item.Properties().stacksTo(1))
    );

    public ReturnCompassMod() {
        IEventBus modEventBus = FMLJavaModLoadingContext.get().getModEventBus();
        ITEMS.register(modEventBus);
        modEventBus.addListener(this::addCreative);

        ModLoadingContext.get().registerConfig(ModConfig.Type.COMMON, ReturnCompassConfig.SPEC);
        MinecraftForge.EVENT_BUS.addListener(ReturnCompassCommands::register);
    }

    private void addCreative(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.TOOLS_AND_UTILITIES) {
            event.accept(RETURN_COMPASS);
        }
    }
}
