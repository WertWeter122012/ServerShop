package com.ServerShop.app.threads;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;
import javax.xml.parsers.DocumentBuilderFactory;
import java.io.File;
import java.util.function.Consumer;

/**
 * Thread 1 of the report pipeline.
 * Loads data from the source XML file, shows it in the log
 * and signals thread 2 through the shared monitor.
 */
public final class XmlLoadTask implements Runnable {

    /**
     * Logger of the loading stage.
     * DEBUG - file reading and per-record trace, INFO - load summary and hand-off,
     * WARN - interruption, ERROR - parse failures with stack trace.
     */
    private static final Logger LOG = LogManager.getLogger(XmlLoadTask.class);

    private final File source;
    private final PipelineMonitor monitor;
    private final Consumer<String> log;

    public XmlLoadTask(File source, PipelineMonitor monitor, Consumer<String> log) {
        this.source = source;
        this.monitor = monitor;
        this.log = log;
    }

    @Override
    public void run() {
        String name = Thread.currentThread().getName();
        try {
            log.accept(name + ": чтение файла " + source.getName());
            LOG.debug("Поток 1: чтение файла " + source.getName());
            DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
            factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
            Document document = factory.newDocumentBuilder().parse(source);
            Element root = document.getDocumentElement();
            if (!"serverShopData".equals(root.getTagName())) {
                throw new IllegalArgumentException("Ожидается файл <serverShopData>.");
            }
            NodeList clients = root.getElementsByTagName("client");
            NodeList equipment = root.getElementsByTagName("item");
            NodeList leads = root.getElementsByTagName("lead");
            NodeList contracts = root.getElementsByTagName("contract");
            log.accept(name + ": загружено клиентов=" + clients.getLength()
                    + ", оборудования=" + equipment.getLength()
                    + ", лидов=" + leads.getLength()
                    + ", контрактов=" + contracts.getLength());
            LOG.info("Поток 1: загружено клиентов=" + clients.getLength()
                    + ", оборудования=" + equipment.getLength()
                    + ", лидов=" + leads.getLength()
                    + ", контрактов=" + contracts.getLength());
            for (int i = 0; i < clients.getLength(); i++) {
                Element client = (Element) clients.item(i);
                log.accept(name + ":   клиент ID=" + client.getAttribute("id")
                        + " — " + childText(client, "nameCompany"));
                LOG.debug("Поток 1: клиент ID=" + client.getAttribute("id")
                        + " — " + childText(client, "nameCompany"));
            }
            Thread.sleep(600);
            monitor.completeLoad(document);
            log.accept(name + ": данные загружены, сигнал потоку 2 (notifyAll)");
            LOG.info("Поток 1: данные переданы потоку 2 (notifyAll)");
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            monitor.fail();
            log.accept(name + ": прерван");
            LOG.warn("Поток 1 прерван");
        } catch (Exception e) {
            monitor.fail();
            log.accept(name + ": ошибка — " + e.getMessage());
            LOG.error("Поток 1: ошибка загрузки XML", e);
        }
    }

    private static String childText(Element parent, String tag) {
        NodeList list = parent.getElementsByTagName(tag);
        return list.getLength() == 0 ? "" : list.item(0).getTextContent().trim();
    }
}