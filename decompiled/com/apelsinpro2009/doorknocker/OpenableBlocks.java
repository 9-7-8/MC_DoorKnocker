package com.apelsinpro2009.doorknocker;

import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;

final class OpenableBlocks {
   private OpenableBlocks() {
   }

   static boolean isTarget(BlockState state) {
      return state.getBlock() instanceof TrapDoorBlock || state.getBlock() instanceof DoorBlock && state.getValue(DoorBlock.HALF) == DoubleBlockHalf.LOWER;
   }

   static boolean isOpen(BlockState state) {
      return (Boolean)state.getValue(BlockStateProperties.OPEN);
   }

   static BlockState openState(BlockState state) {
      if (!isTarget(state)) {
         throw new IllegalArgumentException("Not a lower door or trapdoor");
      } else {
         return (BlockState)state.setValue(BlockStateProperties.OPEN, true);
      }
   }
}
