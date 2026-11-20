package khoa.animator;

import net.fabricmc.api.ModInitializer;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class Animator implements ModInitializer {
	public static final String MOD_ID = "khoa_animator";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);
	public static final ResourceKey<Item> WAND_KEY = ResourceKey.create(Registries.ITEM, id("wand"));
	public static Item WAND;
	/** Set by the client entrypoint; called when the wand is used (client side only). */
	public static volatile Runnable onWandUse = () -> {};

	public static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}

	@Override
	public void onInitialize() {
		WAND = Registry.register(BuiltInRegistries.ITEM, WAND_KEY,
			new WandItem(new Item.Properties().setId(WAND_KEY).stacksTo(1)));
	}
}
