package pl.mediablocks;

import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;

public class ModBlocks {
    public static final Block SMALL_TV = registerBlock("small_tv", new double[]{2.0, 0.0, 6.0, 14.0, 12.0, 10.0});
    public static final Block LARGE_TV = registerBlock("large_tv", new double[]{0.0, 0.0, 5.0, 16.0, 16.0, 10.0});
    public static final Block HUGE_TV = registerBlock("huge_tv", new double[]{0.0, 0.0, 13.0, 16.0, 16.0, 16.0});
    public static final Block RADIO = registerBlock("radio", new double[]{2.0, 0.0, 5.0, 14.0, 9.0, 11.0});

    private static Block registerBlock(String name, double[] box) {
        Identifier id = Identifier.fromNamespaceAndPath("mediablocks", name);
        ResourceKey<Block> key = ResourceKey.create(Registries.BLOCK, id);
        BlockBehaviour.Properties props = BlockBehaviour.Properties.of()
                .setId(key)
                .strength(1.5F)
                .noOcclusion()
                .lightLevel(state -> state.getValue(MediaBlock.ON) ? 6 : 0);
        Block block = new MediaBlock(props, box);
        return Registry.register(BuiltInRegistries.BLOCK, id, block);
    }

    private static void registerBlockItem(String name, Block block) {
        Identifier id = Identifier.fromNamespaceAndPath("mediablocks", name);
        ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, id);
        Item.Properties props = new Item.Properties().setId(key);
        BlockItem item = new BlockItem(block, props);
        Registry.register(BuiltInRegistries.ITEM, id, item);
    }

    public static void register() {
        registerBlockItem("small_tv", SMALL_TV);
        registerBlockItem("large_tv", LARGE_TV);
        registerBlockItem("huge_tv", HUGE_TV);
        registerBlockItem("radio", RADIO);
        CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.BUILDING_BLOCKS).register(entries -> {
            entries.accept(SMALL_TV);
            entries.accept(LARGE_TV);
            entries.accept(HUGE_TV);
            entries.accept(RADIO);
        });
    }
}
