package graphic;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.io.File;
import java.util.ArrayList;
import java.util.List;

import javax.swing.DefaultListModel;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JLabel;
import javax.swing.ListSelectionModel;
import javax.swing.SwingConstants;

/**
 * Modale de navigation dans le système de fichiers.
 * Permet à l'utilisateur de parcourir les dossiers et sélectionner un fichier.
 */
public class    FileBrowserDialog extends JDialog {

    private File currentDirectory;
    private String selectedFilePath;
    private final DefaultListModel<String> listModel;
    private final JList<String> fileList;
    private final JLabel pathLabel;
    private List<File> items;

    public FileBrowserDialog(JFrame parent) {
        super(parent, "Sélectionner un fichier", true);
        this.selectedFilePath = null;
        this.currentDirectory = new File(System.getProperty("user.home"));
        this.items = new ArrayList<>();

        setLayout(new BorderLayout());

        // En-tête : chemin courant
        pathLabel = new JLabel(currentDirectory.getAbsolutePath(), SwingConstants.LEFT);
        pathLabel.setBorder(javax.swing.BorderFactory.createEmptyBorder(8, 10, 8, 10));
        add(pathLabel, BorderLayout.NORTH);

        // Liste des fichiers/dossiers
        listModel = new DefaultListModel<>();
        fileList = new JList<>(listModel);
        fileList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        add(new JScrollPane(fileList), BorderLayout.CENTER);

        // Double-clic pour entrer dans un dossier ou sélectionner un fichier
        fileList.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override
            public void mouseClicked(java.awt.event.MouseEvent e) {
                if (e.getClickCount() == 2) {
                    handleSelection();
                }
            }
        });

        // Panneau de boutons
        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT));

        JButton parentBtn = new JButton("⬆ Dossier parent");
        parentBtn.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                File parent = currentDirectory.getParentFile();
                if (parent != null) {
                    currentDirectory = parent;
                    refreshList();
                }
            }
        });

        JButton selectBtn = new JButton("Sélectionner");
        selectBtn.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                handleSelection();
            }
        });

        JButton cancelBtn = new JButton("Annuler");
        cancelBtn.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                selectedFilePath = null;
                dispose();
            }
        });

        buttonPanel.add(parentBtn);
        buttonPanel.add(selectBtn);
        buttonPanel.add(cancelBtn);
        add(buttonPanel, BorderLayout.SOUTH);

        refreshList();
        setSize(500, 450);
        setLocationRelativeTo(parent);
    }

    /**
     * Ouvre la modale et retourne le chemin du fichier sélectionné, ou null si annulé.
     */
    public String showAndSelect() {
        setVisible(true);
        return selectedFilePath;
    }

    private void handleSelection() {
        int index = fileList.getSelectedIndex();
        if (index < 0) return;

        File selected = items.get(index);

        if (selected.isDirectory()) {
            currentDirectory = selected;
            refreshList();
        } else {
            selectedFilePath = selected.getAbsolutePath();
            dispose();
        }
    }

    private void refreshList() {
        pathLabel.setText(currentDirectory.getAbsolutePath());
        listModel.clear();
        items.clear();

        File[] children = currentDirectory.listFiles();
        if (children == null) return;

        List<File> dirs = new ArrayList<>();
        List<File> files = new ArrayList<>();

        for (File child : children) {
            if (child.isDirectory()) dirs.add(child);
            else files.add(child);
        }

        dirs.sort((a, b) -> a.getName().compareToIgnoreCase(b.getName()));
        files.sort((a, b) -> a.getName().compareToIgnoreCase(b.getName()));

        items.addAll(dirs);
        items.addAll(files);

        for (File item : items) {
            String prefix = item.isDirectory() ? "📁 " : "📄 ";
            listModel.addElement(prefix + item.getName());
        }
    }
}