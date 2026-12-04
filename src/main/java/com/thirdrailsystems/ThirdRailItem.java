package com.thirdrailsystems;

import java.util.List;

import org.jetbrains.annotations.Nullable;

import com.thirdrailsystems.client.ClientSelection;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;

/**
 * Das ThirdRailSystems-Item. Die eigentliche Bedienung (Klicks auf Gleise, Shift+Mausrad)
 * steckt in CommonEvents (Server) und client/ClientEvents (Spieler).
 */
public class ThirdRailItem extends Item {

    private final RailType type;

    public ThirdRailItem(Properties properties, RailType type) {
        super(properties);
        this.type = type;
    }

    public RailType type() {
        return type;
    }

    /** Bauart der Stromschiene, die der Spieler in der Hand hält (Haupthand zuerst), oder null. */
    @Nullable
    public static RailType heldType(Player player) {
        RailType main = RailType.of(player.getMainHandItem());
        return main != null ? main : RailType.of(player.getOffhandItem());
    }

    /** Shift+Rechtsklick in die Luft: Auswahl abbrechen. */
    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player.isShiftKeyDown()) {
            if (level.isClientSide)
                DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> ClientSelection::cancel);
            return InteractionResultHolder.success(stack);
        }
        return InteractionResultHolder.pass(stack);
    }

    /** Zieht dem Spieler n ThirdRailSystems ab (im Kreativmodus nichts). Gibt false zurück, wenn er zu wenige hat. */
    public static boolean consume(ServerPlayer player, RailType type, int n) {
        if (player.getAbilities().instabuild || n <= 0)
            return true;
        Inventory inv = player.getInventory();
        if (inv.countItem(type.item()) < n) {
            player.displayClientMessage(Component.translatable("create_third_rail_systems.msg.not_enough", n), true);
            return false;
        }
        int toRemove = n;
        for (int i = 0; i < inv.getContainerSize() && toRemove > 0; i++) {
            ItemStack stack = inv.getItem(i);
            if (!stack.is(type.item()))
                continue;
            int take = Math.min(toRemove, stack.getCount());
            stack.shrink(take);
            toRemove -= take;
        }
        return true;
    }

    /** Gibt dem Spieler n ThirdRailSystems zurück (im Kreativmodus nichts). */
    public static void refund(ServerPlayer player, RailType type, int n) {
        if (!player.getAbilities().instabuild && n > 0)
            player.getInventory().placeItemBackInInventory(new ItemStack(type.item(), n));
    }

    /** Gibt dem Spieler alles zurück, was in einem gespeicherten Byte liegt (perSide Items pro belegter Seite). */
    public static void refundAll(ServerPlayer player, byte state, int perSide) {
        for (byte side : ThirdRailPath.SIDES)
            if ((state & side) != 0)
                refund(player, ThirdRailPath.typeOf(state, side), perSide);
    }

    /** Lässt alles, was in einem gespeicherten Byte liegt, als Items an pos herausfallen. */
    public static void dropAll(net.minecraft.world.level.Level level, net.minecraft.core.BlockPos pos, byte state, int perSide) {
        for (byte side : ThirdRailPath.SIDES)
            if ((state & side) != 0)
                net.minecraft.world.level.block.Block.popResource(level, pos,
                    new ItemStack(ThirdRailPath.typeOf(state, side).item(), perSide));
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("create_third_rail_systems.tooltip.type." + type.name().toLowerCase())
            .withStyle(ChatFormatting.YELLOW));
        for (int i = 1; i <= 5; i++)
            tooltip.add(Component.translatable("create_third_rail_systems.tooltip." + i).withStyle(ChatFormatting.GRAY));
    }
}
