package com.ServerShop.app.threads;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;
import javax.xml.XMLConstants;
import javax.xml.transform.OutputKeys;
import javax.xml.transform.Transformer;
import javax.xml.transform.TransformerFactory;
import javax.xml.transform.dom.DOMSource;
import javax.xml.transform.stream.StreamResult;
import java.io.File;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.function.Consumer;

/**
 * Thread 2 of the report pipeline.
 * Waits until thread 1 loads the data, edits lead and contract statuses
 * and writes the edited XML file used by the report threads.
 */
public final class XmlEditTask implements Runnable {

    /**
     * Logger of the editing stage.
     * DEBUG - received document and each status change, INFO - edited file written,
     * WARN - skipped invalid dates and interruption, ERROR - write failures.
     */
    private static final Logger LOG = LogManager.getLogger(XmlEditTask.class);

    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd.MM.yyyy");

    private final PipelineMonitor monitor;
    private final File editedFile;
    private final Consumer<String> log;

    public XmlEditTask(PipelineMonitor monitor, File editedFile, Consumer<String> log) {
        this.monitor = monitor;
        this.editedFile = editedFile;
        this.log = log;
    }

    @Override
    public void run() {
        String name = Thread.currentThread().getName();
        try {
            log.accept(name + ": ожидает загрузку данных (wait)");
            LOG.debug("Поток 2: ожидание загрузки данных (wait)");
            Document document = monitor.awaitLoaded();
            log.accept(name + ": данные получены, редактирование");
            LOG.debug("Поток 2: документ получен, начало редактирования");

            int changedLeads = 0;
            NodeList leads = document.getElementsByTagName("lead");
            for (int i = 0; i < leads.getLength(); i++) {
                Element lead = (Element) leads.item(i);
                if ("ЗАИНТЕРЕСОВАН".equals(childText(lead, "status"))) {
                    setChildText(lead, "status", "ПЕРЕГОВОРЫ");
                    changedLeads++;
                    LOG.debug("Лид ID=" + lead.getAttribute("id") + ": статус ЗАИНТЕРЕСОВАН -> ПЕРЕГОВОРЫ");
                }
            }

            int changedContracts = 0;
            LocalDate today = LocalDate.now();
            NodeList contracts = document.getElementsByTagName("contract");
            for (int i = 0; i < contracts.getLength(); i++) {
                Element contract = (Element) contracts.item(i);
                String due = childText(contract, "dueDate");
                if (due.isEmpty()) continue;
                try {
                    if (LocalDate.parse(due, DATE).isBefore(today)
                            && !"ЗАВЕРШЕН".equals(childText(contract, "status"))) {
                        setChildText(contract, "status", "ЗАВЕРШЕН");
                        changedContracts++;
                        LOG.debug("Контракт ID=" + contract.getAttribute("id") + ": срок истёк, статус -> ЗАВЕРШЕН");
                    }
                } catch (DateTimeParseException ignored) {
                    LOG.warn("Контракт ID=" + contract.getAttribute("id") + ": некорректная дата '" + due + "', изменение пропущено");
                }
            }

            document.getDocumentElement().setAttribute("edited", "true");
            log.accept(name + ": изменено лидов=" + changedLeads + ", контрактов=" + changedContracts);
            LOG.info("Поток 2: изменено лидов=" + changedLeads + ", контрактов=" + changedContracts);
            Thread.sleep(600);

            TransformerFactory factory = TransformerFactory.newInstance();
            factory.setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true);
            Transformer transformer = factory.newTransformer();
            transformer.setOutputProperty(OutputKeys.INDENT, "yes");
            transformer.setOutputProperty(OutputKeys.ENCODING, "UTF-8");
            transformer.transform(new DOMSource(document), new StreamResult(editedFile));
            log.accept(name + ": отредактированный XML сохранён — " + editedFile.getName());
            LOG.info("Поток 2: отредактированный XML сохранён — " + editedFile.getName());

            monitor.completeEdit();
            log.accept(name + ": сигнал потоку 3 (notifyAll)");
            LOG.info("Поток 2: сигнал отчётным потокам (notifyAll)");
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            monitor.fail();
            log.accept(name + ": прерван");
            LOG.warn("Поток 2 прерван");
        } catch (Exception e) {
            monitor.fail();
            log.accept(name + ": ошибка — " + e.getMessage());
            LOG.error("Поток 2: ошибка редактирования XML", e);
        }
    }

    private static String childText(Element parent, String tag) {
        NodeList list = parent.getElementsByTagName(tag);
        return list.getLength() == 0 ? "" : list.item(0).getTextContent().trim();
    }

    private static void setChildText(Element parent, String tag, String value) {
        NodeList list = parent.getElementsByTagName(tag);
        if (list.getLength() > 0) {
            list.item(0).setTextContent(value);
        }
    }
}