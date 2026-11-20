package khoa.animator.client.npc;

/** Duck interface added to HumanoidRenderState: carries the per-part pose of an animator NPC to the model. */
public interface NpcPoseHolder {
	/** [part][pos xyz, rot xyz (deg), scale xyz, opacity]; parts: 0 root, 1 body, 2 head, 3 armR, 4 armL, 5 legR, 6 legL. */
	float[][] khoaPose();

	void khoaPose(float[][] pose);
}
