import java.awt.BorderLayout;
import java.awt.GridLayout;
import java.awt.event.ActionEvent;
import java.io.File;
import java.io.IOException;
import java.util.jar.JarEntry;
import java.util.jar.JarFile;

import javax.swing.JButton;
import javax.swing.JFileChooser;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.border.EmptyBorder;
import javax.swing.filechooser.FileSystemView;

import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;


@SuppressWarnings("serial")
public class JarMethodFinderGUI extends JFrame {

    private JTextField folderField;
    private JTextField methodField;
    private JTextField packageField;
    private JTextField paramField;
    private JTextArea resultArea;

    public JarMethodFinderGUI() {

        setTitle("Jar Method Finder Tool");
        setSize(750, 600);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);

        JPanel panel = new JPanel(new BorderLayout(10, 10));
        panel.setBorder(new EmptyBorder(10, 10, 10, 10));

        JPanel topPanel = new JPanel(new GridLayout(5, 1, 10, 10));

        // Folder selection panel
        JPanel folderPanel = new JPanel(new BorderLayout(5, 5));
        folderField = new JTextField();
        JButton browseButton = new JButton("Browse");
        browseButton.addActionListener(this::browseFolder);
        folderPanel.add(new JLabel("Folder with JAR Files:"), BorderLayout.WEST);
        folderPanel.add(folderField, BorderLayout.CENTER);
        folderPanel.add(browseButton, BorderLayout.EAST);
        topPanel.add(folderPanel);

        // Method name
        JPanel methodPanel = new JPanel(new BorderLayout(5, 5));
        methodField = new JTextField();
        methodPanel.add(new JLabel("Method Name:"), BorderLayout.WEST);
        methodPanel.add(methodField, BorderLayout.CENTER);
        topPanel.add(methodPanel);

        // Package name (optional)
        JPanel packagePanel = new JPanel(new BorderLayout(5, 5));
        packageField = new JTextField();
        packagePanel.add(new JLabel("Package Contains (optional):"), BorderLayout.WEST);
        packagePanel.add(packageField, BorderLayout.CENTER);
        topPanel.add(packagePanel);

        // Method parameters (optional)
        JPanel paramPanel = new JPanel(new BorderLayout(5, 5));
        paramField = new JTextField();
        paramPanel.add(new JLabel("Method Parameters (comma separated, optional):"), BorderLayout.WEST);
        paramPanel.add(paramField, BorderLayout.CENTER);
        topPanel.add(paramPanel);

        // Search button
        JButton searchButton = new JButton("Search");
        searchButton.addActionListener(this::searchMethod);
        topPanel.add(searchButton);

        // Results area
        resultArea = new JTextArea();
        resultArea.setEditable(false);
        JScrollPane scrollPane = new JScrollPane(resultArea);

        panel.add(topPanel, BorderLayout.NORTH);
        panel.add(scrollPane, BorderLayout.CENTER);

