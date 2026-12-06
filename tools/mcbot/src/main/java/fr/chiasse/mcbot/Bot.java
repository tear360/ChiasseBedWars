package fr.chiasse.mcbot;

import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.geysermc.mcprotocollib.network.ClientSession;
import org.geysermc.mcprotocollib.network.Session;
import org.geysermc.mcprotocollib.network.event.session.DisconnectedEvent;
import org.geysermc.mcprotocollib.network.event.session.SessionAdapter;
import org.geysermc.mcprotocollib.network.factory.ClientNetworkSessionFactory;
import org.geysermc.mcprotocollib.network.packet.Packet;
import org.geysermc.mcprotocollib.protocol.MinecraftConstants;
import org.geysermc.mcprotocollib.protocol.MinecraftProtocol;
import org.geysermc.mcprotocollib.protocol.data.ProtocolState;
import org.geysermc.mcprotocollib.protocol.data.game.PlayerListEntry;
import org.geysermc.mcprotocollib.protocol.data.game.entity.object.Direction;
import org.geysermc.mcprotocollib.protocol.data.game.entity.player.Hand;
import org.geysermc.mcprotocollib.protocol.data.game.inventory.ClickItemAction;
import org.geysermc.mcprotocollib.protocol.data.game.inventory.ContainerActionType;
import org.geysermc.mcprotocollib.protocol.data.game.item.ItemStack;
import org.geysermc.mcprotocollib.protocol.packet.common.clientbound.ClientboundDisconnectPacket;
import org.geysermc.mcprotocollib.protocol.packet.common.clientbound.ClientboundKeepAlivePacket;
import org.geysermc.mcprotocollib.protocol.packet.common.serverbound.ServerboundKeepAlivePacket;
import org.geysermc.mcprotocollib.protocol.packet.ingame.clientbound.ClientboundLoginPacket;
import org.geysermc.mcprotocollib.protocol.packet.ingame.clientbound.ClientboundPlayerInfoUpdatePacket;
import org.geysermc.mcprotocollib.protocol.packet.ingame.clientbound.ClientboundSystemChatPacket;
import org.geysermc.mcprotocollib.protocol.packet.ingame.clientbound.entity.ClientboundAddEntityPacket;
import org.geysermc.mcprotocollib.protocol.packet.ingame.clientbound.entity.ClientboundSetEntityDataPacket;
import org.geysermc.mcprotocollib.protocol.packet.ingame.clientbound.entity.player.ClientboundPlayerPositionPacket;
import org.geysermc.mcprotocollib.protocol.data.game.entity.metadata.EntityMetadata;
import org.geysermc.mcprotocollib.protocol.data.game.item.component.DataComponent;
import org.geysermc.mcprotocollib.protocol.data.game.item.component.DataComponents;
import org.geysermc.mcprotocollib.protocol.packet.ingame.clientbound.inventory.ClientboundContainerSetContentPacket;
import org.geysermc.mcprotocollib.protocol.packet.ingame.clientbound.inventory.ClientboundContainerSetSlotPacket;
import org.geysermc.mcprotocollib.protocol.packet.ingame.clientbound.inventory.ClientboundOpenScreenPacket;
import org.geysermc.mcprotocollib.protocol.packet.ingame.clientbound.scoreboard.ClientboundResetScorePacket;
import org.geysermc.mcprotocollib.protocol.packet.ingame.clientbound.scoreboard.ClientboundSetObjectivePacket;
import org.geysermc.mcprotocollib.protocol.packet.ingame.clientbound.scoreboard.ClientboundSetScorePacket;
import org.geysermc.mcprotocollib.protocol.packet.ingame.clientbound.scoreboard.ClientboundSetPlayerTeamPacket;
import org.geysermc.mcprotocollib.protocol.packet.ingame.clientbound.title.ClientboundSetActionBarTextPacket;
import org.geysermc.mcprotocollib.protocol.packet.ingame.clientbound.title.ClientboundSetSubtitleTextPacket;
import org.geysermc.mcprotocollib.protocol.packet.ingame.clientbound.title.ClientboundSetTitleTextPacket;
import org.geysermc.mcprotocollib.protocol.packet.ingame.serverbound.ServerboundChatCommandPacket;
import org.geysermc.mcprotocollib.protocol.packet.ingame.serverbound.inventory.ServerboundContainerClickPacket;
import org.geysermc.mcprotocollib.protocol.packet.ingame.serverbound.inventory.ServerboundContainerClosePacket;
import org.geysermc.mcprotocollib.protocol.packet.ingame.serverbound.level.ServerboundAcceptTeleportationPacket;
import org.geysermc.mcprotocollib.protocol.packet.ingame.serverbound.player.ServerboundSetCarriedItemPacket;
import org.geysermc.mcprotocollib.protocol.packet.ingame.serverbound.player.ServerboundUseItemOnPacket;
import org.geysermc.mcprotocollib.protocol.packet.ingame.serverbound.player.ServerboundUseItemPacket;
import org.cloudburstmc.math.vector.Vector3i;

