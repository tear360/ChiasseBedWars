package fr.chiasse.bedwars.auth;

import fr.chiasse.bedwars.ChiasseBedWars;
import fr.chiasse.bedwars.core.Module;
import org.bukkit.Bukkit;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Module d'authentification du mode crack.
 *
 * Desactive par defaut : activez auth.enabled dans config.yml et passez le
 * serveur en online-mode=false dans server.properties pour accepter les
 * clients non premium.
 */
public final class AuthModule implements Module {

    private final ChiasseBedWars plugin;
    private AuthStore store;
    private AuthService service;

    public AuthModule(ChiasseBedWars plugin) {
        this.plugin = plugin;
    }

    @Override
    public String id() {
        return "auth";
    }

    @Override
    public void start() {
        registerMessages();
        store = new AuthStore(plugin);
        service = new AuthService(plugin, store, new PremiumResolver(plugin));
        Bukkit.getPluginManager().registerEvents(new AuthListener(service), plugin);
        if (service.enabled()) {
            plugin.getLogger().info("Auth: mode crack actif (" + store.size() + " compte(s), premium "
                    + (service.autoLogin() ? service.detection() : "desactive") + ").");
            if (Bukkit.getOnlineMode()) {
                plugin.getLogger().warning("Auth: auth.enabled=true mais le serveur est en online-mode ; "
                        + "les joueurs premium n'ont pas besoin de /login. Passez online-mode=false "
                        + "dans server.properties pour le mode crack.");
            }
        }
    }

    private void registerMessages() {
        Map<String, String> values = new LinkedHashMap<>();
        values.put("auth.disabled", "&cLe mode crack n'est pas activé sur ce serveur.");
        values.put("auth.required", String.join("\n",
                "&8&m----------&r &c&lConnexion&r &8&m----------",
                "&eCe serveur accepte les comptes crack.",
                "&fNouveau : &e/register <mot de passe> <confirmation>",
                "&fDéjà inscrit : &e/login <mot de passe>",
                "&7Les joueurs premium sont connectés automatiquement."));
        values.put("auth.title", "&c&lConnexion requise");
        values.put("auth.subtitle", "&f/login ou /register dans le chat");
        values.put("auth.login-required", "&eConnecte-toi d'abord : &f/login <mdp> &7ou &f/register <mdp> <mdp>");
        values.put("auth.premium-auto", "&aCompte premium reconnu : connexion automatique.");
        values.put("auth.register.usage", "&e/register <mot de passe> <confirmation>");
        values.put("auth.login.usage", "&e/login <mot de passe>");
        values.put("auth.already-authenticated", "&aTu es déjà connecté.");
        values.put("auth.already-registered", "&cCe pseudo est déjà enregistré. Utilise &f/login <mdp>&c.");
        values.put("auth.not-registered", "&cAucun compte pour ce pseudo : &f/register <mdp> <mdp>&c.");
        values.put("auth.password-mismatch", "&cLes deux mots de passe ne correspondent pas.");
        values.put("auth.password-short", "&cMot de passe trop court (minimum {min} caractères).");
        values.put("auth.password-long", "&cMot de passe trop long (maximum {max} caractères).");
        values.put("auth.registered", "&aCompte créé et connexion réussie. Bon jeu !");
        values.put("auth.logged-in", "&aConnexion réussie. Bon jeu !");
        values.put("auth.wrong-password", "&cMot de passe incorrect ({attempts} essai(s) restant(s)).");
        values.put("auth.cooldown", "&cPatiente encore &f{seconds}s&c avant de réessayer.");
        values.put("auth.too-many-attempts", "&cTrop de tentatives : reconnecte-toi.");
        values.put("auth.timeout", "&cTemps écoulé : reconnecte-toi puis /login ou /register.");
        plugin.messages().registerDefaults(values);
    }

    public AuthService service() {
        return service;
    }

    public AuthStore store() {
        return store;
    }

    @Override
    public void stop() {
        if (service != null) {
            service.shutdown();
            service = null;
        }
    }
}
