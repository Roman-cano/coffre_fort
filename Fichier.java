import java.io.File;
import java.io.IOException;
import java.nio.file.Files;

public class Fichier implements FichierInterface {
    private static final long TAILLE_MAX = 10L * 1024 * 1024;
    @Override
    public File[] list(Utilisateur utilisateur){
        File dossier = new File("utilisateur/" + utilisateur.getName());
        File[] contenu = dossier.listFiles();

        return contenu;

    }
    @Override
    public boolean verifierTailleFichier(File fichier){
        return fichier.length() < TAILLE_MAX;
    }

    public boolean verifierTailleContenu(byte[] contenu) {
        return contenu.length < TAILLE_MAX;
    }



    public byte[][] convertirFichiersVersBytes(File[] fichiers) throws IOException {

        byte[][] contenus = new byte[fichiers.length][];

        for (int i = 0; i < fichiers.length; i++) {
            contenus[i] = Files.readAllBytes(fichiers[i].toPath());
        }

        return contenus;
    }

    @Override
    public byte[] convertirFichierVersByte(File fichier) throws IOException {
        return Files.readAllBytes(fichier.toPath());

    }

    @Override
    public File convertirBytesVersFichier(byte[] contenu, String nom, Utilisateur utilisateur) throws IOException {

        File dossier = new File("utilisateur/" + utilisateur.getName());

        if (!dossier.exists() && !dossier.mkdirs()) {
            throw new IOException("Impossible de créer le dossier utilisateur");
        }

        File fichier = new File(dossier, nom);

        Files.write(fichier.toPath(), contenu);

        return fichier;
    }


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
