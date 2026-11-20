package khoa.animator.client.npc;

import khoa.animator.client.core.Project;
import khoa.animator.client.core.Track;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.entity.Entity;

import java.util.HashMap;
import java.util.Map;

/** Keeps one client-side entity per NPC group and drives it from the project at the playhead. */
public final class NpcManager {
	public static final float[] DEFAULT = {0, 0, 0, 0, 0, 0, 1, 1, 1, 1};
	private static int nextId = -3_000_000;
	private static final Map<String, NpcEntity> ENTITIES = new HashMap<>();
	private static ClientLevel level;
	private static final Map<String, Float> LAST_OPACITY = new HashMap<>();

	private NpcManager() {}

	public static void update(Minecraft mc, Project p) {
		if (mc.level == null) { ENTITIES.clear(); level = null; return; }
		if (level != mc.level) { ENTITIES.clear(); level = mc.level; }
		if (mc.player != null) mc.player.setInvisible(true); // the real player must not show in the scene
		for (Project.Group g : p.groups) {
			if (!g.isNpc()) continue;
			NpcEntity e = ENTITIES.get(g.name);
			if (e == null || e.isRemoved() || e.slim() != g.slim) {
				if (e != null) level.removeEntity(e.getId(), Entity.RemovalReason.DISCARDED);
				e = new NpcEntity(level, g.name, g.slim);
				e.setId(nextId--);
				level.addEntity(e);
				ENTITIES.put(g.name, e);
			}
			for (int i = 0; i < NpcEntity.PARTS.length; i++) {
				Track t = g.find(NpcEntity.PARTS[i]);
				float[] v = t == null ? null : t.eval(p.playhead);
				System.arraycopy(v == null ? DEFAULT : v, 0, e.pose[i], 0, 10);
			}
			float[] r = e.pose[0];
			e.snapTo(r[0], r[1], r[2], r[4], 0f);
			e.setYHeadRot(r[4]);
			e.yBodyRot = r[4];
			e.yBodyRotO = r[4];
			e.yHeadRotO = r[4];
			e.setYRot(r[4]);
			e.yRotO = r[4];
			for (int slot = 0; slot < Equipment.SLOTS.length; slot++) {
				Track et = g.find("Equip " + Equipment.SLOTS[slot]);
				float[] ev = et == null ? null : et.eval(p.playhead);
				int idx = ev == null ? 0 : Math.round(ev[0]);
				var want = Equipment.stack(slot, idx);
				if (!net.minecraft.world.item.ItemStack.matches(e.getItemBySlot(Equipment.ES[slot]), want)) e.setItemSlot(Equipment.ES[slot], want);
			}
			boolean gone = r[9] < 0.5f;
			e.setInvisible(gone || khoa.animator.client.WorldLook.hideNpcs());
			Track hurt = g.find("Hurt");
			float[] hv = hurt == null ? null : hurt.eval(p.playhead);
			e.hurtTime = hv != null && hv[0] > 0.5f ? 5 : 0;
			// "Die" smoke: puffs when the NPC vanishes (not part of the particle timeline)
			Float last = LAST_OPACITY.put(g.name, r[9]);
			if (last != null && last >= 0.5f && gone) {
				for (int i = 0; i < 25; i++) {
					level.addParticle(net.minecraft.core.particles.ParticleTypes.LARGE_SMOKE, e.getRandomX(1.0), e.getY() + 0.2 + e.getRandom().nextDouble() * 0.6, e.getRandomZ(1.0), 0, 0.02, 0);
				}
			}
		}
		ENTITIES.entrySet().removeIf(en -> {
			boolean keep = p.groups.stream().anyMatch(g -> g.isNpc() && g.name.equals(en.getKey()));
			if (!keep) level.removeEntity(en.getValue().getId(), Entity.RemovalReason.DISCARDED);
			return !keep;
		});
	}

	public static void clear() {
		var mcl = net.minecraft.client.Minecraft.getInstance();
		if (mcl.player != null) mcl.player.setInvisible(false);
		LAST_OPACITY.clear();
		if (level != null) for (NpcEntity e : ENTITIES.values()) level.removeEntity(e.getId(), Entity.RemovalReason.DISCARDED);
		ENTITIES.clear();
	}
}
