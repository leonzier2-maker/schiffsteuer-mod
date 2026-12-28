package at.mod.schiffsteuer;

import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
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

    static final DeferredBlock<ConsoleBlock> CONSOLE = BLOCKS.registerBlock("steuerpult", ConsoleBlock::new, props().noOcclusion());
    static final DeferredBlock<EngineBlock> ENGINE = BLOCKS.registerBlock("triebwerk", EngineBlock::new, props());

    static final DeferredBlock<HyperBlock> HYPER = BLOCKS.registerBlock("hyperantrieb", HyperBlock::new, props().noOcclusion());
    static final DeferredHolder<BlockEntityType<?>, BlockEntityType<HyperEntity>> HYPER_BE = TYPES.register("hyperantrieb",
            () -> BlockEntityType.Builder.of(HyperEntity::new, HYPER.get()).build(null));
    static final DeferredHolder<BlockEntityType<?>, BlockEntityType<ConsoleEntity>> CONSOLE_BE = TYPES.register("steuerpult",
            () -> BlockEntityType.Builder.of(ConsoleEntity::new, CONSOLE.get()).build(null));
    static final DeferredHolder<BlockEntityType<?>, BlockEntityType<EngineEntity>> ENGINE_BE = TYPES.register("triebwerk",
            () -> BlockEntityType.Builder.of(EngineEntity::new, ENGINE.get()).build(null));

    static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, ID);
    static final DeferredHolder<CreativeModeTab, CreativeModeTab> TAB = TABS.register("main", () -> CreativeModeTab.builder()
            .title(Component.literal("Schiffsteuer"))
            .icon(() -> new ItemStack(CONSOLE.get()))
            .displayItems((params, out) -> { out.accept(CONSOLE.get()); out.accept(HYPER.get()); })
            .build());

    static BlockBehaviour.Properties props() {
        return BlockBehaviour.Properties.of().strength(2.0f).sound(SoundType.METAL);
    }

    public Mod_(IEventBus bus) {
        ITEMS.registerSimpleBlockItem(CONSOLE);
        ITEMS.registerSimpleBlockItem(ENGINE);
        ITEMS.registerSimpleBlockItem(HYPER);
        BLOCKS.register(bus);
        ITEMS.register(bus);
        TYPES.register(bus);
        bus.addListener((RegisterPayloadHandlersEvent e) -> e.registrar("1")
                .playToServer(InputPayload.TYPE, InputPayload.CODEC, InputPayload::handle)
                .playToServer(JumpPayload.TYPE, JumpPayload.CODEC, JumpPayload::handle)
                .playToClient(StatePayload.TYPE, StatePayload.CODEC, StatePayload::handle));
        TABS.register(bus);
    }
}
