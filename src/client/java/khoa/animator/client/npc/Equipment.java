package khoa.animator.client.npc;

import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Equipment slots and the item catalogue the editor can put in them (index 0 = empty). */
public final class Equipment {
	public static final String[] SLOTS = {"Head", "Chest", "Legs", "Feet", "Main hand", "Off hand"};
	public static final EquipmentSlot[] ES = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET, EquipmentSlot.MAINHAND, EquipmentSlot.OFFHAND};

	private static final Item[] HEAD = {null, Items.LEATHER_HELMET, Items.CHAINMAIL_HELMET, Items.IRON_HELMET, Items.GOLDEN_HELMET, Items.DIAMOND_HELMET, Items.NETHERITE_HELMET, Items.TURTLE_HELMET, Items.CARVED_PUMPKIN};
	private static final Item[] CHEST = {null, Items.LEATHER_CHESTPLATE, Items.CHAINMAIL_CHESTPLATE, Items.IRON_CHESTPLATE, Items.GOLDEN_CHESTPLATE, Items.DIAMOND_CHESTPLATE, Items.NETHERITE_CHESTPLATE, Items.ELYTRA};
	private static final Item[] LEGS = {null, Items.LEATHER_LEGGINGS, Items.CHAINMAIL_LEGGINGS, Items.IRON_LEGGINGS, Items.GOLDEN_LEGGINGS, Items.DIAMOND_LEGGINGS, Items.NETHERITE_LEGGINGS};
	private static final Item[] FEET = {null, Items.LEATHER_BOOTS, Items.CHAINMAIL_BOOTS, Items.IRON_BOOTS, Items.GOLDEN_BOOTS, Items.DIAMOND_BOOTS, Items.NETHERITE_BOOTS};
	private static final Item[] HAND = {null, Items.WOODEN_SWORD, Items.STONE_SWORD, Items.IRON_SWORD, Items.GOLDEN_SWORD, Items.DIAMOND_SWORD, Items.NETHERITE_SWORD,
		Items.WOODEN_PICKAXE, Items.DIAMOND_PICKAXE, Items.DIAMOND_AXE, Items.BOW, Items.CROSSBOW, Items.TRIDENT, Items.SHIELD, Items.TORCH, Items.TOTEM_OF_UNDYING, Items.GOLDEN_APPLE, Items.APPLE, Items.DIAMOND, Items.STICK};

	private Equipment() {}

	public static Item[] catalogue(int slot) {
		return switch (slot) { case 0 -> HEAD; case 1 -> CHEST; case 2 -> LEGS; case 3 -> FEET; default -> HAND; };
	}

	public static ItemStack stack(int slot, int index) {
		Item[] c = catalogue(slot);
		if (index <= 0 || index >= c.length) return ItemStack.EMPTY;
		return new ItemStack(c[index]);
	}

	public static String name(int slot, int index) {
		Item[] c = catalogue(slot);
		if (index <= 0 || index >= c.length) return "(empty)";
		String s = net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(c[index]).getPath();
		return s.replace('_', ' ');
	}

	public static int count(int slot) { return catalogue(slot).length; }

	/** Body part row that owns the slot, so the change is visible as a key on that part. */
	public static String partOf(int slot) {
		return switch (slot) { case 0 -> "Head"; case 1 -> "Body"; case 2 -> "Leg R"; case 3 -> "Leg L"; case 4 -> "Arm R"; default -> "Arm L"; };
	}
}
