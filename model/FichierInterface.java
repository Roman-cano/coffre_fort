package model;
import java.io.File;
import java.io.IOException;
import java.util.List;

public interface FichierInterface {

    public File[] list(Utilisateur utilisateur);



    public File enregistrer(byte[] contenu, String nom, Utilisateur utilisateur) throws IOException;

    public byte[] convertirFichierVersByte(File fichier) throws IOException;

    public File supprimer(String nom, Utilisateur utilisateur) throws IOException;


    public boolean verifierTailleFichier(File fichier);
}