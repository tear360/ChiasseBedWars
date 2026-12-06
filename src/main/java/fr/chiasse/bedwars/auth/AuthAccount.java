package fr.chiasse.bedwars.auth;

/**
 * Compte enregistre en mode crack (auth.yml).
 *
 * Le pseudo est la cle logique : il est stocke en minuscules pour que les
 * variantes de casse d'un meme joueur retrouvent le meme compte.
 */
public final class AuthAccount {

    public String name;
    public String uuid;
    public String salt;
    public String hash;
    public int iterations = PasswordHasher.DEFAULT_ITERATIONS;
    public long registeredAt;
    public long lastLogin;

    public boolean hasPassword() {
        return salt != null && hash != null && !salt.isBlank() && !hash.isBlank();
    }
}
