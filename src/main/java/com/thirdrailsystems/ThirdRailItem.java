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

    public ThirdRailItem(Properties properties) {
        super(properties);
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
    public static boolean consume(ServerPlayer player, int n) {
        if (player.getAbilities().instabuild || n <= 0)
            return true;
        Inventory inv = player.getInventory();
        if (inv.countItem(ModItems.THIRD_RAIL.get()) < n) {
            player.displayClientMessage(Component.translatable("create_third_rail_systems.msg.not_enough", n), true);
            return false;
        }
        int toRemove = n;
        for (int i = 0; i < inv.getContainerSize() && toRemove > 0; i++) {
            ItemStack stack = inv.getItem(i);
            if (!stack.is(ModItems.THIRD_RAIL.get()))
                continue;
            int take = Math.min(toRemove, stack.getCount());
            stack.shrink(take);
            toRemove -= take;
        }
        return true;
    }

    /** Gibt dem Spieler n ThirdRailSystems zurück (im Kreativmodus nichts). */
    public static void refund(ServerPlayer player, int n) {
        if (!player.getAbilities().instabuild && n > 0)
            player.getInventory().placeItemBackInInventory(new ItemStack(ModItems.THIRD_RAIL.get(), n));
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        for (int i = 1; i <= 5; i++)
            tooltip.add(Component.translatable("create_third_rail_systems.tooltip." + i).withStyle(ChatFormatting.GRAY));
    }
}
