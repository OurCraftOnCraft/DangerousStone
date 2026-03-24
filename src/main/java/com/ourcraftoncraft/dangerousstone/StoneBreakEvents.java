package com.ourcraftoncraft.dangerousstone;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

@Mod.EventBusSubscriber(modid = DangerousStoneMod.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public class StoneBreakEvents {
    private static final Logger LOGGER = LogManager.getLogger();
    private static final TagKey<Block> TRIGGER_BLOCKS = TagKey.create(Registries.BLOCK, 
            ResourceLocation.fromNamespaceAndPath("dangerousstone", "trigger_blocks"));

    @SubscribeEvent
    public static void onBlockBreak(BlockEvent.BreakEvent event) {
        // Only process on server side
        if (!(event.getLevel() instanceof ServerLevel level)) {
            return;
        }

        // Only process player breaks
        if (!(event.getPlayer() instanceof Player)) {
            return;
        }
        Player player = (Player) event.getPlayer();

        // Check if broken block is in trigger_blocks tag
        BlockState brokenState = event.getState();
        if (!brokenState.is(TRIGGER_BLOCKS)) {
            return;
        }

        // Get the item used to break the block
        ItemStack tool = player.getMainHandItem();
        if (tool.isEmpty()) {
            tool = player.getOffhandItem();
        }

        LOGGER.info("DangerousStone: Block break detected at {} with tool {}", event.getPos(), tool.getItem());
        
        // Start crack propagation
        CrackPropagation.start(level, event.getPos(), tool, player);
    }
}


