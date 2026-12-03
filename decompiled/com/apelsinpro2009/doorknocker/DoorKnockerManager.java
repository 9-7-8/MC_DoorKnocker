package com.apelsinpro2009.doorknocker;

import com.mojang.brigadier.arguments.BoolArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.UUID;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoorHingeSide;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent.Post;

@EventBusSubscriber(modid = "door_knocker")
public final class DoorKnockerManager {
   private static final Random RANDOM = new Random();
   private static final Map<UUID, Integer> TIMERS = new HashMap<>();
   private static final Map<UUID, Integer> TRAP_TIMERS = new HashMap<>();
   private static final ArrayDeque<DoorKnockerManager.DoorSearch> SEARCHES = new ArrayDeque<>();
   private static final List<DoorKnockerManager.PendingOpen> OPENINGS = new ArrayList<>();
   private static final int SEARCH_BUDGET = 4096;
   private static boolean enabled = true;
   private static MinecraftServer activeServer;

   @SubscribeEvent
   public static void onStarted(ServerStartedEvent event) {
      clear();
      activeServer = event.getServer();
      enabled = true;
   }

   @SubscribeEvent
   public static void onStopped(ServerStoppedEvent event) {
      clear();
      activeServer = null;
   }

   private static void clear() {
      TIMERS.clear();
      TRAP_TIMERS.clear();
      SEARCHES.clear();
      OPENINGS.clear();
   }

   private static boolean night(ServerPlayer player) {
      long time = Math.floorMod(player.level().getOverworldClockTime(), 24000L);
      return time >= 13000L && time <= 23000L;
   }

   private static TargetSettings settings(ServerPlayer player, boolean trapdoors) {
      DoorKnockerConfig.Common c = DoorKnockerConfig.COMMON;
      boolean night = night(player);
      return trapdoors
         ? new TargetSettings(
            (Boolean)c.trapdoorsEnabled.get(),
            night ? (Integer)c.trapdoorNightMinTicks.get() : (Integer)c.trapdoorDayMinTicks.get(),
            night ? (Integer)c.trapdoorNightMaxTicks.get() : (Integer)c.trapdoorDayMaxTicks.get(),
            night ? (Integer)c.trapdoorNightMinDistance.get() : (Integer)c.trapdoorDayMinDistance.get(),
            night ? (Integer)c.trapdoorNightMaxDistance.get() : (Integer)c.trapdoorDayMaxDistance.get(),
            (Double)c.trapdoorOpenChance.get(),
            (Boolean)c.trapdoorLineOfSight.get()
         )
         : new TargetSettings(
            true,
            night ? (Integer)c.nightMinTicks.get() : (Integer)c.dayMinTicks.get(),
            night ? (Integer)c.nightMaxTicks.get() : (Integer)c.dayMaxTicks.get(),
            night ? (Integer)c.nightMinDistance.get() : (Integer)c.dayMinDistance.get(),
            night ? (Integer)c.nightMaxDistance.get() : (Integer)c.dayMaxDistance.get(),
            (Double)c.openChance.get(),
            (Boolean)c.requireDirectLineOfSight.get()
         );
   }

   private static void advanceTimer(ServerPlayer player, Map<UUID, Integer> timers, boolean trapdoors) {
      TargetSettings settings = settings(player, trapdoors);
      if (!settings.enabled()) {
         timers.remove(player.getUUID());
      } else {
         UUID id = player.getUUID();
         int remaining = timers.computeIfAbsent(id, ignored -> settings.nextDelay(RANDOM)) - 1;
         if (remaining <= 0) {
            requestSearch(player, false, trapdoors);
            remaining = settings.nextDelay(RANDOM);
         }

         timers.put(id, remaining);
      }
   }

