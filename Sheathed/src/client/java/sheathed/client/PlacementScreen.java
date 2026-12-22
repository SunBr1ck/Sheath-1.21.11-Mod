package sheathed.client;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Function;

import org.joml.Quaternionf;
import org.joml.Vector3f;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.SliderWidget;
import net.minecraft.client.render.entity.state.EntityRenderState;
import net.minecraft.client.render.entity.state.LivingEntityRenderState;
import net.minecraft.text.Text;

import sheathed.Payloads;
import sheathed.Placement;
import sheathed.SheathData;
import sheathed.SheathType;

/** Pick a sheath on the left, position it on the right, watch it in the middle. */
public class PlacementScreen extends Screen {
	private static final int LEFT = 92;
	private static final int RIGHT = 124;
	private static final int ROW = 18;
	private static final int TOP = 18;

	private static SheathType selected = SheathType.SWORD;
	private static float spin = 150.0F;

	private final List<ValueSlider> sliders = new ArrayList<>();
	private final List<ButtonWidget> typeButtons = new ArrayList<>();
	private final List<ButtonWidget> editButtons = new ArrayList<>();
	private boolean dirty;
	private boolean spinning;
	private int ticks;

	public PlacementScreen() {
		super(Text.translatable("screen.sheathed.title"));
	}

	@Override
	protected void init() {
		sliders.clear();
		typeButtons.clear();
		editButtons.clear();

		SheathData data = SheathedClient.data(client);
		if (!data.worn().containsKey(selected) && !data.worn().isEmpty()) selected = data.worn().keySet().iterator().next();

		int y = TOP;

		for (SheathType type : SheathType.values()) {
			typeButtons.add(addDrawableChild(ButtonWidget.builder(Text.translatable("sheath.sheathed." + type.id), b -> select(type))
					.dimensions(4, y, LEFT, ROW - 2).build()));
			y += ROW;
		}

		y += 6;
		editButtons.add(button("flip", 4, y, LEFT, () -> edit(current().flipped())));
		editButtons.add(button("reset", 4, y + ROW, LEFT, () -> edit(selected.defaultPlacement)));
		editButtons.add(button("take_off", 4, y + ROW * 2, LEFT, () -> ClientPlayNetworking.send(new Payloads.TakeOff(selected.ordinal()))));

		int x = width - RIGHT - 4;
		int third = RIGHT / 3;
		y = TOP;

		for (Placement.Preset preset : Placement.Preset.values()) {
			int i = preset.ordinal();
			editButtons.add(button("preset." + preset.id, x + i % 3 * third, y + i / 3 * ROW, third - 1,
					() -> edit(preset.placement.withScale(current().scale()))));
		}

		y += ROW * 3 + 6;
		slider("side", x, y, -12, 12, 0.25F, Placement::x, (p, v) -> new Placement(p.part(), v, p.y(), p.z(), p.turn(), p.lean(), p.tilt(), p.scale()));
		slider("height", x, y + ROW, -24, 8, 0.25F, p -> -p.y(), (p, v) -> new Placement(p.part(), p.x(), -v, p.z(), p.turn(), p.lean(), p.tilt(), p.scale()));
		slider("depth", x, y + ROW * 2, -12, 12, 0.25F, Placement::z, (p, v) -> new Placement(p.part(), p.x(), p.y(), v, p.turn(), p.lean(), p.tilt(), p.scale()));
		slider("tilt", x, y + ROW * 3, -180, 180, 1, Placement::tilt, (p, v) -> new Placement(p.part(), p.x(), p.y(), p.z(), p.turn(), p.lean(), v, p.scale()));
		slider("turn", x, y + ROW * 4, -180, 180, 1, Placement::turn, (p, v) -> new Placement(p.part(), p.x(), p.y(), p.z(), v, p.lean(), p.tilt(), p.scale()));
		slider("lean", x, y + ROW * 5, -180, 180, 1, Placement::lean, (p, v) -> new Placement(p.part(), p.x(), p.y(), p.z(), p.turn(), v, p.tilt(), p.scale()));
		slider("size", x, y + ROW * 6, 0.5F, 2, 0.05F, Placement::scale, (p, v) -> new Placement(p.part(), p.x(), p.y(), p.z(), p.turn(), p.lean(), p.tilt(), v));
		refresh();
	}

	private ButtonWidget button(String key, int x, int y, int w, Runnable action) {
		return addDrawableChild(ButtonWidget.builder(Text.translatable("screen.sheathed." + key), b -> action.run())
				.dimensions(x, y, w, ROW - 2).build());
	}

	private void slider(String key, int x, int y, float min, float max, float step, Function<Placement, Float> get, Setter set) {
		sliders.add(addDrawableChild(new ValueSlider(key, x, y, min, max, step, get, set)));
	}

	private Placement current() {
		return SheathedClient.localPlacement(SheathedClient.data(client), selected);
	}

	private void select(SheathType type) {
		sendIfDirty();
		selected = type;
		refresh();
		sliders.forEach(ValueSlider::pull);
	}

