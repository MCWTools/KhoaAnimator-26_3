package khoa.animator.client.npc;

import com.mojang.authlib.GameProfile;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.RemotePlayer;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.world.entity.player.PlayerModelType;
import net.minecraft.world.entity.player.PlayerSkin;

import java.util.UUID;

/** Client-only NPC: no physics, no gravity; its pose comes entirely from the timeline. */
public final class NpcEntity extends RemotePlayer {
	public static final String[] PARTS = {"Root", "Body", "Head", "Arm R", "Arm L", "Leg R", "Leg L"};
	public final float[][] pose = new float[7][10];
	public final String groupName;
	private final boolean slim;
	private final PlayerSkin skin;

	public NpcEntity(ClientLevel level, String groupName, boolean slim) {
		super(level, new GameProfile(pickUuid(slim), groupName));
		this.groupName = groupName;
		this.slim = slim;
		this.skin = DefaultPlayerSkin.get(this.getUUID());
		this.noPhysics = true;
		this.setNoGravity(true);
		this.getEntityData().set(DATA_PLAYER_MODE_CUSTOMISATION, (byte) 0x7F);
	}

	public boolean slim() { return slim; }

	/** Nametags are not part of the rendered scene. */
	@Override public boolean shouldShowName() { return false; }
	@Override public boolean isCustomNameVisible() { return false; }

	private static UUID pickUuid(boolean slim) {
		java.util.Random r = new java.util.Random(7);
		for (int i = 0; i < 1000; i++) {
			UUID u = new UUID(r.nextLong(), r.nextLong());
			if ((DefaultPlayerSkin.get(u).model() == PlayerModelType.SLIM) == slim) return u;
		}
		return UUID.randomUUID();
	}

	@Override public PlayerSkin getSkin() { return skin; }

	@Override public void tick() { this.tickCount++; }
}