import java.io.FileDescriptor;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Bot de test headless pour le serveur Minecraft (protocole natif 26.2).
 *
 * Il se connecte en mode hors-ligne, lit le chat, les titres/sous-titres et la
 * tablist, et exécute un petit script (commandes, clics d'inventaire, attentes,
 * vérifications de texte). Aucune fenêtre de jeu n'est ouverte.
 */
public final class Bot {

    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm:ss.SSS");
    private static final PlainTextComponentSerializer PLAIN = PlainTextComponentSerializer.plainText();

    private final String host;
    private final int port;
    private final String username;
    private final boolean debug;

    private final CountDownLatch joined = new CountDownLatch(1);
    private final List<String> events = new ArrayList<>();
    private final Map<java.util.UUID, String> playerNames = new HashMap<>();
    private final Map<String, Integer> sidebarScores = new ConcurrentHashMap<>();
    private final Map<String, String> sidebarTeams = new ConcurrentHashMap<>();
    private volatile String sidebarTitle = "";
    private final AtomicInteger sequence = new AtomicInteger();
    private int expectCursor;

    private volatile ClientSession session;
    private volatile int containerId;
    private volatile int stateId;
    private volatile String screenTitle = "";
    private volatile boolean quit;

    private Bot(String host, int port, String username, boolean debug) {
        this.host = host;
        this.port = port;
        this.username = username;
        this.debug = debug;
    }

    public static void main(String[] args) throws Exception {
        System.setOut(new PrintStream(new FileOutputStream(FileDescriptor.out), true, StandardCharsets.UTF_8));
        Map<String, String> options = parseOptions(args);
        String host = options.getOrDefault("host", "127.0.0.1");
        int port = Integer.parseInt(options.getOrDefault("port", "25566"));
        String name = options.getOrDefault("name", "TestBot");
        String script = options.get("script");
        long stay = Long.parseLong(options.getOrDefault("stay", "5000"));
        boolean debug = options.containsKey("debug");

        Bot bot = new Bot(host, port, name, debug);
        Runtime.getRuntime().addShutdownHook(new Thread(bot::disconnectQuietly));
        log("CONFIG", "serveur=" + host + ":" + port + " nom=" + name
                + (script != null ? " script=" + script : ""));
        try {
            bot.connect();
        } catch (Exception e) {
            log("ERREUR", "connexion impossible : " + e.getMessage());
            System.exit(2);
        }

        if (script != null) {
            bot.runScript(Path.of(script));
        } else {
            Thread.sleep(stay);
        }
        bot.disconnect();
        System.exit(0);
    }

    private void connect() throws Exception {
        MinecraftProtocol protocol = new MinecraftProtocol(username);
        ClientSession client = ClientNetworkSessionFactory.factory()
                .setAddress(host, port)
                .setProtocol(protocol)
                .create();
        // MinecraftProtocol installe deja le ClientListener par defaut dans
        // newClientSession : ne pas en ajouter un second (double handshake).
        client.addListener(new BotListener());
        // On gere les keepalives nous-memes, uniquement en jeu : Paper 26.2
        // rejette une reponse envoyee pendant la phase de configuration.
        client.setFlag(MinecraftConstants.AUTOMATIC_KEEP_ALIVE_MANAGEMENT, false);
        this.session = client;
        log("CONNEXION", host + ":" + port);
        client.connect(true);
        if (!joined.await(30, TimeUnit.SECONDS)) {
            throw new IllegalStateException("pas de paquet de connexion (login) recu");
        }
    }

    private void disconnectQuietly() {
        ClientSession s = session;
        if (s != null && s.isConnected()) {
            try {
                s.disconnect(Component.text("fin du script"));
            } catch (Throwable ignored) {
            }
        }
    }

    private void disconnect() {
        disconnectQuietly();
        try {
            Thread.sleep(500);
        } catch (InterruptedException ignored) {
            Thread.currentThread().interrupt();
        }
    }

    // ---------------------------------------------------------------- script

