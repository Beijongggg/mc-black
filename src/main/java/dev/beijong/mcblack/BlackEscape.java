package dev.beijong.mcblack;

import java.util.function.BiFunction;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.CommandPermissionLevels;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;

import static net.minecraft.commands.Commands.literal;

public final class BlackEscape implements ModInitializer {
    private static Sortie current;

    public static Sortie current() { return current; }

    @Override
    public void onInitialize() {
        DeckSync.register();
        CommandRegistrationCallback.EVENT.register((dispatcher, context, environment) -> {
            var root = literal("black");
            root.then(literal("start")
                .requires(Commands.hasPermission(CommandPermissionLevels.LEVEL_GAMEMASTERS))
                .executes(ctx -> start(ctx.getSource(), Helipad.Start.STANDARD))
                .then(literal("empty").executes(ctx -> start(ctx.getSource(), Helipad.Start.EMPTY))));
            register(root, "assemble", Sortie::assemble);
            register(root, "disassemble", Sortie::disassemble);
            register(root, "pilot", (s, p) -> s.board(p, Flight.Role.PILOT));
            register(root, "copilot", (s, p) -> s.board(p, Flight.Role.COPILOT));
            register(root, "board", (s, p) -> s.board(p, Flight.Role.CABIN));
            register(root, "leave", Sortie::leave);
            register(root, "ladder", (s, p) -> s.rescue.handle(p, true));
            register(root, "haul", (s, p) -> s.rescue.handle(p, false));
            register(root, "lamp", Sortie::lamp);
            register(root, "fuel", Fuel::feed);
            register(root, "place", (s, p) -> s.deck.place(p));
            register(root, "cut", (s, p) -> s.deck.cut(p));
            register(root, "use", (s, p) -> s.deck.use(p));
            register(root, "status", (s, p) -> s.status());
            dispatcher.register(root);
        });
        UseBlockCallback.EVENT.register((player, level, hand, hit) -> {
            var pos = hit.getBlockPos();
            var stack = player.getItemInHand(hand);
            if (level.dimension() == Level.NETHER && !player.isSpectator()
                    && stack.is(Items.ENDER_PEARL) && EndGate.socket(pos)) {
                var state = level.getBlockState(pos);
                if (state.is(Blocks.CONCRETE.black()) || state.is(Blocks.SEA_LANTERN)) {
                    // Claim the click on both sides so ordinary use-in-air cannot throw the pearl.
                    if (level.isClientSide()) return InteractionResult.SUCCESS;
                    if (current != null && player instanceof ServerPlayer p && level == current.level) {
                        p.sendSystemMessage(Component.literal(current.gates.offer(current, p, pos, stack)));
                        return InteractionResult.SUCCESS_SERVER;
                    }
                }
            }
            if (current != null && player instanceof ServerPlayer p && hand == InteractionHand.MAIN_HAND
                    && p.getMainHandItem().isEmpty() && current.isController(p, hit.getBlockPos())) {
                p.sendSystemMessage(Component.literal(current.assemble(p)));
                return InteractionResult.SUCCESS_SERVER;
            }
            return InteractionResult.PASS;
        });
        ServerPlayerEvents.AFTER_RESPAWN.register((old, player, alive) -> {
            if (current != null && !alive) current.rejoin(player);
        });
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
            if (current != null) current.welcome(handler.getPlayer());
        });
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
            if (current != null) current.remove(handler.getPlayer().getUUID());
        });
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            if (current != null) current.tick();
        });
        ServerLifecycleEvents.SERVER_STOPPING.register(server -> {
            if (current != null) current.close();
            current = null;
        });
    }

    public static void placed(ServerPlayer player, BlockPos pos) {
        if (current != null) current.placed(player, pos);
    }

    private static int start(CommandSourceStack source, Helipad.Start mode) {
        if (current != null) {
            source.sendFailure(Component.literal("本局已开，无法重复开局。"));
            return 0;
        }
        var level = source.getServer().overworld();
        if (!Helipad.clear(level)) {
            source.sendFailure(Component.literal("停机坪空域已有方块，请在新的空旷世界开局。"));
            return 0;
        }
        current = new Sortie(level, mode);
        source.getServer().getPlayerList().getPlayers().forEach(current::welcome);
        return 1;
    }

    private static void register(
        com.mojang.brigadier.builder.LiteralArgumentBuilder<CommandSourceStack> root,
        String name, BiFunction<Sortie, ServerPlayer, String> command
    ) {
        root.then(literal(name).executes(ctx -> {
            var player = ctx.getSource().getPlayerOrException();
            if (current == null) {
                player.sendSystemMessage(Component.literal("请由管理员在专用新世界执行 /black start。"));
                return 0;
            }
            player.sendSystemMessage(Component.literal(command.apply(current, player)));
            return 1;
        }));
    }
}
