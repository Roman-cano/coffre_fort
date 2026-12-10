package model;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.security.spec.KeySpec;
import java.util.Base64;
import java.util.List;
/**
 * Gère l'inscription et l'authentification des utilisateurs.
 * Les mots de passe sont stockés sous forme de hash avec un sel aléatoire.
 */
public class Conn {
    /** Nombre d'itérations de PBKDF2. */
    private static final int ITERATIONS = 65536;
    /** Longueur du hash en bits. */
    private static final int LONGUEUR_CLE = 256;
    /**
     * Inscrit un utilisateur si son pseudo est disponible et son mot de passe valide.
     * @param pseudo pseudo de l'utilisateur
     * @param mdp mot de passe
     * @return true si l'inscription réussit, false sinon
     * @throws Exception en cas d'erreur lors de l'inscription
     */
    public boolean inscription(String pseudo, String mdp) throws Exception {
        if (!estPresent(pseudo) && estFort(mdp)) {
            SecureRandom random = new SecureRandom();
            byte[] sel = new byte[16];
            random.nextBytes(sel);

            String hashMdp = hacherMotDePasse(mdp, sel);
            String selBase64 = Base64.getEncoder().encodeToString(sel);

            Path cheminFichier = Path.of("utilisateurs.txt");
            String line = pseudo + ":" + selBase64 + ":" + hashMdp + System.lineSeparator();

            Files.writeString(
                    cheminFichier,
                    line,
                    StandardOpenOption.CREATE,
                    StandardOpenOption.APPEND
            );
            return true;
        }
    return false;
    }
    /**
     * Vérifie les identifiants d'un utilisateur.
     * @param pseudo pseudo de l'utilisateur
     * @param mdp mot de passe
     * @return true si les identifiants sont corrects, false sinon
     */
    public boolean connexion(String pseudo, String mdp) {
        Path cheminFichier = Path.of("utilisateurs.txt");
        if (!Files.exists(cheminFichier)) {
            return false;
        }

        try {
            List<String> lignes = Files.readAllLines(cheminFichier, StandardCharsets.UTF_8);
            for (String ligne : lignes) {
                String[] col = ligne.split(":");
                if (col[0].equals(pseudo)) {
                    if (col.length != 3) {
                        return false;
                    }
                    byte[] sel = Base64.getDecoder().decode(col[1]);
                    byte[] hashEnregistre = Base64.getDecoder().decode(col[2]);
                    String hashSaisiBase64 = hacherMotDePasse(mdp, sel);
                    byte[] hashSaisi = Base64.getDecoder().decode(hashSaisiBase64);
                    return MessageDigest.isEqual(hashEnregistre, hashSaisi);
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }

        return false;
    }
    /**
     * Vérifie si un pseudo existe déjà.
     * @param pseudo pseudo à rechercher
     * @return true si le pseudo existe, false sinon
     * @throws IOException en cas d'erreur de lecture
     */
    public boolean estPresent(String pseudo) throws IOException {
        Path cheminFichier = Path.of("utilisateurs.txt");
        if (!Files.exists(cheminFichier)) {
            return false;
        }

        List<String> lignes = Files.readAllLines(cheminFichier, StandardCharsets.UTF_8);
        for (String ligne : lignes) {
            String[] col = ligne.split(":");
            if (col[0].equals(pseudo)) {
                return true;
            }
        }
        return false;
    }
    /**
     * Génère le hash d'un mot de passe avec un sel.
     * @param mdp mot de passe à hacher
     * @param sel sel utilisé
     * @return hash encodé en Base64
     * @throws Exception en cas d'erreur de hachage
     */
    private String hacherMotDePasse(String mdp, byte[] sel) throws Exception {
        KeySpec spec = new PBEKeySpec(mdp.toCharArray(), sel, ITERATIONS, LONGUEUR_CLE);
        SecretKeyFactory factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256");
        byte[] hash = factory.generateSecret(spec).getEncoded();
        return Base64.getEncoder().encodeToString(hash);
    }
    /**
     * Vérifie la robustesse d'un mot de passe.
     * @param mdp mot de passe à vérifier
     * @return true si le mot de passe respecte les critères de sécurité
     */
    public boolean estFort(String mdp) {
        if (mdp == null || mdp.length() < 12) {
            return false;
        }
        int spec = 0;
        int min = 0;
        int maj = 0;
        int chiffre = 0;

        for (int i = 0; i < mdp.length(); i++) {
            char c = mdp.charAt(i);
            if (Character.isDigit(c)) {
                chiffre++;
            } else {
                if (!Character.isLetterOrDigit(c)) {
                    spec++;
                } else {
                    if (Character.isUpperCase(c)) {
                        maj++;
                    } else if (Character.isLowerCase(c)) {
                        min++;
                    }
                }
            }
        }
        return chiffre >= 1 && maj >= 1 && min >= 1 && spec >= 1;
    }
}
