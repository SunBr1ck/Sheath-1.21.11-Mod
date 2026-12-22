package sheathed;

import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;

/** Messages the client sends to the server. */
public final class Payloads {
	private Payloads() {
	}

	/** Draw/stow. type is a SheathType index, or -1 for "whichever makes sense". */
	public record Draw(int type) implements CustomPayload {
		public static final Id<Draw> ID = new Id<>(Sheathed.id("draw"));
		public static final PacketCodec<RegistryByteBuf, Draw> CODEC = PacketCodec.tuple(PacketCodecs.VAR_INT, Draw::type, Draw::new);

		@Override
		public Id<? extends CustomPayload> getId() {
			return ID;
		}
	}

	public record TakeOff(int type) implements CustomPayload {
		public static final Id<TakeOff> ID = new Id<>(Sheathed.id("take_off"));
		public static final PacketCodec<RegistryByteBuf, TakeOff> CODEC = PacketCodec.tuple(PacketCodecs.VAR_INT, TakeOff::type, TakeOff::new);

		@Override
		public Id<? extends CustomPayload> getId() {
			return ID;
		}
	}

	public record Place(int type, Placement placement) implements CustomPayload {
		public static final Id<Place> ID = new Id<>(Sheathed.id("place"));
		public static final PacketCodec<RegistryByteBuf, Place> CODEC = PacketCodec.tuple(
				PacketCodecs.VAR_INT, Place::type,
				PacketCodecs.codec(Placement.CODEC), Place::placement,
				Place::new);

		@Override
		public Id<? extends CustomPayload> getId() {
			return ID;
		}
	}

	/** Null for anything out of range. */
	public static SheathType typeAt(int index) {
		SheathType[] all = SheathType.values();
		return index >= 0 && index < all.length ? all[index] : null;
	}
}
