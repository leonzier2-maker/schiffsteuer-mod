package at.mod.schiffsteuer;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record InputPayload(int keys, int throttle) implements CustomPacketPayload {
    static final int FORWARD = 1, BACK = 2, LEFT = 4, RIGHT = 8, UP = 16, DOWN = 32, EXIT = 64, HOVER = 128;
    static final Type<InputPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(Mod_.ID, "input"));
    static final StreamCodec<RegistryFriendlyByteBuf, InputPayload> CODEC =
            StreamCodec.composite(ByteBufCodecs.VAR_INT, InputPayload::keys,
                    ByteBufCodecs.VAR_INT, InputPayload::throttle, InputPayload::new);

    @Override
    public Type<InputPayload> type() {
        return TYPE;
    }

    static void handle(InputPayload msg, IPayloadContext ctx) {
        ctx.enqueueWork(() -> {
            ConsoleEntity console = ConsoleEntity.PILOTS.get(ctx.player().getUUID());
            if (console != null && console.getLevel() == ctx.player().level()) {
                if (msg.keys() == InputPayload.EXIT) console.stop();
                else {
                    if ((msg.keys() & InputPayload.HOVER) != 0) console.toggleHover();
                    console.input(msg.keys(), msg.throttle());
                }
            }
        });
    }
}
