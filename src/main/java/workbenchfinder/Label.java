package workbenchfinder;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.npc.villager.VillagerProfession;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.portal.TeleportTransition;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import org.jspecify.annotations.Nullable;
import workbenchfinder.mixin.DisplayInvoker;
import workbenchfinder.mixin.TextDisplayInvoker;

/**
 * A vanilla text display that follows a villager or floats over its workstation.
 * It is never saved, and removes itself once the link it shows is gone.
 */
public class Label extends Display.TextDisplay {
	/** Invisible mark in the synced text (its shift-click insertion), so clients with the mod can tell labels apart. */
	public static final String MARKER = "workbenchfinder:label";

	private record Number(Holder<VillagerProfession> profession, int value) {}

	// shortcut: kept in memory, so villagers may be renumbered after a restart; move to SavedData if that matters
	private static final Map<MinecraftServer, Map<UUID, Number>> NUMBERS = new WeakHashMap<>();

	private Villager villager;
	/** The workstation this floats over, or null if it follows the villager. */
	private final @Nullable BlockPos bench;

	private Label(Level level, Villager villager, @Nullable BlockPos bench) {
		// By name, because the class holding the constant was renamed in 26.2
		super(BuiltInRegistries.ENTITY_TYPE.getValue(Identifier.withDefaultNamespace("text_display")), level);
		this.villager = villager;
		this.bench = bench;
		DisplayInvoker display = (DisplayInvoker) this;
		display.workbenchfinder$setBillboardConstraints(BillboardConstraints.CENTER);
		display.workbenchfinder$setViewRange(0.5F); // 32 blocks
		display.workbenchfinder$setPosRotInterpolationDuration(3); // ticks, the same smoothing mobs get
		((TextDisplayInvoker) this).workbenchfinder$setFlags((byte) (FLAG_SEE_THROUGH | FLAG_USE_DEFAULT_BACKGROUND));
	}

	/** Creates or refreshes both labels of a villager that has a workstation. */
	public static void update(Villager villager, ServerLevel level) {
		GlobalPos site = workstation(villager);
		if (site == null) {
			return;
		}

		BlockPos pos = site.pos();
		// Golden-ratio steps keep the colours of neighbouring workstations far apart
		float hue = (float) Mth.positiveModulo(pos.hashCode() * 0.618034, 1.0);
		Component text = Component.empty()
			.append(villager.getVillagerData().profession().value().name())
			.append(" " + number(villager, level.getServer()) + "\n" + pos.toShortString())
			.withStyle(style -> style.withInsertion(MARKER))
			.withColor(Mth.hsvToRgb(hue, 0.5F, 1.0F));

		// Derived from the villager's own id, so a villager can never have two
		UUID headId = new UUID(villager.getUUID().getMostSignificantBits(), ~villager.getUUID().getLeastSignificantBits());
		if (level.getEntity(headId) instanceof Label head) {
			head.villager = villager;
			head.setText(text);
			head.follow();
		} else {
			Label head = new Label(level, villager, null);
			head.setUUID(headId);
			head.setText(text);
			head.follow();
			level.addFreshEntity(head);
		}

		ServerLevel benchLevel = level.getServer().getLevel(site.dimension());
		if (!benchLevel.isPositionEntityTicking(pos)) {
			return;
		}
		// Look for an existing label first: this villager may have been unloaded and loaded again since
		List<Label> found = benchLevel.getEntitiesOfClass(Label.class, new AABB(pos).expandTowards(0, 1, 0), label -> pos.equals(label.bench));
		Label above;
		if (found.isEmpty()) {
			above = new Label(benchLevel, villager, pos);
			above.setPos(pos.getX() + 0.5, pos.getY() + 1.25, pos.getZ() + 0.5);
			benchLevel.addFreshEntity(above);
		} else {
			above = found.getFirst();
			above.villager = villager;
		}
		above.setText(text);
	}

	/** The villager's number among those sharing its profession: the lowest one free when it was first labelled. */
	private static int number(Villager villager, MinecraftServer server) {
		Map<UUID, Number> numbers = NUMBERS.computeIfAbsent(server, s -> new HashMap<>());
		Holder<VillagerProfession> profession = villager.getVillagerData().profession();
		Number number = numbers.get(villager.getUUID());
		if (number == null || !number.profession.equals(profession)) {
			int value = 1;
			while (numbers.containsValue(new Number(profession, value))) {
				value++;
			}
			number = new Number(profession, value);
			numbers.put(villager.getUUID(), number);
		}
		return number.value;
	}

	/** The villager's claimed workstation, or null if it has none or the block is gone. */
	private static @Nullable GlobalPos workstation(Villager villager) {
		GlobalPos site = villager.getBrain().getMemory(MemoryModuleType.JOB_SITE).orElse(null);
		if (site == null) {
			return null;
		}
		ServerLevel level = ((ServerLevel) villager.level()).getServer().getLevel(site.dimension());
		if (level == null) {
			return null;
		}
		// Vanilla only forgets a broken workstation once the villager is near it, so check the block itself.
		// An unloaded one cannot have been broken, and looking it up would read from disk.
		boolean exists = !level.isLoaded(site.pos())
			|| level.getPoiManager().exists(site.pos(), villager.getVillagerData().profession().value().heldJobSite());
		return exists ? site : null;
	}

	private void setText(Component text) {
		((TextDisplayInvoker) this).workbenchfinder$setText(text);
	}

	// Riding the villager would be simpler, but clients hide the name tag of any mob that has a rider
	private void follow() {
		double gap = villager.hasCustomName() ? 0.6 : 0.3;
		setPos(villager.getX(), villager.getY() + villager.getBbHeight() + gap, villager.getZ());
	}

	@Override
	public void tick() {
		super.tick();
		// A villager that was merely unloaded still owns its workstation
		boolean villagerGone = villager.getRemovalReason() != null && villager.getRemovalReason().shouldDestroy();
		GlobalPos site = villagerGone ? null : workstation(villager);
		if (site == null) {
			NUMBERS.getOrDefault(level().getServer(), Map.of()).remove(villager.getUUID());
		}
		if (site == null || (bench == null ? villager.isRemoved() : !bench.equals(site.pos()))) {
			discard();
		} else if (bench == null) {
			follow();
		}
	}

	// Not shouldBeSaved(): entities that return false there are skipped when their chunk unloads, and leak
	@Override
	public boolean saveAsPassenger(ValueOutput output) {
		return false;
	}

	// Changing dimension would recreate this as a plain, permanent text display
	@Override
	public @Nullable Entity teleport(TeleportTransition transition) {
		if (transition.newLevel() != level()) {
			discard();
			return null;
		}
		return super.teleport(transition);
	}
}
