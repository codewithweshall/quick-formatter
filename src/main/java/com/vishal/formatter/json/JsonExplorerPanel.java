package com.vishal.formatter.json;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import com.google.gson.JsonSyntaxException;
import com.intellij.openapi.application.ApplicationManager;
import com.intellij.openapi.fileEditor.FileEditorManager;
import com.intellij.openapi.fileEditor.FileEditorManagerListener;
import com.intellij.openapi.fileEditor.TextEditor;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.ui.ComboBox;
import com.intellij.openapi.ui.Messages;
import com.intellij.openapi.vfs.VirtualFile;
import com.intellij.ui.JBColor;
import com.intellij.ui.components.JBLabel;
import com.intellij.ui.components.JBScrollPane;
import com.intellij.util.ui.JBUI;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import javax.swing.*;
import javax.swing.border.TitledBorder;
import java.awt.*;
import java.awt.datatransfer.StringSelection;

public class JsonExplorerPanel {

    private final Project project;
    @Nullable private volatile JsonPathResolver.PathInfo lastPathInfo;

    private final JPanel  root;
    private final JLabel  currentPathLabel;
    private final JButton copyPathButton;

    private final DefaultListModel<String> ancestorModel   = new DefaultListModel<>();
    private final DefaultListModel<String> descendantModel = new DefaultListModel<>();
    private final JList<String>            ancestorList    = new JList<>(ancestorModel);
    private final JList<String>            descendantList  = new JList<>(descendantModel);

    private final JTextField       classNameField  = new JTextField("MyModel", 16);
    private final JTextField       packageField    = new JTextField("com.example.model", 16);
    private final ComboBox<String> langCombo       = new ComboBox<>(new String[]{"Java", "Kotlin"});
    private final JTextArea        codePreviewArea = new JTextArea(8, 30);
    private final JButton          previewButton   = new JButton("Preview");
    private final JButton          generateButton  = new JButton("Generate File");
    private final JButton          copyCodeButton  = new JButton("Copy Code");

