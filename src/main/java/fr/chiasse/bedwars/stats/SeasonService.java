package fr.chiasse.bedwars.stats;

import com.google.gson.annotations.SerializedName;
import fr.chiasse.bedwars.ChiasseBedWars;
import fr.chiasse.bedwars.data.JsonFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.logging.Level;

/**
 * Gestion des saisons compétitives : numéro, dates et réinitialisation douce.
 */
public final class SeasonService {

    public static class SeasonState {
        @SerializedName("season")
        public int season = 1;
        @SerializedName("startedAt")
        public long startedAt = System.currentTimeMillis();
        @SerializedName("lengthDays")
        public long lengthDays = 60;
    }

    private final ChiasseBedWars plugin;
    private final Path file;
    private SeasonState state;

    public SeasonService(ChiasseBedWars plugin) {
        this.plugin = plugin;
        this.file = plugin.getDataFolder().toPath().resolve("season.json");
        load();
    }

    private void load() {
        state = JsonFile.read(file, SeasonState.class, SeasonState::new);
        if (state == null) {
            state = new SeasonState();
        }
        long configured = plugin.config().longValue("rated.season-length-days", 60);
        if (state.lengthDays <= 0) {
            state.lengthDays = Math.max(1, configured);
        }
        if (state.startedAt <= 0) {
            state.startedAt = System.currentTimeMillis();
        }
    }

    public int currentSeason() {
        return state.season;
    }

    public long startedAt() {
        return state.startedAt;
    }

    public long endsAt() {
        return state.startedAt + state.lengthDays * 86_400_000L;
    }

    public long daysRemaining() {
        long diff = endsAt() - System.currentTimeMillis();
        return Math.max(0, diff / 86_400_000L);
    }

    public boolean needsRotation() {
        return System.currentTimeMillis() >= endsAt();
    }

    /** Fait avancer la saison et renvoie le nouveau numéro. */
    public int advance() {
        state.season++;
        state.startedAt = System.currentTimeMillis();
        save();
        return state.season;
    }

    public double softResetFactor() {
        return Math.max(0.0, Math.min(1.0, plugin.config().decimal("rated.soft-reset-factor", 0.5)));
    }

    public int startingRating() {
        return plugin.config().integer("rated.starting-rating", 1000);
    }

    public int placementGames() {
        return Math.max(0, plugin.config().integer("matchmaking.rated.placement-games", 5));
    }

    public void forceSeason(int season, long startedAt) {
        state.season = Math.max(1, season);
        state.startedAt = startedAt;
        save();
    }

    public void save() {
        try {
            Files.createDirectories(file.getParent());
            JsonFile.write(file, state);
        } catch (IOException exception) {
            plugin.getLogger().log(Level.WARNING, "Sauvegarde de la saison impossible", exception);
        }
    }
}
