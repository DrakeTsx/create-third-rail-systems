package com.thirdrailsystems;

import java.util.List;

import org.jetbrains.annotations.Nullable;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Stromabnehmer (Schleifschuh), vorerst nur Deko.
 *
 * FACING zeigt "nach außen", also vom Drehgestell weg zur Stromschiene hin. Setzt man den Block an die Seite
 * eines Drehgestells, wird er automatisch richtig herum ausgerichtet.
 */
public class CurrentCollectorBlock extends HorizontalDirectionalBlock {

    private static final VoxelShape EAST = Block.box(0, 3, 3, 13, 15, 13);
    private static final VoxelShape SOUTH = Block.box(3, 3, 0, 13, 15, 13);
    private static final VoxelShape WEST = Block.box(3, 3, 3, 16, 15, 13);
    private static final VoxelShape NORTH = Block.box(3, 3, 3, 13, 15, 16);

    public CurrentCollectorBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(FACING, Direction.EAST));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction clicked = context.getClickedFace();
        // An die Seite eines Blocks (Drehgestell) gesetzt: nach außen zeigen. Sonst: zum Spieler hin.
        Direction facing = clicked.getAxis().isHorizontal() ? clicked
            : context.getHorizontalDirection().getOpposite();
        return defaultBlockState().setValue(FACING, facing);
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return switch (state.getValue(FACING)) {
            case SOUTH -> SOUTH;
            case WEST -> WEST;
            case NORTH -> NORTH;
            default -> EAST;
        };
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable BlockGetter level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("create_third_rail_systems.tooltip.collector.1").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("create_third_rail_systems.tooltip.collector.2").withStyle(ChatFormatting.GRAY));
    }
}