    private void runScript(Path path) {
        List<String> lines;
        try {
            lines = Files.readAllLines(path, StandardCharsets.UTF_8);
        } catch (IOException e) {
            log("ERREUR", "script illisible : " + path + " (" + e.getMessage() + ")");
            return;
        }
        log("SCRIPT", path.getFileName() + " (" + lines.size() + " lignes)");
        for (String raw : lines) {
            if (quit) {
                break;
            }
            String line = raw.trim();
            if (line.isEmpty() || line.startsWith("#")) {
                continue;
            }
            int space = line.indexOf(' ');
            String action = (space < 0 ? line : line.substring(0, space)).toLowerCase();
            String rest = space < 0 ? "" : line.substring(space + 1).trim();
            log("STEP", line);
            try {
                switch (action) {
                    case "wait" -> sleep(Long.parseLong(rest));
                    case "cmd", "command" -> command(rest);
                    case "use" -> use(rest);
                    case "useblock" -> useBlock(rest);
                    case "click" -> click(Integer.parseInt(rest));
                    case "close" -> closeContainer();
                    case "mark" -> log("MARK", rest);
                    case "expect" -> expect(rest);
                    case "scoreboard" -> dumpSidebar();
                    case "quit" -> quit = true;
                    default -> log("ERREUR", "action inconnue : " + action);
                }
            } catch (Exception e) {
                log("ERREUR", line + " -> " + e.getMessage());
            }
        }
    }

    private void dumpSidebar() {
        log("SCOREBOARD", "titre=\"" + sidebarTitle + "\"");
        sidebarScores.entrySet().stream()
                .sorted(Map.Entry.<String, Integer>comparingByValue(Comparator.reverseOrder()))
                .forEach(entry -> log("SCOREBOARD", entry.getValue() + " | " + entry.getKey()));
        sidebarTeams.entrySet().stream().sorted(Map.Entry.comparingByKey())
                .forEach(entry -> log("SCOREBOARD", "team " + entry.getKey() + " = " + entry.getValue()));
    }

    private void command(String command) {
        String clean = command.startsWith("/") ? command.substring(1) : command;
        log("CMD", "/" + clean);
        session.send(new ServerboundChatCommandPacket(clean));
    }

    private void use(String slotText) {
        if (!slotText.isEmpty()) {
            int slot = Integer.parseInt(slotText);
            session.send(new ServerboundSetCarriedItemPacket(slot));
            sleep(150);
            log("HOTBAR", "slot " + slot);
        }
        session.send(new ServerboundUseItemPacket(Hand.MAIN_HAND, sequence.incrementAndGet(), 0f, 0f));
        log("USE", "clic droit (item en main)");
    }

    private void useBlock(String rest) {
        String[] parts = rest.split("\\s+");
        if (parts.length < 3) {
            throw new IllegalArgumentException("useblock <x> <y> <z> [face]");
        }
        int x = Integer.parseInt(parts[0]);
        int y = Integer.parseInt(parts[1]);
        int z = Integer.parseInt(parts[2]);
        Direction face = parts.length > 3 ? Direction.valueOf(parts[3].toUpperCase()) : Direction.UP;
        session.send(new ServerboundUseItemOnPacket(Vector3i.from(x, y, z), face,
                Hand.MAIN_HAND, 0.5f, 0.5f, 0.5f, false, false, sequence.incrementAndGet()));
        log("USEBLOCK", x + " " + y + " " + z + " face=" + face);
        sleep(300);
    }

    private void click(int slot) {
        Int2ObjectOpenHashMap<org.geysermc.mcprotocollib.protocol.data.game.item.HashedStack> changed =
                new Int2ObjectOpenHashMap<>();
        session.send(new ServerboundContainerClickPacket(containerId, stateId, slot,
                ContainerActionType.CLICK_ITEM, ClickItemAction.LEFT_CLICK, null, changed));
        log("CLICK", "container=" + containerId + " slot=" + slot + " (menu: " + screenTitle + ")");
        sleep(300);
    }

    private void closeContainer() {
        session.send(new ServerboundContainerClosePacket(containerId));
        log("CLOSE", "container=" + containerId);
        sleep(200);
    }