        add(panel);
    }

    private void browseFolder(ActionEvent e) {
        JFileChooser chooser = new JFileChooser(FileSystemView.getFileSystemView());
        chooser.setFileSelectionMode(JFileChooser.DIRECTORIES_ONLY);
        int result = chooser.showOpenDialog(this);
        if (result == JFileChooser.APPROVE_OPTION) {
            folderField.setText(chooser.getSelectedFile().getAbsolutePath());
        }
    }

    private void searchMethod(ActionEvent e) {
        String folderPath = folderField.getText().trim();
        String methodName = methodField.getText().trim();
        String pkg = packageField.getText().trim();
        String paramInput = paramField.getText().trim();

        // -------------------------------
        // VALIDATION FIX — ONLY ONE MUST BE ENTERED
        // -------------------------------
        if (folderPath.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Please select a folder.");
            return;
        }

        boolean nothingEntered =
                methodName.isEmpty() &&
                pkg.isEmpty() &&
                (paramInput == null || paramInput.isEmpty());

        if (nothingEntered) {
            JOptionPane.showMessageDialog(this,
                    "Enter at least ONE search filter:\n"
                            + "• Method Name\n"
                            + "• OR Package Contains\n"
                            + "• OR Method Parameters");
            return;
        }

        File folder = new File(folderPath);
        if (!folder.isDirectory()) {
            JOptionPane.showMessageDialog(this, "Invalid folder.");
            return;
        }

        resultArea.setText("Searching...\n");

        String[] params = parseParams(paramInput);

        new Thread(() -> {
            scanFolderRecursive(folder, methodName, pkg, params);

            SwingUtilities.invokeLater(() ->
                    resultArea.append("\nSearch Completed.\n")
            );
        }).start();
    }

    private String[] parseParams(String paramInput) {
        if (paramInput == null || paramInput.isEmpty()) return null;

        String[] raw = paramInput.split(",");
        for (int i = 0; i < raw.length; i++) {
            raw[i] = raw[i].trim();
        }
        return raw;
    }

    private void scanFolderRecursive(File folder, String methodName, String pkg, String[] params) {
        File[] files = folder.listFiles();
        if (files == null) return;

        for (File f : files) {
            if (f.isDirectory()) {
                scanFolderRecursive(f, methodName, pkg, params);
            } else if (f.getName().endsWith(".jar")) {
                scanJar(f, methodName, pkg, params);
            }
        }
    }

    private void scanJar(File jarFile, String methodName, String pkg, String[] params) {
        try (JarFile jar = new JarFile(jarFile)) {
            jar.stream()
                    .filter(entry -> entry.getName().endsWith(".class"))
                    .forEach(entry -> checkClass(jarFile, jar, entry, methodName, pkg, params));
        } catch (IOException ex) {
            ex.printStackTrace();
        }
    }

    private void checkClass(File jarFile, JarFile jar, JarEntry entry,
                            String methodName, String pkgInput, String[] expectedParams) {

        try {
            ClassReader reader = new ClassReader(jar.getInputStream(entry));

            reader.accept(new ClassVisitor(Opcodes.ASM9) {

                String className;

                @Override
                public void visit(int version, int access, String name, String signature,
                                  String superName, String[] interfaces) {
                    className = name.replace("/", ".");
                }

                @Override
                public MethodVisitor visitMethod(int access, String name,
                                                 String desc, String signature,
                                                 String[] exceptions) {

                    boolean matchMethod = methodName.isEmpty() || name.equals(methodName);
                    boolean matchPkg = pkgInput.isEmpty()
                            || className.toLowerCase().contains(pkgInput.toLowerCase());
                    boolean matchParams = matchParameters(desc, expectedParams);

                    boolean searchedSomething =
                            !methodName.isEmpty() ||
                            !pkgInput.isEmpty() ||
                            expectedParams != null;

                    if (searchedSomething && matchMethod && matchPkg && matchParams) {
                        SwingUtilities.invokeLater(() ->
                                resultArea.append(
                                        "FOUND METHOD\n" +
                                                "  Method: " + name + "\n" +
                                                "  Class : " + className + "\n" +
                                                "  JAR   : " + jarFile.getAbsolutePath() + "\n" +
                                                "------------------------------------------\n"
                                )
                        );
                    }

                    return super.visitMethod(access, name, desc, signature, exceptions);
                }
            }, 0);

        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    private boolean matchParameters(String descriptor, String[] expectedParams) {

        if (expectedParams == null) return true;

        org.objectweb.asm.Type[] argTypes = org.objectweb.asm.Type.getArgumentTypes(descriptor);


        if (argTypes.length != expectedParams.length) return false;

        for (int i = 0; i < argTypes.length; i++) {
            String actual = argTypes[i].getClassName();
            String expected = expectedParams[i];

            if (!actual.equalsIgnoreCase(expected) &&
                    !actual.toLowerCase().contains(expected.toLowerCase())) {
                return false;
            }
        }

        return true;
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() ->
                new JarMethodFinderGUI().setVisible(true)
        );
    }
}
