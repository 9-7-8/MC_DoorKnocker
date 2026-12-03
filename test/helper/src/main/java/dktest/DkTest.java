package dktest;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import java.lang.reflect.Method;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

/**
 * TEST-ONLY helper for the Door Knocker port. Never ships; lives only in the
 * throwaway instance. Door Knocker's search needs a real player in the player
 * list, so this drives its private trigger(player, pos) directly with a
 * FakePlayer standing beside a freshly placed oak door, looking away from it.
 *
 *   /dktest place          place a closed oak door at 0,-60,0 (flat world)
 *   /dktest fire <n>       call trigger n times (doors open 10 ticks later)
 *   /dktest check          print whether the door is open
 */
@Mod("dktest")
public final class DkTest {
    static final BlockPos DOOR = new BlockPos(0, -60, 0);

    public DkTest(IEventBus bus) {
        NeoForge.EVENT_BUS.addListener(DkTest::commands);
    }

    static void commands(RegisterCommandsEvent e) {
        e.getDispatcher().register(Commands.literal("dktest")
            .requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
            .then(Commands.literal("place").executes(c -> place(c.getSource())))
            .then(Commands.literal("check").executes(c -> check(c.getSource())))
            .then(Commands.literal("fire").then(Commands.argument("n", IntegerArgumentType.integer(1, 10000))
                .executes(c -> fire(c.getSource(), IntegerArgumentType.getInteger(c, "n"))))));
    }

    static int place(CommandSourceStack src) {
        ServerLevel level = src.getServer().overworld();
        level.setChunkForced(0, 0, true);
        BlockState lower = Blocks.OAK_DOOR.defaultBlockState();
        level.setBlock(DOOR, lower, 3);
        level.setBlock(DOOR.above(), lower.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER), 3);
        src.sendSuccess(() -> Component.literal("[dktest] placed " + level.getBlockState(DOOR)), false);
        return 1;
    }

    static int check(CommandSourceStack src) {
        BlockState s = src.getServer().overworld().getBlockState(DOOR);
        boolean isDoor = s.getBlock() instanceof DoorBlock;
        String open = isDoor ? String.valueOf(s.getValue(BlockStateProperties.OPEN)) : "n/a";
        src.sendSuccess(() -> Component.literal("[dktest] door=" + isDoor + " open=" + open), false);
        return 1;
    }

    static int fire(CommandSourceStack src, int n) {
        ServerLevel level = src.getServer().overworld();
        FakePlayer p = FakePlayerFactory.getMinecraft(level);
        // 3 blocks south of the door, facing south (yaw 0) = looking away from it.
        p.snapTo(DOOR.getX() + 0.5, DOOR.getY(), DOOR.getZ() + 3.5, 0.0F, 0.0F);
        try {
            Class<?> mgr = Class.forName("com.apelsinpro2009.doorknocker.DoorKnockerManager");
            Method trigger = mgr.getDeclaredMethod("trigger", ServerPlayer.class, BlockPos.class);
            trigger.setAccessible(true);
            for (int i = 0; i < n; i++) trigger.invoke(null, p, DOOR);
        } catch (ReflectiveOperationException ex) {
            src.sendFailure(Component.literal("[dktest] reflection failed: " + ex));
            return 0;
        }
        src.sendSuccess(() -> Component.literal("[dktest] fired " + n), false);
        return 1;
    }
}
