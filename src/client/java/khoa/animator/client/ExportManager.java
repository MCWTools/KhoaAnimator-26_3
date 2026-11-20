package khoa.animator.client;

import com.mojang.blaze3d.platform.NativeImage;
import khoa.animator.client.core.Project;
import khoa.animator.client.npc.NpcManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.TreeMap;

/**
 * Renders the project in 3 passes (characters, grounds, sky). Frames are streamed straight into ffmpeg (raw RGBA over a pipe),
 * so no PNG files are written unless {@link #savePng} is on. Frames are produced tick by tick: one tick sets the scene to the
 * frame's time, the next tick captures what was rendered.
 */
public final class ExportManager {
	public static final int STEP_TICKS = 2; // one video frame per 2 game ticks -> 10 fps
	public static final int FPS = 20 / STEP_TICKS;
	/** Optional: also keep every frame as a PNG (heavy: thousands of files). Off by default. */
	public static volatile boolean savePng = false;

	private static final WorldLook.Pass[] PASSES = {WorldLook.Pass.CHARACTERS, WorldLook.Pass.GROUNDS, WorldLook.Pass.SKY};
	private static final String[] PASS_NAMES = {"characters", "grounds", "sky"};

	private static boolean running;
	private static boolean capturePhase;
	private static int passIdx;
	private static int frame, frames;
	private static Path dir;
	private static String status = "";
	private static double savedPlayhead;
	private static double fromTickStatic;
	private static Sink[] sinks;
	public static volatile String lastVideo = "";

	private ExportManager() {}

	public static boolean running() { return running; }

	public static String status() { return status; }

	public static void start(Minecraft mc, Project p, double fromTick, double toTick) {
		if (running || mc.level == null) return;
		String stamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd_HH-mm-ss"));
		dir = mc.gameDirectory.toPath().resolve("khoa-animator").resolve("exports").resolve(stamp + "_" + p.name);
		try {
			Files.createDirectories(dir);
			if (savePng) for (String n : PASS_NAMES) Files.createDirectories(dir.resolve("frames_" + n));
		} catch (IOException e) { status = "Cannot create folder: " + e.getMessage(); return; }
		frames = (int) Math.max(1, Math.ceil((toTick - fromTick) / STEP_TICKS));
		frame = 0;
		passIdx = 0;
		capturePhase = false;
		savedPlayhead = p.playhead;
		sinks = new Sink[PASSES.length];
		for (int i = 0; i < sinks.length; i++) sinks[i] = new Sink(dir.resolve(PASS_NAMES[i] + ".mp4"), dir.resolve("ffmpeg_" + PASS_NAMES[i] + ".log"));
		running = true;
		lastVideo = "";
		status = "Rendering characters 0/" + frames;
		fromTickStatic = fromTick;
		mc.setScreenAndShow(null);
		EditorCam.startFromPlayer(mc);
		AnimatorClient.LOGGER.info("[export] start {} frames x3 passes -> {}", frames, dir);
	}

	public static void tick(Minecraft mc) {
		if (!running) return;
		Project p = EditorScreen.PROJECT;
		if (mc.level == null) { finish(mc, p, false); return; }
		if (!capturePhase) {
			WorldLook.pass = PASSES[passIdx];
			p.playhead = fromTickStatic + (double) frame * STEP_TICKS;
			NpcManager.update(mc, p);
			WorldApply.update(mc, p);
			EditorScreen.applyCameraView(p, true);
			capturePhase = true;
			return;
		}
		capturePhase = false;
		final int n = frame++;
		final Sink sink = sinks[passIdx];
		final Path png = savePng ? dir.resolve("frames_" + PASS_NAMES[passIdx]).resolve(String.format("frame_%05d.png", n)) : null;
		Screenshot.takeScreenshot(mc.gameRenderer.mainRenderTarget(), (NativeImage img) -> {
			try {
				if (png != null) img.writeToFile(png);
				sink.accept(n, img);
			} catch (IOException e) {
				AnimatorClient.LOGGER.error("[export] frame {} failed", n, e);
				sink.failed = true;
			}
		});
		status = "Rendering " + PASS_NAMES[passIdx] + " " + frame + "/" + frames;
		if (frame >= frames) {
			if (passIdx < PASSES.length - 1) { passIdx++; frame = 0; }
			else finish(mc, p, true);
		}
	}

