package fr.chiasse.bedwars.social;

import fr.chiasse.bedwars.ChiasseBedWars;
import fr.chiasse.bedwars.core.Module;

import java.util.Map;

/**
 * Module des guildes.
 */
public final class GuildModule implements Module {

    private final ChiasseBedWars plugin;
    private GuildServiceImpl service;

    public GuildModule(ChiasseBedWars plugin) {
        this.plugin = plugin;
    }

    @Override
    public String id() {
        return "guilds";
    }

    @Override
    public void start() {
        plugin.messages().registerDefaults(Map.ofEntries(
                Map.entry("guilds.already-member", "&cTu es déjà dans une guilde."),
                Map.entry("guilds.not-in-guild", "&cTu n'es dans aucune guilde."),
                Map.entry("guilds.bad-name", "&cNom invalide (3-20 caractères alphanumériques)."),
                Map.entry("guilds.bad-tag", "&cTag invalide (3-5 caractères alphanumériques)."),
                Map.entry("guilds.name-taken", "&cCe nom ou tag est déjà utilisé."),
                Map.entry("guilds.cost", "&cIl te faut &6{cost} &cpièces (tu as &6{coins}&c)."),
                Map.entry("guilds.created", "&aGuilde &f{name} &8[&b{tag}&8] &acréée pour &6{cost} &apièces !"),
                Map.entry("guilds.no-permission", "&cTu n'as pas le rang requis."),
                Map.entry("guilds.already-in", "&cCe joueur est déjà membre."),
                Map.entry("guilds.target-guild", "&cCe joueur a déjà une guilde."),
                Map.entry("guilds.full", "&cLa guilde est complète (&f{max} &cmembres)."),
                Map.entry("guilds.invited", "&aInvitation envoyée à &f{player} &8[&b{tag}&8]&a."),
                Map.entry("guilds.invite-received", "&eTu es invité dans la guilde &f{guild} &8[&b{tag}&8]&e !"),
                Map.entry("guilds.no-invite", "&cAucune invitation valide pour cette guilde."),
                Map.entry("guilds.joined", "&aTu as rejoint &f{guild} &8[&b{tag}&8]&a !"),
                Map.entry("guilds.denied", "&7Invitation de &f{guild} &7refusée."),
                Map.entry("guilds.unknown", "&cGuilde introuvable : &f{guild}"),
                Map.entry("guilds.target-not-member", "&cCe joueur n'est pas membre."),
                Map.entry("guilds.cannot-kick-leader", "&cImpossible d'exclure le chef."),
                Map.entry("guilds.cannot-kick-officer", "&cSeul le chef peut exclure un officier."),
                Map.entry("guilds.kicked", "&cTu as été exclu de la guilde &f{guild}&c."),
                Map.entry("guilds.left", "&7{player} a quitté la guilde."),
                Map.entry("guilds.left-self", "&7Tu as quitté la guilde &f{guild}&7."),
                Map.entry("guilds.disbanded", "&cLa guilde &f{guild} &ca été dissoute."),
                Map.entry("guilds.promoted", "&a{player} est maintenant officier."),
                Map.entry("guilds.demoted", "&7{player} est redevenu membre."),
                Map.entry("guilds.usage-create", "&cUsage : &e/guild create <nom> <tag>"),
                Map.entry("guilds.usage-invite", "&cUsage : &e/guild invite <joueur>"),
                Map.entry("guilds.usage-accept", "&cUsage : &e/guild accept <tag>"),
                Map.entry("guilds.usage-kick", "&cUsage : &e/guild kick <joueur>"),
                Map.entry("guilds.usage-chat", "&cUsage : &e/guild chat <message>")
        ));
        service = new GuildServiceImpl(plugin);
        plugin.getLogger().info("Guildes initialisees");
    }

    @Override
    public void stop() {
        if (service != null) {
            service.saveAll();
        }
    }

    public GuildServiceImpl service() {
        return service;
    }
}