    public JsonExplorerPanel(@NotNull Project project) {
        this.project = project;

        // ── Current path ──────────────────────────────────────────────────────
        currentPathLabel = new JBLabel("<html><i>Move caret inside a .json file</i></html>");
        currentPathLabel.setForeground(JBColor.GRAY);
        copyPathButton = new JButton("Copy");
        copyPathButton.setEnabled(false);
        copyPathButton.addActionListener(e -> copyToClipboard(currentPathLabel.getText()));

        JPanel pathRow = new JPanel(new BorderLayout(4, 0));
        pathRow.setBorder(titledBorder("📍 Current Path"));
        pathRow.add(currentPathLabel, BorderLayout.CENTER);
        pathRow.add(copyPathButton,   BorderLayout.EAST);

        // ── Ancestor list ─────────────────────────────────────────────────────
        ancestorList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        ancestorList.setCellRenderer(new PathCellRenderer());
        ancestorList.setVisibleRowCount(4);

        JPanel ancestorPanel = new JPanel(new BorderLayout());
        ancestorPanel.setBorder(titledBorder("▲ Parent Hierarchy"));
        ancestorPanel.add(new JBScrollPane(ancestorList), BorderLayout.CENTER);

        // ── Descendant list ───────────────────────────────────────────────────
        descendantList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        descendantList.setCellRenderer(new PathCellRenderer());
        descendantList.setVisibleRowCount(4);

        JPanel descendantPanel = new JPanel(new BorderLayout());
        descendantPanel.setBorder(titledBorder("▼ Child Hierarchy"));
        descendantPanel.add(new JBScrollPane(descendantList), BorderLayout.CENTER);

        // ── Top section: stack path + ancestor + descendant in a GridLayout ───
        // GridLayout gives each row a FIXED equal share of space — it never
        // collapses rows to zero, which is the core BoxLayout bug we had before.
        JPanel hierarchyPanel = new JPanel(new GridLayout(3, 1, 0, 4));
        hierarchyPanel.setBorder(JBUI.Borders.empty(4));
        hierarchyPanel.add(pathRow);
        hierarchyPanel.add(ancestorPanel);
        hierarchyPanel.add(descendantPanel);

        // ── POJO generator ────────────────────────────────────────────────────
        JPanel pojoPanel = new JPanel(new GridBagLayout());
        pojoPanel.setBorder(titledBorder("⚙ Generate POJO"));
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets  = JBUI.insets(2, 4);
        gbc.fill    = GridBagConstraints.HORIZONTAL;
        gbc.weightx = 0;

        gbc.gridx = 0; gbc.gridy = 0; pojoPanel.add(new JBLabel("Class Name:"), gbc);
        gbc.gridx = 1; gbc.weightx = 1; pojoPanel.add(classNameField, gbc);

        gbc.gridx = 0; gbc.gridy = 1; gbc.weightx = 0; pojoPanel.add(new JBLabel("Package:"), gbc);
        gbc.gridx = 1; gbc.weightx = 1; pojoPanel.add(packageField, gbc);

        gbc.gridx = 0; gbc.gridy = 2; gbc.weightx = 0; pojoPanel.add(new JBLabel("Language:"), gbc);
        gbc.gridx = 1; gbc.weightx = 1; pojoPanel.add(langCombo, gbc);

        JPanel btnRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 4, 0));
        previewButton.addActionListener(e -> showPreview());
        generateButton.addActionListener(e -> generateAndWriteFile());
        btnRow.add(previewButton);
        btnRow.add(generateButton);
        gbc.gridx = 0; gbc.gridy = 3; gbc.gridwidth = 2; gbc.weightx = 1;
        pojoPanel.add(btnRow, gbc);

        codePreviewArea.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 11));
        codePreviewArea.setEditable(false);
        codePreviewArea.setText("// Click Preview to see generated code.");
        JBScrollPane codeScroll = new JBScrollPane(codePreviewArea);

        gbc.gridy = 4; gbc.weighty = 1; gbc.fill = GridBagConstraints.BOTH;
        pojoPanel.add(codeScroll, gbc);

        copyCodeButton.setEnabled(false);
        copyCodeButton.addActionListener(e -> copyToClipboard(codePreviewArea.getText()));
        gbc.gridy = 5; gbc.weighty = 0; gbc.fill = GridBagConstraints.NONE;
        gbc.anchor = GridBagConstraints.WEST;
        pojoPanel.add(copyCodeButton, gbc);

        // ── Root: JSplitPane so both halves always get real height ────────────
        // This is the definitive fix: JSplitPane guarantees both components
        // get allocated screen space. No layout manager collapses either side.
        JSplitPane split = new JSplitPane(JSplitPane.VERTICAL_SPLIT, hierarchyPanel, pojoPanel);
        split.setResizeWeight(0.5);
        split.setDividerSize(5);
        split.setBorder(null);
        split.setContinuousLayout(true);

        root = new JPanel(new BorderLayout());
        root.add(split, BorderLayout.CENTER);

        project.getMessageBus().connect()
               .subscribe(FileEditorManagerListener.FILE_EDITOR_MANAGER,
                       new FileEditorManagerListener() {
                           @Override
                           public void fileOpened(@NotNull FileEditorManager src,
                                                  @NotNull VirtualFile file) {
                               if (!"json".equalsIgnoreCase(file.getExtension())) {
                                   resetPathDisplay();
                               }
                           }
                       });
    }

    // ── Public API ────────────────────────────────────────────────────────────

    public void updatePathInfo(@NotNull JsonPathResolver.PathInfo info) {
        lastPathInfo = info;

        ApplicationManager.getApplication().invokeLater(() -> {
            if (info.isEmpty()) {
                resetPathDisplay();
                return;
            }

            currentPathLabel.setText("<html><b>" + escapeHtml(info.fullPath) + "</b></html>");
            currentPathLabel.setForeground(JBColor.foreground());
            copyPathButton.setEnabled(true);

            ancestorModel.clear();
            for (String a : info.ancestors) ancestorModel.addElement(a);
            if (!info.ancestors.isEmpty()) {
                ancestorList.ensureIndexIsVisible(info.ancestors.size() - 1);
            }

            descendantModel.clear();
            for (String d : info.descendants) descendantModel.addElement(d);

            // Force the lists to repaint — IntelliJ tool windows need this
            // explicitly; DefaultListModel events alone are not enough.
            ancestorList.revalidate();
            ancestorList.repaint();
            descendantList.revalidate();
            descendantList.repaint();
        });
    }

    @NotNull
    public JPanel getRoot() { return root; }

    // ── POJO ─────────────────────────────────────────────────────────────────

    private void showPreview() {
        String code = buildPojoCode();
        if (code == null) return;
        codePreviewArea.setText(code);
        codePreviewArea.setCaretPosition(0);
        copyCodeButton.setEnabled(true);
    }

    private void generateAndWriteFile() {
        String code = buildPojoCode();
        if (code == null) return;
        codePreviewArea.setText(code);
        codePreviewArea.setCaretPosition(0);
        copyCodeButton.setEnabled(true);
        String lang = langCombo.getSelectedItem() != null ? (String) langCombo.getSelectedItem() : "Java";
        PojoFileWriter.write(project,
                sanitized(packageField.getText(), "com.example.model"),
                sanitized(classNameField.getText(), "MyModel"),
                code, lang);
    }

    @Nullable
    private String buildPojoCode() {
        String jsonText = getActiveEditorJson();
        if (jsonText == null || jsonText.isBlank()) {
            Messages.showWarningDialog(project, "No JSON content in active editor.", "POJO Generation");
            return null;
        }
        JsonElement rootEl;
        try {
            rootEl = JsonParser.parseString(jsonText);
        } catch (JsonSyntaxException e) {
            Messages.showErrorDialog(project, "Invalid JSON:\n" + e.getMessage(), "Invalid JSON");
            return null;
        }
        JsonPathResolver.PathInfo info = lastPathInfo;
        if (info != null && info.selectedElement != null
                && (info.selectedElement.isJsonObject() || info.selectedElement.isJsonArray())) {
            rootEl = info.selectedElement;
        }
        String lang = (String) langCombo.getSelectedItem();
        return "Kotlin".equalsIgnoreCase(lang)
                ? PojoGenerator.generateKotlin(rootEl,
                        sanitized(classNameField.getText(), "MyModel"),
                        sanitized(packageField.getText(), "com.example.model"))
                : PojoGenerator.generateJava(rootEl,
                        sanitized(classNameField.getText(), "MyModel"),
                        sanitized(packageField.getText(), "com.example.model"));
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    @Nullable
    private String getActiveEditorJson() {
        com.intellij.openapi.fileEditor.FileEditor[] eds =
                FileEditorManager.getInstance(project).getSelectedEditors();
        if (eds.length == 0 || !(eds[0] instanceof TextEditor)) return null;
        return ((TextEditor) eds[0]).getEditor().getDocument().getText().trim();
    }

    private void resetPathDisplay() {
        ApplicationManager.getApplication().invokeLater(() -> {
            currentPathLabel.setText("<html><i>Move caret inside a .json file</i></html>");
            currentPathLabel.setForeground(JBColor.GRAY);
            copyPathButton.setEnabled(false);
            ancestorModel.clear();
            descendantModel.clear();
            ancestorList.revalidate();
            ancestorList.repaint();
            descendantList.revalidate();
            descendantList.repaint();
        });
    }

    private static void copyToClipboard(@NotNull String text) {
        Toolkit.getDefaultToolkit().getSystemClipboard()
               .setContents(new StringSelection(text), null);
    }

    @NotNull
    private static String sanitized(@NotNull String v, @NotNull String fallback) {
        String t = v.trim();
        return t.isEmpty() ? fallback : t;
    }

    private static String escapeHtml(@NotNull String s) {
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }

    private static TitledBorder titledBorder(@NotNull String title) {
        return BorderFactory.createTitledBorder(BorderFactory.createEtchedBorder(), title);
    }

    private static class PathCellRenderer extends DefaultListCellRenderer {
        @Override
        public Component getListCellRendererComponent(JList<?> list, Object value,
                int index, boolean isSelected, boolean cellHasFocus) {
            JLabel lbl = (JLabel) super.getListCellRendererComponent(
                    list, value, index, isSelected, cellHasFocus);
            if (value instanceof String path) {
                int split = Math.max(path.lastIndexOf('.'), path.lastIndexOf('['));
                if (split >= 0) {
                    lbl.setText("<html><font color='gray'>"
                            + escapeHtml(path.substring(0, split + 1))
                            + "</font><b>"
                            + escapeHtml(path.substring(split + 1))
                            + "</b></html>");
                } else {
                    lbl.setText("<html><b>" + escapeHtml(path) + "</b></html>");
                }
            }
            return lbl;
        }
    }
}