   @SubscribeEvent
   public static void tick(Post event) {
      if (activeServer != null && enabled && DoorKnockerConfig.isLoaded()) {
         Set<UUID> online = new HashSet<>();

         for (ServerPlayer player : activeServer.getPlayerList().getPlayers()) {
            if (!player.isSpectator() && player.isAlive()) {
               UUID id = player.getUUID();
               online.add(id);
               advanceTimer(player, TIMERS, false);
               advanceTimer(player, TRAP_TIMERS, true);
            }
         }

         TIMERS.keySet().retainAll(online);
         TRAP_TIMERS.keySet().retainAll(online);
         int budget = 4096;

         while (budget > 0 && !SEARCHES.isEmpty()) {
            DoorKnockerManager.DoorSearch search = SEARCHES.removeFirst();
            if (search.valid()) {
               int used = search.step(Math.min(256, budget));
               budget -= used;
               if (search.finished) {
                  search.complete();
               } else {
                  SEARCHES.addLast(search);
               }
            }
         }

         Iterator<DoorKnockerManager.PendingOpen> iterator = OPENINGS.iterator();

         while (iterator.hasNext()) {
            DoorKnockerManager.PendingOpen pending = iterator.next();
            if (--pending.ticks <= 0) {
               pending.apply();
               iterator.remove();
            }
         }
      }
   }

   private static boolean requestSearch(ServerPlayer player, boolean manual, boolean trapdoors) {
      if (!settings(player, trapdoors).enabled()) {
         return false;
      } else if (SEARCHES.stream().anyMatch(s -> s.player.getUUID().equals(player.getUUID()) && s.trapdoors == trapdoors)) {
         return false;
      } else {
         SEARCHES.addLast(new DoorKnockerManager.DoorSearch(player, manual, trapdoors));
         return true;
      }
   }

   private static int manualTest(CommandSourceStack source, Boolean trapdoors) throws CommandSyntaxException {
      if (!enabled) {
         source.sendFailure(Component.literal("Door Knocker is disabled."));
         return 0;
      } else {
         ServerPlayer player = source.getPlayerOrException();
         boolean queued = false;
         if (trapdoors == null || !trapdoors) {
            queued |= requestSearch(player, true, false);
         }

         if (trapdoors == null || trapdoors) {
            queued |= requestSearch(player, true, true);
         }

         boolean accepted = queued;
         source.sendSuccess(
            () -> Component.literal(
               accepted ? "Search queued. Doors and trapdoors have independent settings." : "Target is disabled or a matching search is already running."
            ),
            false
         );
         return queued ? 1 : 0;
      }
   }