	private static void finish(Minecraft mc, Project p, boolean ok) {
		running = false;
		EditorCam.stop();
		p.playhead = savedPlayhead;
		NpcManager.clear();
		WorldApply.release();
		final Sink[] s = sinks;
		final Path d = dir;
		final int n = frames;
		if (!ok) {
			status = "Render aborted";
			Thread t = new Thread(() -> { for (Sink k : s) k.abort(); }, "khoa-animator-encode");
			t.setDaemon(true);
			t.start();
			return;
		}
		status = "Frames done, finishing videos...";
		Thread t = new Thread(() -> closeAll(s, d, n), "khoa-animator-encode");
		t.setDaemon(true);
		t.start();
	}

	private static void closeAll(Sink[] s, Path d, int n) {
		try {
			// frame callbacks may still be in flight: wait until every frame of every pass reached its sink
			for (int i = 0; i < 300; i++) {
				boolean all = true;
				for (Sink k : s) all &= k.written() >= n || k.failed;
				if (all) break;
				Thread.sleep(100);
			}
			StringBuilder done = new StringBuilder();
			for (int i = 0; i < s.length; i++) {
				int code = s[i].close();
				if (code != 0) { status = "ffmpeg failed on " + PASS_NAMES[i] + " (code " + code + "), see " + d.resolve("ffmpeg_" + PASS_NAMES[i] + ".log"); AnimatorClient.LOGGER.info("[export] {}", status); return; }
				done.append(PASS_NAMES[i]).append(".mp4 ");
			}
			status = "Saved " + done + "in " + d;
			lastVideo = d.resolve("characters.mp4").toString();
		} catch (Exception e) {
			status = "Export failed: " + e.getMessage();
		}
		AnimatorClient.LOGGER.info("[export] {}", status);
	}

	private static String ffmpegPath() {
		Path local = Minecraft.getInstance().gameDirectory.toPath().resolve("khoa-animator/tools/ffmpeg/ffmpeg.exe");
		return Files.exists(local) ? local.toString() : "ffmpeg";
	}

	/** One video: ffmpeg is started on the first frame (so the size is known) and fed raw RGBA frames in order. */
	private static final class Sink {
		final Path out, log;
		Process pr;
		OutputStream os;
		int next, count;
		volatile boolean failed;
		final TreeMap<Integer, byte[]> pending = new TreeMap<>();

		Sink(Path out, Path log) { this.out = out; this.log = log; }

		synchronized int written() { return next; }

		synchronized void accept(int n, NativeImage img) throws IOException {
			if (failed) return;
			if (pr == null) {
				pr = new ProcessBuilder(ffmpegPath(), "-y", "-f", "rawvideo", "-pix_fmt", "rgba", "-s", img.getWidth() + "x" + img.getHeight(),
					"-framerate", String.valueOf(FPS), "-i", "-",
					"-vf", "pad=ceil(iw/2)*2:ceil(ih/2)*2", "-c:v", "libx264", "-pix_fmt", "yuv420p", "-crf", "16", out.toString())
					.redirectErrorStream(true).redirectOutput(log.toFile()).start();
				os = pr.getOutputStream();
			}
			int[] px = img.getPixelsABGR(); // ABGR ints are R,G,B,A bytes in little endian
			ByteBuffer bb = ByteBuffer.allocate(px.length * 4).order(ByteOrder.LITTLE_ENDIAN);
			bb.asIntBuffer().put(px);
			byte[] bytes = bb.array();
			// opaque: the game's alpha channel is not meaningful for the colour passes
			for (int i = 3; i < bytes.length; i += 4) bytes[i] = (byte) 0xFF;
			pending.put(n, bytes);
			while (pending.containsKey(next)) {
				os.write(pending.remove(next));
				next++;
			}
		}

		synchronized int close() throws Exception {
			if (pr == null) return 1;
			os.close();
			return pr.waitFor();
		}

		synchronized void abort() {
			failed = true;
			if (pr != null) { try { os.close(); } catch (IOException ignored) { } pr.destroy(); }
		}
	}
}
