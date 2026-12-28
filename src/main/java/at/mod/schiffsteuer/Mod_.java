package at.mod.schiffsteuer;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

@Mod(Mod_.ID)
public class Mod_ {
    public static final String ID = "schiffsteuer";
    static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(ID);
    static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(ID);
    static final DeferredRegister<BlockEntityType<?>> TYPES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, ID);

    static final DeferredBlock<ConsoleBlock> CONSOLE = BLOCKS.registerBlock("steuerpult", ConsoleBlock::new, props());
    static final DeferredBlock<EngineBlock> ENGINE = BLOCKS.registerBlock("triebwerk", EngineBlock::new, props());

    static final DeferredHolder<BlockEntityType<?>, BlockEntityType<ConsoleEntity>> CONSOLE_BE = TYPES.register("steuerpult",
            () -> BlockEntityType.Builder.of(ConsoleEntity::new, CONSOLE.get()).build(null));
    static final DeferredHolder<BlockEntityType<?>, BlockEntityType<EngineEntity>> ENGINE_BE = TYPES.register("triebwerk",
            () -> BlockEntityType.Builder.of(EngineEntity::new, ENGINE.get()).build(null));

    static BlockBehaviour.Properties props() {
        return BlockBehaviour.Properties.of().strength(2.0f).sound(SoundType.METAL);
    }

    public Mod_(IEventBus bus) {
        ITEMS.registerSimpleBlockItem(CONSOLE);
        ITEMS.registerSimpleBlockItem(ENGINE);
        BLOCKS.register(bus);
        ITEMS.register(bus);
        TYPES.register(bus);
        bus.addListener((RegisterPayloadHandlersEvent e) -> e.registrar("1")
                .playToServer(InputPayload.TYPE, InputPayload.CODEC, InputPayload::handle)
                .playToClient(StatePayload.TYPE, StatePayload.CODEC, StatePayload::handle));
        bus.addListener((BuildCreativeModeTabContentsEvent e) -> {
            if (e.getTabKey() == CreativeModeTabs.REDSTONE_BLOCKS) {
                e.accept(CONSOLE.get());
                e.accept(ENGINE.get());
            }
        });
    }
}