    private void expect(String rest) {
        int space = rest.indexOf(' ');
        long timeout = 3000;
        String text = rest;
        if (space > 0 && rest.substring(0, space).matches("\\d+")) {
            timeout = Long.parseLong(rest.substring(0, space));
            text = rest.substring(space + 1);
        }
        long deadline = System.currentTimeMillis() + timeout;
        while (System.currentTimeMillis() < deadline) {
            synchronized (events) {
                for (int i = expectCursor; i < events.size(); i++) {
                    if (events.get(i).contains(text)) {
                        expectCursor = i + 1;
                        log("PASS", "\"" + text + "\"");
                        return;
                    }
                }
            }
            sleep(50);
        }
        log("FAIL", "\"" + text + "\" absent apres " + timeout + " ms");
    }

    // -------------------------------------------------------------- listener

    private final class BotListener extends SessionAdapter {
        @Override
        public void packetReceived(Session session, Packet packet) {
            if (debug) {
                log("PACKET", packet.getClass().getSimpleName());
            }
            if (packet instanceof ClientboundLoginPacket login) {
                log("JOINED", "entityId=" + login.getEntityId() + " maxPlayers=" + login.getMaxPlayers()
                        + " onlineMode=" + login.isOnlineMode());
                joined.countDown();
            } else if (packet instanceof ClientboundSystemChatPacket chat) {
                String text = plain(chat.getContent());
                if (chat.isOverlay()) {
                    log("ACTIONBAR", text);
                    record("ACTIONBAR " + text);
                } else {
                    log("CHAT", text);
                    record("CHAT " + text);
                }
            } else if (packet instanceof ClientboundSetTitleTextPacket title) {
                String text = plain(title.getText());
                log("TITLE", text);
                record("TITLE " + text);
            } else if (packet instanceof ClientboundSetSubtitleTextPacket subtitle) {
                String text = plain(subtitle.getText());
                log("SUBTITLE", text);
                record("SUBTITLE " + text);
            } else if (packet instanceof ClientboundSetActionBarTextPacket actionBar) {
                String text = plain(actionBar.getText());
                log("ACTIONBAR", text);
                record("ACTIONBAR " + text);
            } else if (packet instanceof ClientboundPlayerInfoUpdatePacket info) {
                for (PlayerListEntry entry : info.getEntries()) {
                    if (entry.getProfile() != null) {
                        playerNames.put(entry.getProfile().getId(), entry.getProfile().getName());
                    }
                    if (entry.getDisplayName() != null) {
                        String name = playerNames.getOrDefault(entry.getProfileId(), entry.getProfileId().toString());
                        log("TABLIST", name + " = " + plain(entry.getDisplayName()));
                        record("TABLIST " + name + " " + plain(entry.getDisplayName()));
                    }
                }
            } else if (packet instanceof ClientboundSetObjectivePacket objective) {
                if (objective.getDisplayName() != null) {
                    sidebarTitle = plain(objective.getDisplayName());
                }
            } else if (packet instanceof ClientboundSetScorePacket score) {
                if (score.getOwner() != null && !score.getOwner().isEmpty()) {
                    sidebarScores.put(score.getOwner(), score.getValue());
                }
            } else if (packet instanceof ClientboundResetScorePacket reset) {
                sidebarScores.remove(reset.getOwner());
            } else if (packet instanceof ClientboundSetPlayerTeamPacket team) {
                if (team.getAction() == org.geysermc.mcprotocollib.protocol.data.game.scoreboard.TeamAction.REMOVE) {
                    sidebarTeams.remove(team.getTeamName());
                } else if (team.getPlayerPrefix() != null) {
                    sidebarTeams.put(team.getTeamName(), plain(team.getPlayerPrefix()));
                }
            } else if (packet instanceof ClientboundOpenScreenPacket open) {
                containerId = open.getContainerId();
                stateId = 0;
                screenTitle = plain(open.getTitle());
                log("MENU", "\"" + screenTitle + "\" container=" + containerId);
                record("MENU " + screenTitle);
            } else if (packet instanceof ClientboundContainerSetContentPacket content) {
                containerId = content.getContainerId();
                stateId = content.getStateId();
                StringBuilder slots = new StringBuilder();
                ItemStack[] items = content.getItems();
                for (int i = 0; i < items.length; i++) {
                    if (items[i] != null) {
                        slots.append(i).append(' ');
                    }
                }
                log("CONTENT", "container=" + containerId + " slots=" + slots.toString().trim());
                StringBuilder names = new StringBuilder();
                for (int i = 0; i < items.length; i++) {
                    String label = itemLabel(items[i]);
                    if (label != null) {
                        names.append(i).append('=').append(label).append(" | ");
                    }
                }
                if (names.length() > 0) {
                    log("ITEMNAMES", "container=" + containerId + " " + names.toString().trim());
                    record("ITEMNAMES " + names.toString().trim());
                }
            } else if (packet instanceof ClientboundAddEntityPacket add) {
                log("ENTITY", "id=" + add.getEntityId() + " type=" + add.getType()
                        + " pos=" + Math.round(add.getX()) + "," + Math.round(add.getZ()));
            } else if (packet instanceof ClientboundSetEntityDataPacket data) {
                for (EntityMetadata<?, ?> meta : data.getMetadata()) {
                    Object value = meta.getValue();
                    if (value instanceof Component component) {
                        String text = plain(component);
                        if (!text.isBlank()) {
                            log("ENTITYTEXT", "id=" + data.getEntityId() + " text=\"" + text + "\"");
                            record("ENTITYTEXT " + text);
                        }
                    }
                }
            } else if (packet instanceof ClientboundContainerSetSlotPacket slot) {
                stateId = slot.getStateId();
            } else if (packet instanceof ClientboundKeepAlivePacket keepAlive) {
                if (session.getPacketProtocol().getInboundState() == ProtocolState.GAME) {
                    session.send(new ServerboundKeepAlivePacket(keepAlive.getPingId()));
                    if (debug) {
                        log("KEEPALIVE", "reponse " + keepAlive.getPingId());
                    }
                }
            } else if (packet instanceof ClientboundPlayerPositionPacket teleport) {
                session.send(new ServerboundAcceptTeleportationPacket(teleport.getId()));
            } else if (packet instanceof ClientboundDisconnectPacket kick) {
                log("KICK", plain(kick.getReason()));
                record("KICK " + plain(kick.getReason()));
            }
        }

