package pl.mediablocks;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.Vec3;

/** Zarządza sesjami odtwarzania po stronie klienta: kto gra, jak głośno, kiedy zwolnić zasoby. */
public final class ClientMedia {
    /** Maks. liczba jednocześnie odtwarzanych bloków (najbliższe wygrywają) - chroni FPS i łącze. */
    private static final int MAX_ACTIVE = 3;
    private static final double TV_RANGE = 32.0;
    private static final double RADIO_RANGE = 24.0;

    private static final Set<MediaBlockEntity> TRACKED = ConcurrentHashMap.newKeySet();
    private static final Map<MediaBlockEntity, WmSession> SESSIONS = new ConcurrentHashMap<>();
    private static Boolean watermediaPresent;
    private static boolean missingWarned;

    private ClientMedia() {
    }

    public static void track(MediaBlockEntity be) {
        TRACKED.add(be);
    }

    static WmSession session(MediaBlockEntity be) {
        return SESSIONS.get(be);
    }

    static void chat(Component message) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null) {
            mc.player.sendSystemMessage(message);
        }
    }

    private static boolean watermedia() {
        if (watermediaPresent == null) {
            watermediaPresent = FabricLoader.getInstance().isModLoaded("watermedia");
        }
        return watermediaPresent;
    }

    private static void closeAll() {
        for (WmSession s : SESSIONS.values()) {
            s.close();
        }
        SESSIONS.clear();
    }

    private record Candidate(MediaBlockEntity be, double distance, double range) {
    }

    public static void tick(Minecraft mc) {
        if (mc.level == null || mc.player == null) {
            closeAll();
            TRACKED.clear();
            return;
        }

        Vec3 playerPos = mc.player.position();
        List<Candidate> candidates = new ArrayList<>();
        Iterator<MediaBlockEntity> it = TRACKED.iterator();
        while (it.hasNext()) {
            MediaBlockEntity be = it.next();
            if (be.isRemoved() || be.getLevel() != mc.level) {
                it.remove();
                continue;
            }
            if (!be.isPlaying() || be.getYoutubeUrl().isEmpty()) {
                continue;
            }
            double range = be.isRadio() ? RADIO_RANGE : TV_RANGE;
            double dist = playerPos.distanceTo(Vec3.atCenterOf(be.getBlockPos()));
            if (dist <= range) {
                candidates.add(new Candidate(be, dist, range));
            }
        }

        if (!candidates.isEmpty() && !watermedia()) {
            if (!missingWarned) {
                missingWarned = true;
                chat(Component.translatable("mediablocks.error.nowatermedia"));
            }
            return;
        }

        candidates.sort(Comparator.comparingDouble(Candidate::distance));
        if (candidates.size() > MAX_ACTIVE) {
            candidates = new ArrayList<>(candidates.subList(0, MAX_ACTIVE));
        }

        Set<MediaBlockEntity> wanted = new HashSet<>();
        for (Candidate c : candidates) {
            wanted.add(c.be());
        }

        // zamknij sesje, które nie są już potrzebne (poza zasięgiem, wyłączone, zmieniony link)
        Iterator<Map.Entry<MediaBlockEntity, WmSession>> sit = SESSIONS.entrySet().iterator();
        while (sit.hasNext()) {
            Map.Entry<MediaBlockEntity, WmSession> e = sit.next();
            MediaBlockEntity be = e.getKey();
            WmSession s = e.getValue();
            if (!wanted.contains(be) || !s.url.equals(be.getYoutubeUrl())) {
                s.close();
                sit.remove();
            }
        }

        // utwórz / odśwież sesje
        for (Candidate c : candidates) {
            MediaBlockEntity be = c.be();
            WmSession s = SESSIONS.get(be);
            if (s == null) {
                s = new WmSession(be);
                SESSIONS.put(be, s);
            }
            double t = Math.max(0.0, 1.0 - c.distance() / c.range());
            int volume = (int) Math.round(100.0 * be.getVolume() * t * t);
            s.tick(volume);
        }
    }
}