	private void edit(Placement placement) {
		SheathedClient.preview(selected, placement.clamped());
		dirty = true;
		sliders.forEach(ValueSlider::pull);
	}

	private void sendIfDirty() {
		if (!dirty) return;
		dirty = false;
		ClientPlayNetworking.send(new Payloads.Place(selected.ordinal(), current()));
	}

	private void refresh() {
		SheathData data = SheathedClient.data(client);
		SheathType[] types = SheathType.values();
		boolean canEdit = data.worn().containsKey(selected);

		for (int i = 0; i < types.length; i++) {
			typeButtons.get(i).active = data.worn().containsKey(types[i]) && types[i] != selected;
		}

		editButtons.forEach(b -> b.active = canEdit);
		sliders.forEach(s -> s.active = canEdit);
	}

	@Override
	public void tick() {
		refresh();
		// While dragging, tell the server five times a second rather than every tick.
		if (++ticks % 4 == 0) sendIfDirty();
	}

	@Override
	public void close() {
		sendIfDirty();
		super.close();
	}

	@Override
	public boolean shouldPause() {
		return false;
	}

	private boolean inPreview(double x, double y) {
		return x > LEFT + 8 && x < width - RIGHT - 8 && y > TOP && y < height - 4;
	}

	@Override
	public boolean mouseClicked(Click click, boolean doubled) {
		if (super.mouseClicked(click, doubled)) return true;
		spinning = inPreview(click.x(), click.y());
		return spinning;
	}

	@Override
	public boolean mouseDragged(Click click, double offsetX, double offsetY) {
		if (spinning) {
			spin = (spin + (float) offsetX * 1.5F) % 360.0F;
			return true;
		}

		return super.mouseDragged(click, offsetX, offsetY);
	}

	@Override
	public boolean mouseReleased(Click click) {
		spinning = false;
		return super.mouseReleased(click);
	}

	@Override
	public void render(DrawContext context, int mouseX, int mouseY, float delta) {
		super.render(context, mouseX, mouseY, delta);
		int left = LEFT + 8;
		int right = width - RIGHT - 8;
		int middle = (left + right) / 2;
		context.drawCenteredTextWithShadow(textRenderer, title, width / 2, 5, 0xFFFFFFFF);
		context.fill(left, TOP, right, height - 4, 0x90000000);
		drawPlayer(context, left, TOP, right, height - 4);

		String hint = SheathedClient.data(client).worn().isEmpty() ? "screen.sheathed.none" : "screen.sheathed.drag";
		context.drawCenteredTextWithShadow(textRenderer, Text.translatable(hint), middle, height - 15, 0xFFAAAAAA);
	}

	private void drawPlayer(DrawContext context, int x1, int y1, int x2, int y2) {
		if (client.player == null || x2 <= x1) return;

		EntityRenderState state = client.getEntityRenderDispatcher().getAndUpdateRenderState(client.player, 1.0F);
		state.light = 0xF000F0;
		state.shadowPieces.clear();
		state.outlineColor = 0;

		if (state instanceof LivingEntityRenderState living) {
			living.bodyYaw = 180.0F + spin;
			living.relativeHeadYaw = 0.0F;
			living.pitch = 0.0F;
			living.width /= living.baseScale;
			living.height /= living.baseScale;
			living.baseScale = 1.0F;
		}

		float size = Math.min((y2 - y1) / 2.7F, (x2 - x1) / 1.6F);
		context.addEntity(state, size, new Vector3f(0.0F, state.height / 2.0F, 0.0F),
				new Quaternionf().rotateZ((float) Math.PI), new Quaternionf(), x1, y1, x2, y2);
	}

	private interface Setter {
		Placement set(Placement placement, float value);
	}

	private class ValueSlider extends SliderWidget {
		private final String key;
		private final float min;
		private final float max;
		private final float step;
		private final Function<Placement, Float> get;
		private final Setter set;

		ValueSlider(String key, int x, int y, float min, float max, float step, Function<Placement, Float> get, Setter set) {
			super(x, y, RIGHT - 1, ROW - 2, Text.empty(), 0.0);
			this.key = key;
			this.min = min;
			this.max = max;
			this.step = step;
			this.get = get;
			this.set = set;
			pull();
		}

		/** Move the handle to match the current placement. */
		void pull() {
			value = Math.max(0.0, Math.min(1.0, (get.apply(current()) - min) / (max - min)));
			updateMessage();
		}

		private float real() {
			return Math.round((min + (float) value * (max - min)) / step) * step;
		}

		@Override
		protected void updateMessage() {
			// The parent constructor may call this before our own fields are set.
			if (key == null) return;
			String number = String.format(Locale.ROOT, step >= 1 ? "%.0f" : "%.2f", real());
			setMessage(Text.translatable("screen.sheathed." + key, number));
		}

		@Override
		protected void applyValue() {
			SheathedClient.preview(selected, set.set(current(), real()).clamped());
			dirty = true;
		}
	}
}