   @SubscribeEvent
   public static void commands(RegisterCommandsEvent event) {
      event.getDispatcher()
         .register(
            (LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal(
                              "doorknocker"
                           )
                           .requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS)))
                        .then(
                           ((LiteralArgumentBuilder)Commands.literal("toggle").executes(ctx -> toggle((CommandSourceStack)ctx.getSource(), !enabled)))
                              .then(
                                 Commands.argument("active", BoolArgumentType.bool())
                                    .executes(ctx -> toggle((CommandSourceStack)ctx.getSource(), BoolArgumentType.getBool(ctx, "active")))
                              )
                        ))
                     .then(
                        ((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("test")
                                 .executes(ctx -> manualTest((CommandSourceStack)ctx.getSource(), null)))
                              .then(Commands.literal("doors").executes(ctx -> manualTest((CommandSourceStack)ctx.getSource(), false))))
                           .then(Commands.literal("trapdoors").executes(ctx -> manualTest((CommandSourceStack)ctx.getSource(), true)))
                     ))
                  .then(Commands.literal("reload").executes(ctx -> {
                     try {
                        if (!DoorKnockerConfig.reloadFromDisk()) {
                           ((CommandSourceStack)ctx.getSource()).sendFailure(Component.literal("Config is not loaded."));
                           return 0;
                        } else {
                           clear();
                           ((CommandSourceStack)ctx.getSource()).sendSuccess(() -> Component.literal("Door Knocker config reloaded; timers reset."), true);
                           return 1;
                        }
                     } catch (RuntimeException var2) {
                        DoorKnockerMod.LOGGER.error("Cannot reload Door Knocker config", var2);
                        ((CommandSourceStack)ctx.getSource()).sendFailure(Component.literal("Config reload failed. Check TOML syntax and server log."));
                        return 0;
                     }
                  })))
               .then(
                  Commands.literal("stats")
                     .executes(
                        ctx -> {
                           DoorKnockerConfig.Common c = DoorKnockerConfig.COMMON;
                           String timer = ((CommandSourceStack)ctx.getSource()).getEntity() instanceof ServerPlayer p
                              ? TIMERS.getOrDefault(p.getUUID(), 0) / 20 + "s"
                              : "per player";
                           ((CommandSourceStack)ctx.getSource())
                              .sendSuccess(
                                 () -> Component.literal(
                                    "Door Knocker: "
                                       + (enabled ? "enabled" : "disabled")
                                       + " | Day: "
                                       + (Integer)c.dayMinTicks.get() / 20
                                       + "-"
                                       + (Integer)c.dayMaxTicks.get() / 20
                                       + "s | Night: "
                                       + (Integer)c.nightMinTicks.get() / 20
                                       + "-"
                                       + (Integer)c.nightMaxTicks.get() / 20
                                       + "s | Open: "
                                       + Math.round((Double)c.openChance.get() * 100.0)
                                       + "% | Timer: "
                                       + timer
                                       + " | Searches: "
                                       + SEARCHES.size()
                                 ),
                                 false
                              );
                           String trapTimer;
                           String var8 = trapTimer = ((CommandSourceStack)ctx.getSource()).getEntity() instanceof ServerPlayer px
                              ? TRAP_TIMERS.getOrDefault(px.getUUID(), 0) / 20 + "s"
                              : "per player";
                           ((CommandSourceStack)ctx.getSource())
                              .sendSuccess(
                                 () -> Component.literal(
                                    "Trapdoors: "
                                       + (c.trapdoorsEnabled.get() ? "enabled" : "disabled")
                                       + " | Day: "
                                       + (Integer)c.trapdoorDayMinTicks.get() / 20
                                       + "-"
                                       + (Integer)c.trapdoorDayMaxTicks.get() / 20
                                       + "s | Night: "
                                       + (Integer)c.trapdoorNightMinTicks.get() / 20
                                       + "-"
                                       + (Integer)c.trapdoorNightMaxTicks.get() / 20
                                       + "s | Open: "
                                       + Math.round((Double)c.trapdoorOpenChance.get() * 100.0)
                                       + "% | Timer: "
                                       + trapTimer
                                 ),
                                 false
                              );
                           return 1;
                        }
                     )
               )
         );
   }

   private static int toggle(CommandSourceStack source, boolean value) {
      enabled = value;
      clear();
      source.sendSuccess(() -> Component.literal("Door Knocker " + (enabled ? "enabled" : "disabled") + "."), true);
      return 1;
   }

   static boolean targetBlock(ServerLevel level, BlockPos pos) {
      if (!level.isOutsideBuildHeight(pos) && level.hasChunkAt(pos)) {
         BlockState state = level.getBlockState(pos);
         if (!OpenableBlocks.isTarget(state)) {
            return false;
         } else if (state.getBlock() instanceof TrapDoorBlock) {
            return true;
         } else if (level.isOutsideBuildHeight(pos.above())) {
            return false;
         } else {
            BlockState upper = level.getBlockState(pos.above());
            return upper.is(state.getBlock()) && upper.getValue(DoorBlock.HALF) == DoubleBlockHalf.UPPER;
         }
      } else {
         return false;
      }
   }

   private static BlockPos connected(ServerLevel level, BlockPos pos) {
      BlockState state = level.getBlockState(pos);
      if (!(state.getBlock() instanceof DoorBlock)) {
         return null;
      } else {
         Direction facing = (Direction)state.getValue(DoorBlock.FACING);
         Direction side = state.getValue(DoorBlock.HINGE) == DoorHingeSide.LEFT ? facing.getClockWise() : facing.getCounterClockWise();
         BlockPos other = pos.relative(side);
         if (targetBlock(level, other) && level.getBlockState(other).getBlock() instanceof DoorBlock) {
            BlockState neighbor = level.getBlockState(other);
            return neighbor.is(state.getBlock())
                  && neighbor.getValue(DoorBlock.FACING) == facing
                  && neighbor.getValue(DoorBlock.HINGE) != state.getValue(DoorBlock.HINGE)
               ? other
               : null;
         } else {
            return null;
         }
      }
   }

   private static boolean visible(ServerPlayer player, BlockPos door) {
      Vec3 eye = player.getEyePosition();
      int halves = player.level().getBlockState(door).getBlock() instanceof DoorBlock ? 2 : 1;

      for (int y = 0; y < halves; y++) {
         BlockHitResult hit = player.level().clip(new ClipContext(eye, Vec3.atCenterOf(door.above(y)), Block.COLLIDER, Fluid.NONE, player));
         if (hit.getType() == Type.MISS || hit.getBlockPos().equals(door) || halves == 2 && hit.getBlockPos().equals(door.above())) {
            return true;
         }
      }

      return false;
   }

   private static boolean looking(ServerPlayer player, BlockPos pos) {
      Vec3 direction = Vec3.atCenterOf(pos).subtract(player.getEyePosition());
      return direction.lengthSqr() < 0.01 || player.getViewVector(1.0F).dot(direction.normalize()) > 0.65;
   }

   private static void trigger(ServerPlayer player, BlockPos pos) {
      ServerLevel level = player.level();
      if (targetBlock(level, pos)) {
         BlockPos other = connected(level, pos);
         boolean trapdoors = level.getBlockState(pos).getBlock() instanceof TrapDoorBlock;
         TargetSettings settings = settings(player, trapdoors);
         if (settings.enabled()) {
            boolean open = settings.canOpen(
               !OpenableBlocks.isOpen(level.getBlockState(pos)), looking(player, pos) || other != null && looking(player, other), RANDOM.nextDouble()
            );
            String soundName = SoundPalette.choose(open, trapdoors, RANDOM);
            float pitch = SoundPalette.pitch(RANDOM);
            SoundEvent sound = (SoundEvent)BuiltInRegistries.SOUND_EVENT.getValue(Identifier.fromNamespaceAndPath("door_knocker", soundName));
            Vec3 location = other == null ? Vec3.atCenterOf(pos) : Vec3.atCenterOf(pos).add(Vec3.atCenterOf(other)).scale(0.5);
            if (sound != null) {
               level.playSound(null, location.x, location.y, location.z, sound, SoundSource.BLOCKS, 1.0F, pitch);
            }

            if (open) {
               OPENINGS.add(new DoorKnockerManager.PendingOpen(level, pos, other));
            }

            if ((Boolean)DoorKnockerConfig.COMMON.enableDebugLogging.get()) {
               DoorKnockerMod.LOGGER.info("{} at {} in {}", new Object[]{soundName, pos, level.dimension()});
            }
         }
      }
   }

   private static final class DoorSearch {
      final ServerPlayer player;
      final ServerLevel level;
      final BlockPos origin;
      final boolean manual;
      final boolean trapdoors;
      final TargetSettings settings;
      final int min;
      final int max;
      int x;
      int y = -5;
      int z;
      int found;
      BlockPos selected;
      boolean finished;

      DoorSearch(ServerPlayer player, boolean manual, boolean trapdoors) {
         this.player = player;
         this.level = player.level();
         this.origin = player.blockPosition();
         this.manual = manual;
         this.trapdoors = trapdoors;
         this.settings = DoorKnockerManager.settings(player, trapdoors);
         this.min = this.settings.minDistance();
         this.max = this.settings.maxDistance();
         this.x = this.z = -this.max;
      }

      boolean valid() {
         return DoorKnockerManager.settings(this.player, this.trapdoors).enabled()
            && this.player.isAlive()
            && !this.player.isSpectator()
            && DoorKnockerManager.activeServer.getPlayerList().getPlayer(this.player.getUUID()) == this.player
            && this.player.level() == this.level
            && this.player.blockPosition().distSqr(this.origin) <= 64.0;
      }

      int step(int budget) {
         int used = 0;

         while (used < budget && !this.finished) {
            BlockPos pos = this.origin.offset(this.x, this.y, this.z);
            double distance = pos.distSqr(this.player.blockPosition());
            if (this.settings.containsDistanceSquared(distance)
               && DoorKnockerManager.targetBlock(this.level, pos)
               && this.level.getBlockState(pos).getBlock() instanceof TrapDoorBlock == this.trapdoors
               && (!this.settings.requireLineOfSight() || DoorKnockerManager.visible(this.player, pos))
               && DoorKnockerManager.RANDOM.nextInt(++this.found) == 0) {
               this.selected = pos.immutable();
            }

            used++;
            if (++this.y > 5) {
               this.y = -5;
               if (++this.z > this.max) {
                  this.z = -this.max;
                  if (++this.x > this.max) {
                     this.finished = true;
                  }
               }
            }
         }

         return used;
      }

      void complete() {
         double distance = this.selected == null ? -1.0 : this.selected.distSqr(this.player.blockPosition());
         if (this.selected != null
            && this.settings.containsDistanceSquared(distance)
            && DoorKnockerManager.targetBlock(this.level, this.selected)
            && this.level.getBlockState(this.selected).getBlock() instanceof TrapDoorBlock == this.trapdoors
            && (!this.settings.requireLineOfSight() || DoorKnockerManager.visible(this.player, this.selected))) {
            DoorKnockerManager.trigger(this.player, this.selected);
            if (this.manual) {
               this.player
                  .sendSystemMessage(
                     Component.literal("Door Knocker: " + (this.trapdoors ? "trapdoor" : "door") + " event at " + this.selected.toShortString())
                  );
            }
         } else if (this.manual) {
            this.player
               .sendSystemMessage(
                  Component.literal("Door Knocker: no eligible " + (this.trapdoors ? "trapdoor" : "door") + " found (vertical search: +/-5 blocks).")
               );
         }
      }
   }

   private static final class PendingOpen {
      final ServerLevel level;
      final BlockPos pos;
      final BlockPos other;
      final BlockState expected;
      final BlockState expectedOther;
      int ticks = 10;

      PendingOpen(ServerLevel level, BlockPos pos, BlockPos other) {
         this.level = level;
         this.pos = pos;
         this.other = other;
         this.expected = level.getBlockState(pos);
         this.expectedOther = other == null ? null : level.getBlockState(other);
      }

      void apply() {
         if (DoorKnockerManager.activeServer.getLevel(this.level.dimension()) == this.level && this.matches(this.pos, this.expected)) {
            if (!(this.expected.getBlock() instanceof TrapDoorBlock) || (Boolean)DoorKnockerConfig.COMMON.trapdoorsEnabled.get()) {
               this.open(this.pos);
               if (this.other != null && this.matches(this.other, this.expectedOther)) {
                  this.open(this.other);
               }
            }
         }
      }

      boolean matches(BlockPos p, BlockState state) {
         return DoorKnockerManager.targetBlock(this.level, p) && this.level.getBlockState(p).equals(state);
      }

      void open(BlockPos p) {
         BlockState state = this.level.getBlockState(p);
         if (state.getBlock() instanceof DoorBlock door) {
            if (!OpenableBlocks.isOpen(state)) {
               this.level.setBlock(p, OpenableBlocks.openState(state), 3);
               this.level.gameEvent(null, GameEvent.BLOCK_OPEN, p);
            }
         } else if (state.getBlock() instanceof TrapDoorBlock && !OpenableBlocks.isOpen(state)) {
            this.level.setBlock(p, OpenableBlocks.openState(state), 3);
            if ((Boolean)state.getValue(TrapDoorBlock.WATERLOGGED)) {
               this.level.scheduleTick(p, Fluids.WATER, Fluids.WATER.getTickDelay(this.level));
            }

            this.level.gameEvent(null, GameEvent.BLOCK_OPEN, p);
         }
      }
   }
}
