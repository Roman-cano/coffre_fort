package model;
import javax.security.auth.Subject;
import java.security.Principal;
/**
 * Représente un utilisateur authentifié dans le système JAAS.
 * Implémente Principal pour identifier l'utilisateur dans un Subject.
 */
public class Utilisateur implements Principal {
    /** Nom de l'utilisateur. */
    private String name;
    /**
     * Crée un utilisateur avec son nom.
     * @param name nom de l'utilisateur
     */
    public Utilisateur(String name){
        this.name = name;
    }
    /**
     * Modifie le nom de l'utilisateur.
     * @param name nouveau nom
     */
   public void setName(String name) {
        this.name = name;
   }
    /**
     * Retourne le nom de l'utilisateur.
     * @return nom de l'utilisateur
     */
    @Override
    public String getName() {
        return this.name;
    }
    /**
     * Vérifie si cet utilisateur est impliqué dans un Subject.
     * @param subject sujet à vérifier
     * @return true si cet utilisateur est impliqué dans le Subject
     */
    @Override
    public boolean implies(Subject subject) {
        return Principal.super.implies(subject);
    }
}
