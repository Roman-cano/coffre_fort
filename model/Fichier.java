package model;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
/**
 * Gère les opérations sur les fichiers des utilisateurs :
 * consultation, lecture, enregistrement et suppression.
 */
public class Fichier implements FichierInterface {
    private static final long TAILLE_MAX = 10L * 1024 * 1024;
    /**
     * Liste les fichiers d'un utilisateur.
     * @param utilisateur utilisateur concerné
     * @return tableau des fichiers du dossier utilisateur
     */
    @Override
    public File[] list(Utilisateur utilisateur){
        File dossier = new File("utilisateur/" + utilisateur.getName());
        File[] contenu = dossier.listFiles();

        return contenu;

    }

    /**
     * Vérifie si un fichier respecte la taille maximale.
     * @param fichier fichier à vérifier
     * @return true si sa taille est inférieure à 10 Mo
     */
    @Override
    public boolean verifierTailleFichier(File fichier){
        return fichier.length() < TAILLE_MAX;
    }
    /**
     * Vérifie la taille d'un contenu en octets.
     * @param contenu contenu à vérifier
     * @return true si sa taille est inférieure à 10 Mo
     */
    public boolean verifierTailleContenu(byte[] contenu) {
        return contenu.length < TAILLE_MAX;
    }


    /**
     * Convertit plusieurs fichiers en tableaux d'octets.
     * @param fichiers fichiers à convertir
     * @return tableau contenant le contenu de chaque fichier
     * @throws IOException en cas d'erreur de lecture
     */
    public byte[][] convertirFichiersVersBytes(File[] fichiers) throws IOException {

        byte[][] contenus = new byte[fichiers.length][];

        for (int i = 0; i < fichiers.length; i++) {
            contenus[i] = Files.readAllBytes(fichiers[i].toPath());
        }

        return contenus;
    }
    /**
     * Convertit un fichier en tableau d'octets.
     * @param fichier fichier à convertir
     * @return contenu du fichier en octets
     * @throws IOException en cas d'erreur de lecture
     */
    @Override
    public byte[] convertirFichierVersByte(File fichier) throws IOException {
        return Files.readAllBytes(fichier.toPath());

    }



    /**
     * Enregistre un fichier dans le dossier de l'utilisateur.
     * @param contenu contenu du fichier
     * @param nom nom du fichier
     * @param utilisateur propriétaire du fichier
     * @return fichier enregistré
     * @throws IOException en cas d'erreur d'écriture
     */
    @Override
    public File enregistrer(byte[] contenu, String nom, Utilisateur utilisateur) throws IOException {

        File dossier = new File("utilisateur/" + utilisateur.getName());

        if (!dossier.exists() && !dossier.mkdirs()) {
            throw new IOException("Impossible de créer le dossier utilisateur");
        }

        File fichier = new File(dossier, nom);

        Files.write(fichier.toPath(), contenu);

        return fichier;
    }

    /**
     * Supprime un fichier du dossier de l'utilisateur.
     * @param nom nom du fichier à supprimer
     * @param utilisateur propriétaire du fichier
     * @return fichier supprimé
     * @throws IOException si le fichier n'existe pas ou ne peut pas être supprimé
     */
    @Override
    public File supprimer(String nom, Utilisateur utilisateur) throws IOException {

        File dossier = new File("utilisateur/" + utilisateur.getName());

        File fichier = new File(dossier, nom);

        if (!fichier.exists()) {
            throw new IOException("Le fichier n'existe pas");
        }

        if (!fichier.isFile()) {
            throw new IOException("Ce n'est pas un fichier");
        }

        Files.delete(fichier.toPath());

        return fichier;
    }




}
