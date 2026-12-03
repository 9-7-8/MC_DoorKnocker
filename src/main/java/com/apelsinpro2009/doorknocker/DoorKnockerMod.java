package com.apelsinpro2009.doorknocker;

import com.apelsinpro2009.doorknocker.init.DoorKnockerModSounds;
import com.mojang.logging.LogUtils;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import org.slf4j.Logger;

@Mod("door_knocker")
public final class DoorKnockerMod {
   public static final String MODID = "door_knocker";
   public static final Logger LOGGER = LogUtils.getLogger();

   public DoorKnockerMod(IEventBus bus, ModContainer container) {
      DoorKnockerModSounds.REGISTRY.register(bus);
      DoorKnockerConfig.register(container);
      bus.addListener(DoorKnockerConfig::onConfigEvent);
   }
}
