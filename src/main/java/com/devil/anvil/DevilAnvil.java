package com.devil.anvil;

import org.slf4j.Logger;

import com.mojang.logging.LogUtils;

import net.neoforged.neoforge.event.level.BlockEvent;
import net.minecraft.world.entity.item.ItemEntity;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.event.server.ServerStartingEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.village.VillagerTradesEvent;
import net.minecraft.world.entity.npc.villager.VillagerProfession;
import net.neoforged.neoforge.common.BasicItemListing;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.Optional;
import java.util.List;
import net.minecraft.world.entity.Entity;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.trading.ItemCost;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.npc.villager.VillagerTrades; // Add this!

import net.minecraft.server.level.ServerLevel;
import javax.annotation.Nullable;
import net.minecraft.core.registries.Registries;



// The value here should match an entry in the META-INF/neoforge.mods.toml file
@Mod(DevilAnvil.MODID)
public class DevilAnvil {
    // Define mod id in a common place for everything to reference
    public static final String MODID = "devil_anvil";
    // Directly reference a slf4j logger
    public static final Logger LOGGER = LogUtils.getLogger();
    // Create a Deferred Register to hold Blocks which will all be registered under the "devil_anvil" namespace
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(MODID);
    // Create a Deferred Register to hold Items which will all be registered under the "devil_anvil" namespace
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(MODID);
    // Create a Deferred Register to hold CreativeModeTabs which will all be registered under the "devil_anvil" namespace
    public static final DeferredRegister<CreativeModeTab> CREATIVE_MODE_TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, MODID);

    // Creates a new Block with the id "devil_anvil:example_block", combining the namespace and path
    public static final DeferredBlock<Block> EXAMPLE_BLOCK = BLOCKS.registerSimpleBlock("example_block", p -> p.mapColor(MapColor.STONE));
    // Creates a new BlockItem with the id "devil_anvil:example_block", combining the namespace and path
    public static final DeferredItem<BlockItem> EXAMPLE_BLOCK_ITEM = ITEMS.registerSimpleBlockItem("example_block", EXAMPLE_BLOCK);

    // Creates a new food item with the id "devil_anvil:example_id", nutrition 1 and saturation 2
    public static final DeferredItem<Item> EXAMPLE_ITEM = ITEMS.registerSimpleItem("example_item", p -> p.food(new FoodProperties.Builder()
            .alwaysEdible().nutrition(1).saturationModifier(2f).build()));

            // Our custom pickaxe. It only stacks to 1 and has durability, but no standard tool properties!
    public static final DeferredItem<Item> BEDROCK_PICKAXE = ITEMS.registerSimpleItem("bedrock_pickaxe", p -> p.stacksTo(1).durability(2000));

    // Creates a creative tab with the id "devil_anvil:example_tab" for the example item, that is placed after the combat tab
    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> EXAMPLE_TAB = CREATIVE_MODE_TABS.register("example_tab", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.devil_anvil")) //The language key for the title of your CreativeModeTab
            .withTabsBefore(CreativeModeTabs.COMBAT)
            .icon(() -> EXAMPLE_ITEM.get().getDefaultInstance())
            .displayItems((parameters, output) -> {
                output.accept(EXAMPLE_ITEM.get()); // Add the example item to the tab. For your own tabs, this method is preferred over the event
                output.accept(BEDROCK_PICKAXE.get());
            }).build());

    // The constructor for the mod class is the first code that is run when your mod is loaded.
    // FML will recognize some parameter types like IEventBus or ModContainer and pass them in automatically.
    public DevilAnvil(IEventBus modEventBus, ModContainer modContainer) {
        // Register the commonSetup method for modloading
        modEventBus.addListener(this::commonSetup);

        // Register the Deferred Register to the mod event bus so blocks get registered
        BLOCKS.register(modEventBus);
        // Register the Deferred Register to the mod event bus so items get registered
        ITEMS.register(modEventBus);
        // Register the Deferred Register to the mod event bus so tabs get registered
        CREATIVE_MODE_TABS.register(modEventBus);

        // Register ourselves for server and other game events we are interested in.
        // Note that this is necessary if and only if we want *this* class (DevilAnvil) to respond directly to events.
        // Do not add this line if there are no @SubscribeEvent-annotated functions in this class, like onServerStarting() below.
        NeoForge.EVENT_BUS.register(this);

        // ADD THIS LINE:
        NeoForge.EVENT_BUS.addListener(this::onVillagerTrades);

        // Register the item to a creative tab
        modEventBus.addListener(this::addCreative);

        // Register our mod's ModConfigSpec so that FML can create and load the config file for us
        modContainer.registerConfig(ModConfig.Type.COMMON, Config.SPEC);
    }

    public void onVillagerTrades(VillagerTradesEvent event) {
        // We use the updated VillagerProfession import here!
        if (event.getType() == VillagerProfession.FLETCHER) {
            
            var level1Trades = event.getTrades().get(1);
            level1Trades.clear();

            // Trade 1: Our Custom God Trade (Infinite uses!)
            level1Trades.add(new BasicItemListing(
                new ItemStack(Items.STICK, 32),   
                new ItemStack(Items.EMERALD, 5),  
                99999,                            // Changed from 16 to 99,999 (No cooldown!)
                2,                                
                0.05f                             
            ));

            // Trade 2: The standard Arrow trade (Also set to infinite uses just in case!)
            level1Trades.add(new BasicItemListing(
                new ItemStack(Items.EMERALD, 1),
                new ItemStack(Items.ARROW, 16),
                99999,                            // Changed from 16 to 99,999
                1,
                0.05f
            ));
        }

        // 2. THE 1.21.1 COMPLIANT LIBRARIAN CODE
        if (event.getType() == VillagerProfession.LIBRARIAN) {
            for (int levelNum = 1; levelNum <= 5; levelNum++) {
                var trades = event.getTrades().get(levelNum);
                
                trades.add(new VillagerTrades.ItemListing() {
                    @Nullable
                    @Override
                    public MerchantOffer getOffer(ServerLevel level, Entity entity, RandomSource random) {
                        // Use the 'level' parameter directly for registry access
                        var registry = level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT);
                        var enchantments = registry.listElements().toList();
                        
                        // Pick a random enchantment
                        Holder<Enchantment> randomEnchantment = enchantments.get(random.nextInt(enchantments.size()));
                        
                        // Check max level
                        int maxAllowed = randomEnchantment.value().definition().maxLevel();
                        int enchantLevel;
                        if (maxAllowed > 1) {
                            enchantLevel = random.nextInt(6, 11); // 6 to 10
                        } else {
                            enchantLevel = 1; // Mending, etc.
                        }
                        
                        // Create the book
                        ItemStack book = new ItemStack(Items.ENCHANTED_BOOK);
                        ItemEnchantments.Mutable mutableEnchants = new ItemEnchantments.Mutable(ItemEnchantments.EMPTY);
                        mutableEnchants.set(randomEnchantment, enchantLevel);
                        book.set(DataComponents.STORED_ENCHANTMENTS, mutableEnchants.toImmutable());

                        int emeraldCost = (enchantLevel > 1) ? 64 : (5 + random.nextInt(15));

                        // 1.21.1 MerchantOffer
                        return new MerchantOffer(
                            new ItemCost(Items.EMERALD, emeraldCost),
                            Optional.of(new ItemCost(Items.BOOK, 1)),
                            book,
                            12, 30, 0.05f
                        );
                    }
                });
            }
        }
    }

    private void commonSetup(FMLCommonSetupEvent event) {
        // Some common setup code
        LOGGER.info("HELLO FROM COMMON SETUP");

        if (Config.LOG_DIRT_BLOCK.getAsBoolean()) {
            LOGGER.info("DIRT BLOCK >> {}", BuiltInRegistries.BLOCK.getKey(Blocks.DIRT));
        }

        LOGGER.info("{}{}", Config.MAGIC_NUMBER_INTRODUCTION.get(), Config.MAGIC_NUMBER.getAsInt());

        Config.ITEM_STRINGS.get().forEach((item) -> LOGGER.info("ITEM >> {}", item));
    }

    // Add the example block item to the building blocks tab
    private void addCreative(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.BUILDING_BLOCKS) {
            event.accept(EXAMPLE_BLOCK_ITEM);
        }
    }

    // You can use SubscribeEvent and let the Event Bus discover methods to call
    @SubscribeEvent
    public void onServerStarting(ServerStartingEvent event) {
        // Do something when the server starts
        LOGGER.info("HELLO from server starting");
    }


    @SubscribeEvent
    public void onBlockBreak(BlockEvent.BreakEvent event) {
        // Check if the block is Bedrock and the player is holding our special pickaxe
        if (event.getState().is(Blocks.BEDROCK) && event.getPlayer().getMainHandItem().is(BEDROCK_PICKAXE.get())) {
            
            // We only want to spawn items on the Server side, not the Client side
            if (event.getLevel() instanceof ServerLevel serverLevel) {
                
                // Create the Bedrock item entity
                ItemEntity itemEntity = new ItemEntity(
                        serverLevel,
                        event.getPos().getX() + 0.5,
                        event.getPos().getY() + 0.5,
                        event.getPos().getZ() + 0.5,
                        new ItemStack(Blocks.BEDROCK)
                );
                
                // Drop it into the world
                serverLevel.addFreshEntity(itemEntity);
            }
        }
    }


}
