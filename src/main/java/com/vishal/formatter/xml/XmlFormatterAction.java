package com.vishal.formatter.xml;

import com.intellij.openapi.actionSystem.AnAction;
import com.intellij.openapi.actionSystem.AnActionEvent;
import com.intellij.openapi.actionSystem.CommonDataKeys;
import com.intellij.openapi.command.WriteCommandAction;
import com.intellij.openapi.editor.Editor;
import com.intellij.openapi.ui.Messages;

import org.w3c.dom.Document;
import org.xml.sax.InputSource;
import org.xml.sax.SAXException;

import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.parsers.ParserConfigurationException;

import javax.xml.transform.OutputKeys;
import javax.xml.transform.Transformer;
import javax.xml.transform.TransformerFactory;
import javax.xml.transform.TransformerException;

import javax.xml.transform.dom.DOMSource;
import javax.xml.transform.stream.StreamResult;

import java.io.IOException;
import java.io.StringReader;
import java.io.StringWriter;

import static com.vishal.formatter.utils.FormatterUtility.getErrorMessage;

public class XmlFormatterAction extends AnAction {

    private static final String INDENT_AMOUNT = "4";

    @Override
    public void actionPerformed(AnActionEvent event) {

        Editor editor = event.getData(CommonDataKeys.EDITOR);

        // Check editor
        if (editor == null) {

            Messages.showErrorDialog(
                    "No active editor found.",
                    "Editor Error"
            );

            return;
        }

        String text = editor.getDocument()
                .getText()
                .trim();

        // Check empty content
        if (text.isEmpty()) {

            Messages.showErrorDialog(
                    "XML content is empty.",
                    "Empty Content"
            );

            return;
        }

        try {

            // Format XML
            String formatted = formatXML(text);

            // IntelliJ documents MUST use only '\n'
            String normalized = formatted
                    .replace("\r\n", "\n")
                    .replace("\r", "\n");

            // Update editor safely
            WriteCommandAction.runWriteCommandAction(
                    event.getProject(),
                    () -> editor.getDocument().setText(normalized)
            );

            Messages.showInfoMessage(
                    "XML formatted successfully!",
                    "Success"
            );

        } catch (ParserConfigurationException e) {

            Messages.showErrorDialog(
                    "Parser configuration error:\n"
                            + getErrorMessage(e),
                    "Configuration Error"
            );

        } catch (SAXException e) {

            Messages.showErrorDialog(
                    "Invalid XML:\n"
                            + getErrorMessage(e),
                    "XML Error"
            );

        } catch (TransformerException e) {

            Messages.showErrorDialog(
                    "XML formatting failed:\n"
                            + getErrorMessage(e),
                    "Formatting Error"
            );

        } catch (IOException e) {

            Messages.showErrorDialog(
                    "IO error:\n"
                            + getErrorMessage(e),
                    "IO Error"
            );

        } catch (Exception e) {

            Messages.showErrorDialog(
                    "Unexpected error:\n"
                            + getErrorMessage(e),
                    "Error"
            );
        }
    }

    /**
     * Format XML with proper indentation
     */
    private String formatXML(String xml) throws Exception {

        // Create secure XML factory
        DocumentBuilderFactory factory =
                DocumentBuilderFactory.newInstance();

        factory.setNamespaceAware(true);
        factory.setIgnoringComments(false);
        factory.setIgnoringElementContentWhitespace(true);

        try {

            // Security settings
            factory.setFeature(
                    "http://apache.org/xml/features/nonvalidating/load-external-dtd",
                    false
            );

            factory.setXIncludeAware(false);
            factory.setExpandEntityReferences(false);

        } catch (Exception ignored) {
        }

        // Build parser
        DocumentBuilder builder =
                factory.newDocumentBuilder();

        // Parse XML
        Document document = builder.parse(
                new InputSource(
                        new StringReader(xml)
                )
        );

        document.normalizeDocument();

        // Create transformer
        Transformer transformer =
                TransformerFactory.newInstance()
                        .newTransformer();

        // Formatting options
        transformer.setOutputProperty(
                OutputKeys.INDENT,
                "yes"
        );

        transformer.setOutputProperty(
                OutputKeys.ENCODING,
                "UTF-8"
        );

        transformer.setOutputProperty(
                OutputKeys.OMIT_XML_DECLARATION,
                "yes"
        );

        transformer.setOutputProperty(
                "{http://xml.apache.org/xslt}indent-amount",
                INDENT_AMOUNT
        );

        // Transform XML
        StringWriter writer =
                new StringWriter();

        transformer.transform(
                new DOMSource(document),
                new StreamResult(writer)
        );

        return writer.toString().trim();
    }
}