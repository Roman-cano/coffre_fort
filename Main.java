
import javax.security.auth.Subject;
import javax.security.auth.callback.*;
import javax.security.auth.login.*;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Map;

public class Main {

    public static void main(String[] args) throws Exception {

        // Inscription
        Conn auth = new Conn();

        auth.inscription("roman", "MonSuperMdp1!");
        auth.inscription("Natalia", "MonSuperMdp1!");

        // Configuration JAAS
        Configuration config = new Configuration() {
            @Override
            public AppConfigurationEntry[] getAppConfigurationEntry(String name) {

                return new AppConfigurationEntry[]{
                        new AppConfigurationEntry(
                                LoginModule.class.getName(),
                                AppConfigurationEntry.LoginModuleControlFlag.REQUIRED,
                                Map.of()
                        )
                };
            }
        };

        // Connexion
        LoginContext lc = testerConnexion(
                config, "roman", "MonSuperMdp1!"
        );

        Subject subject = lc.getSubject();

        // Récupération de l'utilisateur authentifié
        Utilisateur utilisateur = subject
                .getPrincipals(Utilisateur.class)
                .iterator()
                .next();

        // Tests
        testerEchecAuthentification(config);

        testerEnregistrement(utilisateur);
        testerConversion();
        testerListeFichiers(utilisateur);
        testerConversionBytes(utilisateur);
        testerSuppression(utilisateur);

        // Déconnexion
        lc.logout();

        System.out.println("\nSession fermée.");
    }

    // ==========================================
    // TESTS JAAS
    // ==========================================

    public static LoginContext testerConnexion(
            Configuration config, String pseudo, String mdp)
            throws Exception {

        System.out.println("\n=== TESTS DE CONNEXION JAAS ===");

        LoginContext lc = new LoginContext(
                "TestApp",
                new Subject(),
                creerHandler(pseudo, mdp),
                config
        );

        lc.login();

        Subject subject = lc.getSubject();

        boolean principalAjoute =
                !subject.getPrincipals(Utilisateur.class).isEmpty();

        verifier("Connexion valide avec " + pseudo, true);
        verifier("Principal ajouté au Subject", principalAjoute);

        if (!principalAjoute) {
            lc.logout();
            throw new IllegalStateException("Principal absent");
        }

        return lc;
    }

    public static void testerEchecAuthentification(Configuration config) {

        System.out.println("\n=== TESTS D'ÉCHEC D'AUTHENTIFICATION ===");

        verifier(
                "Mauvais mot de passe refusé",
                testerEchec("roman", "MauvaisMdp1!", config)
        );

        verifier(
                "Utilisateur inconnu refusé",
                testerEchec("Inconnu", "MonSuperMdp1!", config)
        );

        verifier(
                "Identifiants null refusés",
                testerEchec(null, null, config)
        );
    }

    public static CallbackHandler creerHandler(String pseudo, String mdp) {

        return callbacks -> {
            for (Callback cb : callbacks) {

                if (cb instanceof NameCallback nc) {
                    nc.setName(pseudo);

                } else if (cb instanceof PasswordCallback pc) {
                    pc.setPassword(mdp != null ? mdp.toCharArray() : null);
                }
            }
        };
    }

    public static boolean testerEchec(
            String pseudo, String mdp, Configuration config) {

        try {
            LoginContext lc = new LoginContext(
                    "TestApp",
                    new Subject(),
                    creerHandler(pseudo, mdp),
                    config
            );

            lc.login();
            lc.logout();

            return false;

        } catch (LoginException e) {
            return true;
        }
    }

    // ==========================================
    // TESTS DES FICHIERS
    // ==========================================

    public static void testerEnregistrement(Utilisateur utilisateur)
            throws IOException {

        System.out.println("\n=== TESTS DES FICHIERS ===");

        Fichier gestion = new Fichier();

        byte[] contenu = "Bonjour Roman !".getBytes(
                StandardCharsets.UTF_8
        );

        File fichier = gestion.enregistrer(
                contenu, "test.txt", utilisateur
        );

        verifier("Enregistrement du fichier", fichier.exists());
    }

    public static void testerConversion() throws IOException {

        Fichier gestion = new Fichier();

        File fichier = new File("utilisateur/roman/test.txt");

        byte[] resultat = gestion.convertirFichierVersByte(fichier);

        String texte = new String(
                resultat, StandardCharsets.UTF_8
        );

        verifier(
                "Conversion fichier vers bytes",
                texte.equals("Bonjour Roman !")
        );
    }

    public static void testerListeFichiers(Utilisateur utilisateur) {

        Fichier gestion = new Fichier();

        File[] fichiers = gestion.list(utilisateur);

        boolean present = fichiers != null &&
                Arrays.stream(fichiers)
                        .anyMatch(f -> f.getName().equals("test.txt"));

        verifier("Liste des fichiers utilisateur", present);
    }

    public static void testerConversionBytes(Utilisateur utilisateur)
            throws IOException {

        Fichier gestion = new Fichier();

        byte[] contenu = "Nouveau document".getBytes(
                StandardCharsets.UTF_8
        );

        File fichier = gestion.convertirBytesVersFichier(
                contenu, "nouveau.txt", utilisateur
        );

        verifier("Conversion bytes vers fichier", fichier.exists());
    }

    public static void testerSuppression(Utilisateur utilisateur)
            throws IOException {

        Fichier gestion = new Fichier();

        File fichier = gestion.supprimer("nouveau.txt", utilisateur);

        verifier("Suppression du fichier", !fichier.exists());
    }

    // ==========================================
    // OUTIL DE VÉRIFICATION
    // ==========================================

    public static void verifier(String nomDuTest, boolean condition) {

        if (condition) {
            System.out.println("[OK]     " + nomDuTest);
        } else {
            System.out.println("[ERREUR] " + nomDuTest);
        }
    }
}
