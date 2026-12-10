package model;
import javax.security.auth.Subject;
import javax.security.auth.callback.*;
import javax.security.auth.login.LoginException;
import java.io.IOException;
import java.util.Map;
/**
 * Module JAAS chargé de l'authentification des utilisateurs.
 * Récupère les identifiants, vérifie le mot de passe et ajoute
 * l'utilisateur authentifié au Subject.
 */
public class LoginModule implements javax.security.auth.spi.LoginModule {
    /** Utilisateur à authentifier. */
    private Subject subject;
    /** Gestionnaire des identifiants. */
    private CallbackHandler callbackHandler;
    /** Pseudonyme de l'utilisateur. */
    private String pseudo;
    /** Indique si l'authentification a réussi. */
    private boolean succeeded = false;
    /** Gestion de la vérification des identifiants. */
    private Conn connexion;
    /** Mot de passe saisi par l'utilisateur. */
    private char[] motDePasse;
    /** Indique si l'utilisateur est authentifié. */
    private boolean authentifie = false;

    /**
     * Initialise le module JAAS.
     * @param subject sujet associé à l'authentification
     * @param callbackHandler gestionnaire des identifiants
     * @param sharedState données partagées entre les modules
     * @param options options de configuration
     */
    @Override
    public void initialize(Subject subject, CallbackHandler callbackHandler, Map<String, ?> sharedState, Map<String, ?> options) {
        this.subject = subject;
        this.callbackHandler = callbackHandler;
        this.connexion = new Conn();
    }
    /**
     * Récupère et vérifie les identifiants de l'utilisateur.
     * @return true si l'authentification réussit
     * @throws LoginException si les identifiants sont absents
     *                         ou si le gestionnaire est manquant
     */
    @Override
    public boolean login() throws LoginException {
        if(callbackHandler == null){
            throw new LoginException("callbackhandler manquant");
        }
        NameCallback pseudo = new NameCallback("pseudo");
        PasswordCallback mdp = new PasswordCallback("mdp: ",false);

        try {
            callbackHandler.handle(new Callback[]{pseudo,mdp});
        } catch (IOException | UnsupportedCallbackException e) {
            throw new RuntimeException(e);
        }

        this.pseudo = pseudo.getName();
        this.motDePasse = mdp.getPassword();
        mdp.clearPassword();

        if (this.pseudo == null || this.pseudo.isBlank()
                || this.motDePasse == null || this.motDePasse.length == 0) {
            throw new LoginException("Identifiants non renseignés");
        }

        boolean ok = connexion.connexion(this.pseudo,new String(this.motDePasse));

        if(ok){
            succeeded = true;
            return true;
        }
        succeeded = false;
        return false;
    }
    /**
     * Ajoute l'utilisateur authentifié aux principaux du Subject.
     * @return true si l'utilisateur est ajouté, false sinon
     * @throws LoginException en cas d'erreur lors de la validation
     */
    @Override
    public boolean commit() throws LoginException {
        if(succeeded){
            return subject.getPrincipals().add(new Utilisateur(this.pseudo));
        }
        return false;
    }
    /**
     * Annule l'authentification et réinitialise les informations.
     * @return true si l'annulation est effectuée
     */
    public boolean abort() {
        succeeded = false;
        pseudo = null;
        return true;
    }
    /**
     * Déconnecte l'utilisateur et vide les principaux du Subject.
     * @return true si la déconnexion est effectuée
     */
    @Override
    public boolean logout() {
        subject.getPrincipals().clear();
        succeeded = false;
        pseudo = null;
        return true;
    }
}
