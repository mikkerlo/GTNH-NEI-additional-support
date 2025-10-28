package com.mikkerlo.gtnhNeiAdditionalSupport;

import com.google.common.collect.ImmutableList;
import jdk.nashorn.internal.ir.annotations.Immutable;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import cpw.mods.fml.common.Loader;
import cpw.mods.fml.common.Mod;
import cpw.mods.fml.common.Mod.EventHandler;
import cpw.mods.fml.common.ModContainer;
import cpw.mods.fml.common.event.FMLInitializationEvent;
import cpw.mods.fml.common.event.FMLPreInitializationEvent;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

import codechicken.nei.DefaultBookmarkContainerHandler;
import codechicken.nei.api.API;
import net.minecraft.client.gui.inventory.GuiContainer;

import javax.annotation.Nullable;
import java.util.Objects;

@Mod(
        modid = GTNHNeiAdditionalSupport.MOD_ID,
        name = "GTNH NEI Additional Support",
        version = Tags.VERSION,
        dependencies = "required-after:Forge@[10.13.4.1614,);"+
                "required-after:NotEnoughItems;" +
                "after:hbm;",
        acceptedMinecraftVersions = "[1.7.10]"
)
public class GTNHNeiAdditionalSupport {

    static final String MOD_ID = "gtnhNeiAdditionalSupport";
    private static final String REQUIRED_NEI_VERSION_SUFFIX = "-GTNH";
    private static final Logger LOGGER = LogManager.getLogger(MOD_ID);

    @EventHandler
    public void preInit(FMLPreInitializationEvent event) {
        if (!Loader.isModLoaded("NotEnoughItems")) {
            throw new IllegalStateException("GTNH NEI Additional Support requires NotEnoughItems to be installed.");
        }
        final ModContainer neiContainer = Loader.instance().getIndexedModList().get("NotEnoughItems");
        if (neiContainer == null) {
            throw new IllegalStateException("NotEnoughItems mod container could not be located.");
        }
        final String neiVersion = neiContainer.getVersion();
        LOGGER.info(neiContainer.getModId());
        LOGGER.info("Detected NotEnoughItems version {}", neiVersion);
        if (neiVersion == null || !neiVersion.endsWith(REQUIRED_NEI_VERSION_SUFFIX)) {
            throw new IllegalStateException("GTNH NEI Additional Support requires GTNH NotEnoughItems version at least 2.8.9."
                    + " Found: " + neiVersion);
        }
        LOGGER.info("Initializing {}", event.getModMetadata().name);
    }

    @EventHandler
    public void init(FMLInitializationEvent event) {
        if (!Loader.isModLoaded("hbm")) {
            LOGGER.info("HBM Nuclear Tech not detected, skipping steel crate bookmark integration.");
            return;
        }

        registerSteelCrateBookmarkHandler();
    }

    @SideOnly(Side.CLIENT)
    @Nullable
    private Class<? extends GuiContainer> getGuiClassByName(String className) {
        try {
            final Class<?> rawClass = Class.forName(className);
            if (!GuiContainer.class.isAssignableFrom(rawClass)) {
                LOGGER.warn("Class {} does not extend GuiContainer, cannot register bookmark handler.", className);
                return null;
            }
            return (Class<? extends GuiContainer>) rawClass;
        } catch (ClassNotFoundException exception) {
            return null;
        }
    }

    @SideOnly(Side.CLIENT)
    private void registerSteelCrateBookmarkHandler() {
        final ImmutableList<String> defaultGuiClassName = ImmutableList.of(
                "com.hbm.inventory.gui.GUICrateSteel",
                "com.hbm.inventory.gui.GUICrateIron",
                "com.hbm.inventory.gui.GUICrateDesh",
                "com.hbm.inventory.gui.GUICrateTemplate",
                "com.hbm.inventory.gui.GUICrateTungsten"
        );

        defaultGuiClassName.stream()
                .map(this::getGuiClassByName)
                .filter(Objects::nonNull)
                .forEach(c -> {
                    API.registerBookmarkContainerHandler(c, new DefaultBookmarkContainerHandler());
                });
    }
}
