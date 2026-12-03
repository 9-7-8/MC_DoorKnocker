package com.apelsinpro2009.doorknocker;

import com.electronwill.nightconfig.core.file.CommentedFileConfig;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.config.IConfigSpec.ILoadedConfig;
import net.neoforged.fml.config.ModConfig.Type;
import net.neoforged.fml.event.config.ModConfigEvent;
import net.neoforged.neoforge.common.ModConfigSpec;
import net.neoforged.neoforge.common.ModConfigSpec.BooleanValue;
import net.neoforged.neoforge.common.ModConfigSpec.Builder;
import net.neoforged.neoforge.common.ModConfigSpec.DoubleValue;
import net.neoforged.neoforge.common.ModConfigSpec.IntValue;
import org.apache.commons.lang3.tuple.Pair;

public class DoorKnockerConfig {
   public static final DoorKnockerConfig.Common COMMON;
   public static final ModConfigSpec COMMON_SPEC;
   private static ModConfig registeredConfig;

   public static void register(ModContainer context) {
      context.registerConfig(Type.COMMON, COMMON_SPEC, "doorknocker-common.toml");
   }

   public static void onConfigEvent(ModConfigEvent event) {
      if (event.getConfig().getSpec() == COMMON_SPEC) {
         registeredConfig = event.getConfig();
      }
   }

   public static boolean reloadFromDisk() {
      if (registeredConfig != null && registeredConfig.getLoadedConfig() != null) {
         ILoadedConfig loaded = registeredConfig.getLoadedConfig();
         CommentedFileConfig file = CommentedFileConfig.of(registeredConfig.getFullPath());

         boolean var2;
         try {
            file.load();
            if (!COMMON_SPEC.isCorrect(file)) {
               COMMON_SPEC.correct(file);
            }

            loaded.config().set("doorknocker", file.get("doorknocker"));
            COMMON_SPEC.afterReload();
            loaded.save();
            var2 = true;
         } catch (Throwable var5) {
            if (file != null) {
               try {
                  file.close();
               } catch (Throwable var4) {
                  var5.addSuppressed(var4);
               }
            }

            throw var5;
         }

         if (file != null) {
            file.close();
         }

         return var2;
      } else {
         return false;
      }
   }

   public static boolean isLoaded() {
      return COMMON_SPEC.isLoaded();
   }

   static {
      Pair<DoorKnockerConfig.Common, ModConfigSpec> specPair = new Builder().configure(DoorKnockerConfig.Common::new);
      COMMON_SPEC = (ModConfigSpec)specPair.getRight();
      COMMON = (DoorKnockerConfig.Common)specPair.getLeft();
   }

   public static class Common {
      public final IntValue dayMinTicks;
      public final IntValue dayMaxTicks;
      public final IntValue nightMinTicks;
      public final IntValue nightMaxTicks;
      public final IntValue dayMinDistance;
      public final IntValue dayMaxDistance;
      public final IntValue nightMinDistance;
      public final IntValue nightMaxDistance;
      public final DoubleValue openChance;
      public final BooleanValue requireDirectLineOfSight;
      public final BooleanValue enableDebugLogging;
      public final BooleanValue trapdoorsEnabled;
      public final BooleanValue trapdoorLineOfSight;
      public final DoubleValue trapdoorOpenChance;
      public final IntValue trapdoorDayMinTicks;
      public final IntValue trapdoorDayMaxTicks;
      public final IntValue trapdoorNightMinTicks;
      public final IntValue trapdoorNightMaxTicks;
      public final IntValue trapdoorDayMinDistance;
      public final IntValue trapdoorDayMaxDistance;
      public final IntValue trapdoorNightMinDistance;
      public final IntValue trapdoorNightMaxDistance;

      Common(Builder builder) {
         builder.comment("==========================================");
         builder.comment("Door Knocker Mod Configuration");
         builder.comment("==========================================");
         builder.push("doorknocker");
         builder.comment("========== TIMING SETTINGS ==========");
         builder.comment("20 ticks = 1 second, 1200 ticks = 1 minute");
         builder.push("timing");
         this.dayMinTicks = builder.comment("Minimum delay during DAY (ticks)").defineInRange("dayMinTicks", 24000, 20, 288000);
         this.dayMaxTicks = builder.comment("Maximum delay during DAY (ticks)").defineInRange("dayMaxTicks", 48000, 20, 288000);
         this.nightMinTicks = builder.comment("Minimum delay during NIGHT (ticks)").defineInRange("nightMinTicks", 12000, 20, 288000);
         this.nightMaxTicks = builder.comment("Maximum delay during NIGHT (ticks)").defineInRange("nightMaxTicks", 24000, 20, 288000);
         builder.pop();
         builder.comment("========== DISTANCE SETTINGS ==========");
         builder.push("distance");
         this.dayMinDistance = builder.comment("Minimum distance during DAY (blocks)").defineInRange("dayMinDistance", 0, 0, 128);
         this.dayMaxDistance = builder.comment("Maximum distance during DAY (blocks)").defineInRange("dayMaxDistance", 32, 1, 128);
         this.nightMinDistance = builder.comment("Minimum distance during NIGHT (blocks)").defineInRange("nightMinDistance", 0, 0, 128);
         this.nightMaxDistance = builder.comment("Maximum distance during NIGHT (blocks)").defineInRange("nightMaxDistance", 48, 1, 128);
         builder.pop();
         builder.comment("========== CHANCE SETTINGS ==========");
         builder.push("chance");
         this.openChance = builder.comment("Chance door will open (0.0-1.0). 26.1.2 port: default 0.0 (knock only); the original default was 0.1").defineInRange("openChance", 0.0, 0.0, 1.0);
         builder.pop();
         builder.comment("========== OTHER SETTINGS ==========");
         builder.push("misc");
         this.requireDirectLineOfSight = builder.comment("Require line of sight to door").define("requireDirectLineOfSight", false);
         this.enableDebugLogging = builder.comment("Enable debug logging").define("enableDebugLogging", false);
         builder.pop();
         builder.comment("Independent trapdoor events. Existing door sections remain unchanged.");
         builder.push("trapdoors");
         this.trapdoorsEnabled = builder.comment("26.1.2 port: default false (the original default was true)").define("enabled", false);
         this.trapdoorOpenChance = builder.comment("26.1.2 port: default 0.0 (the original default was 0.1)").defineInRange("openChance", 0.0, 0.0, 1.0);
         this.trapdoorDayMinTicks = builder.defineInRange("dayMinTicks", 24000, 20, 288000);
         this.trapdoorDayMaxTicks = builder.defineInRange("dayMaxTicks", 48000, 20, 288000);
         this.trapdoorNightMinTicks = builder.defineInRange("nightMinTicks", 12000, 20, 288000);
         this.trapdoorNightMaxTicks = builder.defineInRange("nightMaxTicks", 24000, 20, 288000);
         this.trapdoorDayMinDistance = builder.defineInRange("dayMinDistance", 0, 0, 128);
         this.trapdoorDayMaxDistance = builder.defineInRange("dayMaxDistance", 32, 1, 128);
         this.trapdoorNightMinDistance = builder.defineInRange("nightMinDistance", 0, 0, 128);
         this.trapdoorNightMaxDistance = builder.defineInRange("nightMaxDistance", 48, 1, 128);
         this.trapdoorLineOfSight = builder.define("requireDirectLineOfSight", false);
         builder.pop();
         builder.pop();
      }
   }
}