        @Override
        public void disconnected(DisconnectedEvent event) {
            String reason = event.getReason() != null ? plain(event.getReason()) : "";
            Throwable cause = event.getCause();
            log("DISCONNECT", reason.isEmpty() ? "(sans raison)" : reason
                    + (cause != null ? " [" + cause.getClass().getSimpleName() + ": " + cause.getMessage() + "]" : ""));
            record("DISCONNECT " + reason);
        }
    }

    // ---------------------------------------------------------------- helpers

    private synchronized void record(String event) {
        synchronized (events) {
            events.add(event);
            if (events.size() > 500) {
                events.remove(0);
                if (expectCursor > 0) {
                    expectCursor--;
                }
            }
        }
    }

    /** Nom affiché d'un item d'inventaire (custom_name puis item_name). */
    private static String itemLabel(ItemStack stack) {
        if (stack == null) {
            return null;
        }
        DataComponents components = stack.getDataComponentsPatch();
        if (components == null) {
            return null;
        }
        String fallback = null;
        for (Map.Entry<org.geysermc.mcprotocollib.protocol.data.game.item.component.DataComponentType<?>,
                DataComponent<?, ?>> entry : components.getDataComponents().entrySet()) {
            String key = entry.getKey().getKey().asString();
            if (!key.endsWith(":custom_name") && !key.endsWith(":item_name")) {
                continue;
            }
            Object value = entry.getValue().getValue();
            if (!(value instanceof Component component)) {
                continue;
            }
            String text = plain(component);
            if (key.endsWith(":custom_name")) {
                return text;
            }
            fallback = text;
        }
        return fallback;
    }

    private static String plain(Component component) {
        return component == null ? "" : PLAIN.serialize(component);
    }

    private static void sleep(long millis) {
        try {
            Thread.sleep(millis);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    private static Map<String, String> parseOptions(String[] args) {
        Map<String, String> options = new HashMap<>();
        for (int i = 0; i < args.length; i++) {
            String arg = args[i];
            if (!arg.startsWith("--")) {
                continue;
            }
            String key = arg.substring(2);
            if (key.contains("=")) {
                String[] parts = key.split("=", 2);
                options.put(parts[0], parts[1]);
            } else if (i + 1 < args.length && !args[i + 1].startsWith("--")) {
                options.put(key, args[++i]);
            } else {
                options.put(key, "");
            }
        }
        return options;
    }

    private static void log(String tag, String message) {
        System.out.println("[" + LocalTime.now().format(TIME) + "] " + tag + " » " + message);
    }

    static List<String> tags() {
        return Arrays.asList("CONFIG", "CONNEXION", "JOINED", "CHAT", "TITLE", "SUBTITLE",
                "ACTIONBAR", "TABLIST", "MENU", "CONTENT", "CLICK", "USE", "HOTBAR",
                "CMD", "STEP", "PASS", "FAIL", "MARK", "KICK", "DISCONNECT", "ERREUR");
    }
}
