package com.osr.jei.sources;

import com.osr.jei.map.MapMarkers;
import com.osr.jei.requirements.PlayerProgress;
import com.osr.jei.requirements.ProgressSnapshot;
import com.osr.jei.wiki.MapPins;
import net.runelite.api.Client;
import net.runelite.api.GameState;
import net.runelite.api.Player;
import net.runelite.api.WorldType;
import net.runelite.api.coords.WorldPoint;
import net.runelite.client.callback.ClientThread;
import net.runelite.client.eventbus.EventBus;
import net.runelite.client.events.PluginMessage;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginManager;

import javax.inject.Inject;
import javax.inject.Singleton;
import javax.swing.SwingUtilities;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/**
 * Highlight and path for one Closest click. The path message is posted only
 * from {@link #guide}, which the sidebar calls when the player clicks.
 * Arrival, an item switch, and Clear remove the hint arrow and post clear.
 */
@Singleton
public class ClosestGuide {

    public static final String TOOLTIP =
        "Nearest loaded place. This does not check stock, whether you can get there, or whether the item drops.";
    public static final String PATH_MISSING =
        "Shortest Path is not installed. The place is marked on the map.";
    public static final String PATH_DISABLED =
        "Shortest Path is not enabled. The place is marked on the map.";

    private final Client client;
    private final ClientThread clientThread;
    private final EventBus eventBus;
    private final PluginManager pluginManager;
    private final PlayerProgress progress;
    private final MapMarkers mapMarkers;

    private volatile boolean armed;
    private volatile WorldPoint target;
    private volatile Runnable onCleared;

    @Inject
    public ClosestGuide(
        Client client,
        ClientThread clientThread,
        EventBus eventBus,
        PluginManager pluginManager,
        PlayerProgress progress,
        MapMarkers mapMarkers
    ) {
        this.client = client;
        this.clientThread = clientThread;
        this.eventBus = eventBus;
        this.pluginManager = pluginManager;
        this.progress = progress;
        this.mapMarkers = mapMarkers;
    }

    public void onCleared(Runnable edtCallback) {
        this.onCleared = edtCallback;
    }

    /** Call on the client thread. */
    public PlayerFacts readFacts() {
        if (client == null || client.getGameState() != GameState.LOGGED_IN) {
            return PlayerFacts.loggedOut();
        }
        Player player = client.getLocalPlayer();
        if (player == null) {
            return PlayerFacts.loggedOut();
        }
        WorldPoint where = player.getWorldLocation();
        if (where == null) {
            return PlayerFacts.loggedOut();
        }
        boolean members = client.getWorldType() != null && client.getWorldType().contains(WorldType.MEMBERS);
        ProgressSnapshot snapshot = progress == null ? ProgressSnapshot.LOGGED_OUT : progress.snapshot();
        return new PlayerFacts(
            true,
            where.getX(),
            where.getY(),
            where.getPlane(),
            player.getCombatLevel(),
            members,
            snapshot.skills,
            snapshot.quests
        );
    }

    /**
     * Runs the chosen action for one click. Returns a note when Path falls
     * back to Highlight. Does not walk, click, or use a menu action.
     */
    public String guide(ClosestAction action, WorldPoint worldPoint, String label) {
        if (worldPoint == null) {
            return "";
        }
        ClosestAction chosen = action == null ? ClosestAction.HIGHLIGHT : action;
        boolean wantPath = chosen == ClosestAction.PATH || chosen == ClosestAction.BOTH;
        boolean wantMark = chosen == ClosestAction.HIGHLIGHT || chosen == ClosestAction.BOTH;
        String fallback = "";
        if (wantPath) {
            String installed = pathPlugin();
            if (installed != null) {
                wantPath = false;
                wantMark = true;
                fallback = installed;
            }
        }
        target = worldPoint;
        armed = true;
        if (wantPath) {
            postPath(worldPoint);
        }
        if (wantMark) {
            mark(worldPoint, label);
        }
        return fallback;
    }

    /** Client thread, once per game tick. Clears the mark when the player arrives. */
    public void onTick() {
        WorldPoint mark = target;
        if (!armed || mark == null || client == null || client.getLocalPlayer() == null) {
            return;
        }
        WorldPoint here = client.getLocalPlayer().getWorldLocation();
        if (here == null) {
            return;
        }
        if (ClosestPicker.arrived(here.getX(), here.getY(), here.getPlane(), mark.getX(), mark.getY(), mark.getPlane())) {
            clear();
        }
    }

    public void clear() {
        boolean was = armed;
        armed = false;
        target = null;
        Runnable wipe = () -> {
            if (client != null) {
                client.clearHintArrow();
            }
        };
        if (client != null && client.isClientThread()) {
            wipe.run();
        } else if (clientThread != null) {
            clientThread.invokeLater(wipe);
        }
        if (was) {
            postClear();
            Runnable job = onCleared;
            if (job != null) {
                if (SwingUtilities.isEventDispatchThread()) {
                    job.run();
                } else {
                    SwingUtilities.invokeLater(job);
                }
            }
        }
    }

    private void mark(WorldPoint worldPoint, String label) {
        String title = label == null || label.isEmpty() ? "Closest" : label;
        if (mapMarkers != null) {
            mapMarkers.showKnown(
                title,
                Collections.singletonList(new MapPins.Pin(worldPoint.getX(), worldPoint.getY(), worldPoint.getPlane())),
                status -> { }
            );
        }
        if (clientThread == null || client == null) {
            return;
        }
        WorldPoint point = worldPoint;
        clientThread.invokeLater(() -> {
            if (!armed || target != point || client == null) {
                return;
            }
            client.setHintArrow(point);
        });
    }

    private void postPath(WorldPoint worldPoint) {
        if (eventBus == null || worldPoint == null) {
            return;
        }
        Map<String, Object> data = new HashMap<String, Object>();
        data.put("target", worldPoint);
        eventBus.post(new PluginMessage("shortestpath", "path", data));
    }

    private void postClear() {
        if (eventBus == null) {
            return;
        }
        eventBus.post(new PluginMessage("shortestpath", "clear"));
    }

    /** Null when a path can be posted. Otherwise the fallback sentence. */
    private String pathPlugin() {
        if (pluginManager == null) {
            return PATH_MISSING;
        }
        Collection<Plugin> plugins = pluginManager.getPlugins();
        if (plugins == null) {
            return PATH_MISSING;
        }
        for (Plugin plugin : plugins) {
            if (plugin == null || plugin.getName() == null) {
                continue;
            }
            if (!plugin.getName().toLowerCase(Locale.ROOT).contains("shortest path")) {
                continue;
            }
            if (pluginManager.isPluginEnabled(plugin) || pluginManager.isPluginActive(plugin)) {
                return null;
            }
            return PATH_DISABLED;
        }
        return PATH_MISSING;
    }
}
