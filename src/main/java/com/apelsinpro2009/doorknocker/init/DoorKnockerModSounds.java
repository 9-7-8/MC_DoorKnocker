package com.apelsinpro2009.doorknocker.init;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public class DoorKnockerModSounds {
   public static final DeferredRegister<SoundEvent> REGISTRY = DeferredRegister.create(Registries.SOUND_EVENT, "door_knocker");
   public static final DeferredHolder<SoundEvent, SoundEvent> KNOCK1 = REGISTRY.register(
      "knock1", () -> SoundEvent.createVariableRangeEvent(Identifier.fromNamespaceAndPath("door_knocker", "knock1"))
   );
   public static final DeferredHolder<SoundEvent, SoundEvent> KNOCK2 = REGISTRY.register(
      "knock2", () -> SoundEvent.createVariableRangeEvent(Identifier.fromNamespaceAndPath("door_knocker", "knock2"))
   );
   public static final DeferredHolder<SoundEvent, SoundEvent> KNOCK3 = REGISTRY.register(
      "knock3", () -> SoundEvent.createVariableRangeEvent(Identifier.fromNamespaceAndPath("door_knocker", "knock3"))
   );
   public static final DeferredHolder<SoundEvent, SoundEvent> KNOCK4 = REGISTRY.register(
      "knock4", () -> SoundEvent.createVariableRangeEvent(Identifier.fromNamespaceAndPath("door_knocker", "knock4"))
   );
   public static final DeferredHolder<SoundEvent, SoundEvent> KNOCK5 = REGISTRY.register(
      "knock5", () -> SoundEvent.createVariableRangeEvent(Identifier.fromNamespaceAndPath("door_knocker", "knock5"))
   );
   public static final DeferredHolder<SoundEvent, SoundEvent> DOOR_OPEN1 = REGISTRY.register(
      "door_open1", () -> SoundEvent.createVariableRangeEvent(Identifier.fromNamespaceAndPath("door_knocker", "door_open1"))
   );
   public static final DeferredHolder<SoundEvent, SoundEvent> DOOR_OPEN2 = REGISTRY.register(
      "door_open2", () -> SoundEvent.createVariableRangeEvent(Identifier.fromNamespaceAndPath("door_knocker", "door_open2"))
   );
   public static final DeferredHolder<SoundEvent, SoundEvent> DOOR_OPEN3 = REGISTRY.register(
      "door_open3", () -> SoundEvent.createVariableRangeEvent(Identifier.fromNamespaceAndPath("door_knocker", "door_open3"))
   );
   public static final DeferredHolder<SoundEvent, SoundEvent> DOOR_OPEN4 = REGISTRY.register(
      "door_open4", () -> SoundEvent.createVariableRangeEvent(Identifier.fromNamespaceAndPath("door_knocker", "door_open4"))
   );
   public static final DeferredHolder<SoundEvent, SoundEvent> DOOR_OPEN5 = REGISTRY.register(
      "door_open5", () -> SoundEvent.createVariableRangeEvent(Identifier.fromNamespaceAndPath("door_knocker", "door_open5"))
   );
   public static final DeferredHolder<SoundEvent, SoundEvent> DOOR_OPEN6 = REGISTRY.register(
      "door_open6", () -> SoundEvent.createVariableRangeEvent(Identifier.fromNamespaceAndPath("door_knocker", "door_open6"))
   );
   public static final DeferredHolder<SoundEvent, SoundEvent> TRAPDOOR_OPEN1 = REGISTRY.register(
      "trapdoor_open1", () -> SoundEvent.createVariableRangeEvent(Identifier.fromNamespaceAndPath("door_knocker", "trapdoor_open1"))
   );
   public static final DeferredHolder<SoundEvent, SoundEvent> TRAPDOOR_OPEN2 = REGISTRY.register(
      "trapdoor_open2", () -> SoundEvent.createVariableRangeEvent(Identifier.fromNamespaceAndPath("door_knocker", "trapdoor_open2"))
   );
   public static final DeferredHolder<SoundEvent, SoundEvent> TRAPDOOR_OPEN3 = REGISTRY.register(
      "trapdoor_open3", () -> SoundEvent.createVariableRangeEvent(Identifier.fromNamespaceAndPath("door_knocker", "trapdoor_open3"))
   );
}
