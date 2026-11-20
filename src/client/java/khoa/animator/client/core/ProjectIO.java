package khoa.animator.client.core;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

/** JSON (de)serialisation of a project. Holds only NPCs/camera/world and keyframes; carries a schema version. */
public final class ProjectIO {
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

	private ProjectIO() {}

	public static String toJson(Project p, boolean pretty) {
		JsonObject o = new JsonObject();
		o.addProperty("schema", Project.SCHEMA);
		o.addProperty("name", p.name);
		o.addProperty("length", p.length);
		JsonArray groups = new JsonArray();
		for (Project.Group g : p.groups) {
			JsonObject go = new JsonObject();
			go.addProperty("name", g.name);
			go.addProperty("kind", g.kind);
			go.addProperty("slim", g.slim);
			go.addProperty("expanded", g.expanded);
			JsonArray tracks = new JsonArray();
			for (Track t : g.tracks) {
				JsonObject to = new JsonObject();
				to.addProperty("name", t.name);
				to.addProperty("dims", t.dims);
				to.addProperty("muted", t.muted);
				to.addProperty("locked", t.locked);
				JsonArray keys = new JsonArray();
				for (Track.Key k : t.keys) {
					JsonObject ko = new JsonObject();
					ko.addProperty("t", k.t);
					ko.addProperty("e", k.ease.name());
					JsonArray v = new JsonArray();
					for (float f : k.v) v.add(f);
					ko.add("v", v);
					keys.add(ko);
				}
				to.add("keys", keys);
				tracks.add(to);
			}
			go.add("tracks", tracks);
			groups.add(go);
		}
		o.add("groups", groups);
		return pretty ? GSON.toJson(o) : o.toString();
	}

	/** Replaces the contents of {@code target} (keeps playhead/play state). Unknown future schemas are read best-effort. */
	public static void apply(Project target, String json) {
		JsonObject o = JsonParser.parseString(json).getAsJsonObject();
		target.name = o.has("name") ? o.get("name").getAsString() : "Untitled";
		target.length = o.has("length") ? o.get("length").getAsDouble() : 200;
		target.groups.clear();
		for (var ge : o.getAsJsonArray("groups")) {
			JsonObject go = ge.getAsJsonObject();
			Project.Group g = new Project.Group(go.get("name").getAsString(), go.get("kind").getAsString());
			g.slim = go.has("slim") && go.get("slim").getAsBoolean();
			g.expanded = go.has("expanded") && go.get("expanded").getAsBoolean();
			for (var te : go.getAsJsonArray("tracks")) {
				JsonObject to = te.getAsJsonObject();
				Track t = new Track(to.get("name").getAsString(), to.get("dims").getAsInt());
				t.muted = to.has("muted") && to.get("muted").getAsBoolean();
				t.locked = to.has("locked") && to.get("locked").getAsBoolean();
				for (var ke : to.getAsJsonArray("keys")) {
					JsonObject ko = ke.getAsJsonObject();
					JsonArray va = ko.getAsJsonArray("v");
					float[] v = new float[t.dims];
					for (int i = 0; i < v.length && i < va.size(); i++) v[i] = va.get(i).getAsFloat();
					Ease e;
					try { e = Ease.valueOf(ko.get("e").getAsString()); } catch (RuntimeException ex) { e = Ease.LINEAR; }
					t.keys.add(new Track.Key(ko.get("t").getAsDouble(), v, e));
				}
				t.sort();
				g.tracks.add(t);
			}
			target.groups.add(g);
		}
	}

	/** Atomic save: write a temp file next to the target, then replace it. */
	public static void save(Project p, Path file) throws IOException {
		Files.createDirectories(file.getParent());
		Path tmp = file.resolveSibling(file.getFileName() + ".tmp");
		Files.writeString(tmp, toJson(p, true), StandardCharsets.UTF_8);
		try {
			Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
		} catch (java.nio.file.AtomicMoveNotSupportedException e) {
			Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING);
		}
	}

	public static void load(Project target, Path file) throws IOException {
		apply(target, Files.readString(file, StandardCharsets.UTF_8));
	}
}
