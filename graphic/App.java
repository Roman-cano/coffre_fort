package graphic;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;

import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTabbedPane;

import model.ClientTCP;

public class App extends JFrame {

    private JTabbedPane contentPanel;
    private ClientTCP user;
    private JButton login, signup, put, get, list, delete;
    private JPanel loginPage, safePage;

    public App() {
        super("Coffre-fort numérique");
        user = null;
        contentPanel = new JTabbedPane();
        getContentPane().add(contentPanel);

        // === Onglet de connexion (seul onglet visible au départ) ===
        loginPage = new JPanel(new BorderLayout());
        contentPanel.addTab("Connexion", loginPage);

        JPanel buttonPanel = new JPanel(new FlowLayout());

        login = new JButton("Se connecter");
        login.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                var username = JOptionPane.showInputDialog("Veuillez entrer votre identifiant.");
                if (username == null) return;
                var pw = JOptionPane.showInputDialog("Veuillez entrer votre mot de passe.");
                if (pw == null) return;
                var key = JOptionPane.showInputDialog("Veuillez entrer la clé de chiffrement.");
                if (key == null) return;
                try {
                    user = new ClientTCP(username, pw, key);
                    if (user.connect()) {
                        showSafePage();
                    } else {
                        JOptionPane.showMessageDialog(null, "L'un des champs renseignés est incorrect.");
                    }
                } catch (Exception e2) {
                    JOptionPane.showMessageDialog(null, "Nous sommes désolés mais une erreur est survenue, veuillez réessayer.");
                }
            }
        });

        signup = new JButton("S'inscrire");
        signup.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                var username = JOptionPane.showInputDialog("Veuillez entrer votre identifiant.");
                if (username == null) return;
                var pw = JOptionPane.showInputDialog("Veuillez entrer votre mot de passe.");
                if (pw == null) return;
                try {
                    user = new ClientTCP(username, pw, null);
                    if (user.inscription()) {
                        if (user.connect()) {
                            showSafePage();
                        } else {
                            JOptionPane.showMessageDialog(null,
                                    "Inscription réussie, mais connexion impossible.");
                        }
                    } else {
                        JOptionPane.showMessageDialog(null,
                                "L'inscription a échoué.");
                    }
                } catch (Exception e2) {
                e2.printStackTrace();

                JOptionPane.showMessageDialog(null,
                        "Erreur : " + e2.getMessage());
            }
            }
        });

        buttonPanel.add(login);
        buttonPanel.add(signup);
        loginPage.add(buttonPanel, BorderLayout.CENTER);

        // === Construction du safePage (mais PAS encore ajouté au tabbedPane) ===
        safePage = new JPanel(new BorderLayout());
        safePage.add(new JLabel("Bienvenue dans votre coffre-fort numérique !"), BorderLayout.NORTH);

        JPanel actionPanel = new JPanel(new FlowLayout());

        put = new JButton("Stocker un fichier");
        put.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                var filepath = JOptionPane.showInputDialog("Veuillez entrer le chemin absolu vers le fichier.");
                if (filepath == null) return;
                try {
                    user.put(filepath);
                } catch (Exception e1) {
                    e1.printStackTrace();

                    JOptionPane.showMessageDialog(null,
                            "Erreur : " + e1.getClass().getSimpleName()
                                    + "\n" + e1.getMessage());
                }
            }
        });

        get = new JButton("Récupérer un fichier");
        get.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                var filename = JOptionPane.showInputDialog("Veuillez entrer le nom du fichier recherché.");
                if (filename == null) return;
                try {
                    user.get(filename);
                } catch (Exception e1) {
                    JOptionPane.showMessageDialog(null, "Une erreur est survenue, veuillez réessayer.");
                }
            }
        });

        list = new JButton("Lister les fichiers");
        list.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                try {
                    user.list();
                } catch (Exception e1) {
                    JOptionPane.showMessageDialog(null, "Une erreur est survenue, veuillez réessayer.");
                }
            }
        });

        delete = new JButton("Supprimer un fichier");
        delete.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                var filename = JOptionPane.showInputDialog("Veuillez entrer le nom du fichier à supprimer.");
                if (filename == null) return;
                try {
                    user.delete(filename);
                } catch (Exception e1) {
                    JOptionPane.showMessageDialog(null, "Une erreur est survenue, veuillez réessayer.");
                }
            }
        });

        actionPanel.add(put);
        actionPanel.add(get);
        actionPanel.add(list);
        actionPanel.add(delete);
        safePage.add(actionPanel, BorderLayout.CENTER);

        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setLocationRelativeTo(null);
        setSize(800, 600);
        setVisible(true);
    }

    /**
     * Ajoute l'onglet du coffre-fort et bascule dessus.
     * Appelée uniquement après une authentification réussie.
     */
    private void showSafePage() {
        contentPanel.addTab("Votre coffre-fort", safePage);
        contentPanel.setSelectedComponent(safePage);
    }

    public static void main(String[] args) {
        var test = new App();
    }
}