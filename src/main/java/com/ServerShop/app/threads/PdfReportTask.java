package com.ServerShop.app.threads;

import com.ServerShop.app.service.PdfExportService;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;
import javax.xml.parsers.DocumentBuilderFactory;
import java.io.File;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/**
 * Thread 4 of the report pipeline.
 * Waits until thread 2 writes the edited XML file, then builds a PDF report
 * from that file using the lab-7 PdfExportService table style.
 * Runs in parallel with the HTML report thread (both depend only on stage 2).
 */
public final class PdfReportTask implements Runnable {

    /**
     * Logger of the PDF report stage.
     * DEBUG - waiting and report building, INFO - report file saved,
     * WARN - interruption, ERROR - build failures with stack trace.
     */
    private static final Logger LOG = LogManager.getLogger(PdfReportTask.class);

    private final PipelineMonitor monitor;
    private final File editedFile;
    private final File pdfFile;
    private final Consumer<String> log;

    public PdfReportTask(PipelineMonitor monitor, File editedFile, File pdfFile, Consumer<String> log) {
        this.monitor = monitor;
        this.editedFile = editedFile;
        this.pdfFile = pdfFile;
        this.log = log;
    }

    @Override
    public void run() {
        String name = Thread.currentThread().getName();
        try {
            log.accept(name + ": ожидает отредактированный XML (wait)");
            LOG.debug("Поток 4: ожидание отредактированного XML (wait)");
            monitor.awaitEdited();
            log.accept(name + ": строит PDF-отчёт из " + editedFile.getName());
            LOG.debug("Поток 4: построение PDF из " + editedFile.getName());

            DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
            factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
            Document document = factory.newDocumentBuilder().parse(editedFile);

            List<PdfExportService.ReportTable> tables = collectTables(document);
            Thread.sleep(600);
            PdfExportService.writeReport("Отчёт (PDF)", tables, pdfFile);
            log.accept(name + ": PDF-отчёт сохранён — " + pdfFile.getAbsolutePath());
            LOG.info("Поток 4: PDF-отчёт сохранён — " + pdfFile.getAbsolutePath());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            monitor.fail();
            log.accept(name + ": прерван");
            LOG.warn("Поток 4 прерван");
        } catch (Exception e) {
            monitor.fail();
            log.accept(name + ": ошибка — " + e.getMessage());
            LOG.error("Поток 4: ошибка построения PDF", e);
        }
    }

    private static List<PdfExportService.ReportTable> collectTables(Document document) {
        List<PdfExportService.ReportTable> tables = new ArrayList<>();

        Map<Integer, String> clientNames = new HashMap<>();
        List<List<String>> clientRows = new ArrayList<>();
        NodeList clients = document.getElementsByTagName("client");
        for (int i = 0; i < clients.getLength(); i++) {
            Element el = (Element) clients.item(i);
            int id = Integer.parseInt(el.getAttribute("id"));
            String company = childText(el, "nameCompany");
            clientNames.put(id, company);
            clientRows.add(List.of(String.valueOf(id), company, childText(el, "contactName"), childText(el, "phone")));
        }
        tables.add(new PdfExportService.ReportTable("Клиенты",
                List.of("ID", "Компания", "Контактное лицо", "Телефон"), clientRows));

        Map<Integer, String> equipmentNames = new HashMap<>();
        Map<Integer, Double> equipmentPrices = new HashMap<>();
        List<List<String>> equipmentRows = new ArrayList<>();
        NodeList equipment = document.getElementsByTagName("item");
        for (int i = 0; i < equipment.getLength(); i++) {
            Element el = (Element) equipment.item(i);
            int id = Integer.parseInt(el.getAttribute("id"));
            String eqName = childText(el, "name");
            double price = Double.parseDouble(childText(el, "basePrice"));
            equipmentNames.put(id, eqName);
            equipmentPrices.put(id, price);
            equipmentRows.add(List.of(String.valueOf(id), eqName, childText(el, "category"), String.format("%.2f", price)));
        }
        tables.add(new PdfExportService.ReportTable("Оборудование",
                List.of("ID", "Название", "Категория", "Цена"), equipmentRows));

        List<List<String>> leadRows = new ArrayList<>();
        NodeList leads = document.getElementsByTagName("lead");
        for (int i = 0; i < leads.getLength(); i++) {
            Element el = (Element) leads.item(i);
            leadRows.add(List.of(el.getAttribute("id"), childText(el, "nameCompany"),
                    childText(el, "contactName"), childText(el, "phone"), childText(el, "status")));
        }
        tables.add(new PdfExportService.ReportTable("Лиды",
                List.of("ID", "Компания", "Контакт", "Телефон", "Статус"), leadRows));

        List<List<String>> contractRows = new ArrayList<>();
        List<List<String>> itemRows = new ArrayList<>();
        NodeList contracts = document.getElementsByTagName("contract");
        for (int i = 0; i < contracts.getLength(); i++) {
            Element el = (Element) contracts.item(i);
            String contractId = el.getAttribute("id");
            String clientIdText = childText(el, "clientId");
            int clientId = clientIdText.isEmpty() ? 0 : Integer.parseInt(clientIdText);
            String due = childText(el, "dueDate");
            NodeList items = el.getElementsByTagName("contractItem");
            double total = 0;
            for (int j = 0; j < items.getLength(); j++) {
                Element item = (Element) items.item(j);
                String eqIdText = childText(item, "equipmentId");
                int eqId = eqIdText.isEmpty() ? 0 : Integer.parseInt(eqIdText);
                int quantity = Integer.parseInt(childText(item, "quantity"));
                double discount = Double.parseDouble(childText(item, "discount"));
                double sum = equipmentPrices.getOrDefault(eqId, 0.0) * quantity * (1 - discount / 100.0);
                total += sum;
                itemRows.add(List.of(item.getAttribute("id"), contractId,
                        equipmentNames.getOrDefault(eqId, "Не указано"),
                        String.valueOf(quantity), String.format("%.1f", discount), String.format("%.2f", sum)));
            }
            contractRows.add(List.of(contractId, clientNames.getOrDefault(clientId, "Не указан"),
                    childText(el, "signDate"), due.isEmpty() ? "Бессрочно" : due,
                    childText(el, "status"), String.valueOf(items.getLength()), String.format("%.2f", total)));
        }
        tables.add(new PdfExportService.ReportTable("Контракты",
                List.of("ID", "Клиент", "Дата подписания", "Дата окончания", "Статус", "Позиций", "Сумма"), contractRows));
        tables.add(new PdfExportService.ReportTable("Позиции контрактов",
                List.of("ID", "Контракт", "Оборудование", "Количество", "Скидка, %", "Сумма"), itemRows));

        return tables;
    }

    private static String childText(Element parent, String tag) {
        NodeList list = parent.getElementsByTagName(tag);
        return list.getLength() == 0 ? "" : list.item(0).getTextContent().trim();
    }
}