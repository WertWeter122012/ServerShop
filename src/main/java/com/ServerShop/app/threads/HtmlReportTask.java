package com.ServerShop.app.threads;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;
import javax.xml.parsers.DocumentBuilderFactory;
import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/**
 * Thread 3 of the report pipeline.
 * Waits until thread 2 writes the edited XML file,
 * then builds an HTML report from that file with UTF-8 encoding.
 */
public final class HtmlReportTask implements Runnable {

    /**
     * Logger of the HTML report stage.
     * DEBUG - waiting and report building, INFO - report file saved,
     * WARN - interruption, ERROR - build failures with stack trace.
     */
    private static final Logger LOG = LogManager.getLogger(HtmlReportTask.class);

    private static final DateTimeFormatter TIMESTAMP = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm:ss");

    private final PipelineMonitor monitor;
    private final File editedFile;
    private final File htmlFile;
    private final Consumer<String> log;

    public HtmlReportTask(PipelineMonitor monitor, File editedFile, File htmlFile, Consumer<String> log) {
        this.monitor = monitor;
        this.editedFile = editedFile;
        this.htmlFile = htmlFile;
        this.log = log;
    }

    @Override
    public void run() {
        String name = Thread.currentThread().getName();
        try {
            log.accept(name + ": ожидает отредактированный XML (wait)");
            LOG.debug("Поток 3: ожидание отредактированного XML (wait)");
            monitor.awaitEdited();
            log.accept(name + ": строит HTML-отчёт из " + editedFile.getName());
            LOG.debug("Поток 3: построение HTML из " + editedFile.getName());

            DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
            factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
            Document document = factory.newDocumentBuilder().parse(editedFile);

            Map<Integer, String> clientNames = new HashMap<>();
            List<List<String>> clientRows = new ArrayList<>();
            NodeList clients = document.getElementsByTagName("client");
            for (int i = 0; i < clients.getLength(); i++) {
                Element el = (Element) clients.item(i);
                int id = Integer.parseInt(el.getAttribute("id"));
                String company = childText(el, "nameCompany");
                clientNames.put(id, company);
                clientRows.add(List.of(String.valueOf(id), company,
                        childText(el, "contactName"), childText(el, "phone")));
            }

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
                equipmentRows.add(List.of(String.valueOf(id), eqName,
                        childText(el, "category"), String.format("%.2f", price)));
            }

            List<List<String>> leadRows = new ArrayList<>();
            NodeList leads = document.getElementsByTagName("lead");
            for (int i = 0; i < leads.getLength(); i++) {
                Element el = (Element) leads.item(i);
                leadRows.add(List.of(el.getAttribute("id"), childText(el, "nameCompany"),
                        childText(el, "contactName"), childText(el, "phone"), childText(el, "status")));
            }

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

            StringBuilder html = new StringBuilder();
            html.append("<!DOCTYPE html>\n<html lang=\"ru\">\n<head>\n<meta charset=\"UTF-8\">\n");
            html.append("<title>ServerShop — отчёт</title>\n<style>\n");
            html.append("body { font-family: \"Times New Roman\", serif; margin: 40px; font-size: 12pt; }\n");
            html.append("h1 { text-align: center; }\n");
            html.append("h2 { text-align: center; margin-top: 30px; }\n");
            html.append("table { width: 100%; border-collapse: collapse; margin-top: 10px; }\n");
            html.append("th, td { border: 1px solid black; padding: 5px 8px; text-align: left; }\n");
            html.append("th { background-color: #f0f0f0; text-align: center; }\n");
            html.append("</style>\n</head>\n<body>\n");
            html.append("<h1>ServerShop — отчёт</h1>\n");
            html.append("<p>Сформирован: ").append(LocalDateTime.now().format(TIMESTAMP)).append("</p>\n");
            appendTable(html, "Список клиентов", List.of("ID", "Компания", "Контактное лицо", "Телефон"), clientRows);
            appendTable(html, "Список оборудования", List.of("ID", "Название", "Категория", "Цена"), equipmentRows);
            appendTable(html, "Список лидов", List.of("ID", "Компания", "Контакт", "Телефон", "Статус"), leadRows);
            appendTable(html, "Список контрактов", List.of("ID", "Клиент", "Дата подписания", "Дата окончания", "Статус", "Позиций", "Сумма"), contractRows);
            appendTable(html, "Позиции контрактов", List.of("ID", "Контракт", "Оборудование", "Количество", "Скидка, %", "Сумма"), itemRows);
            html.append("</body>\n</html>");

            Thread.sleep(600);
            Files.writeString(htmlFile.toPath(), html.toString(), StandardCharsets.UTF_8);
            log.accept(name + ": HTML-отчёт сохранён — " + htmlFile.getAbsolutePath());
            LOG.info("Поток 3: HTML-отчёт сохранён — " + htmlFile.getAbsolutePath());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            monitor.fail();
            log.accept(name + ": прерван");
            LOG.warn("Поток 3 прерван");
        } catch (Exception e) {
            monitor.fail();
            log.accept(name + ": ошибка — " + e.getMessage());
            LOG.error("Поток 3: ошибка построения HTML", e);
        }
    }

    private static void appendTable(StringBuilder html, String title, List<String> headers, List<List<String>> rows) {
        html.append("<h2>").append(title).append("</h2>\n<table>\n<tr>");
        for (String header : headers) {
            html.append("<th>").append(esc(header)).append("</th>");
        }
        html.append("</tr>\n");
        if (rows.isEmpty()) {
            html.append("<tr><td colspan=\"").append(headers.size()).append("\">Записей нет</td></tr>\n");
        }
        for (List<String> row : rows) {
            html.append("<tr>");
            for (String cell : row) {
                html.append("<td>").append(esc(cell)).append("</td>");
            }
            html.append("</tr>\n");
        }
        html.append("</table>\n");
    }

    private static String esc(String value) {
        return value.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }

    private static String childText(Element parent, String tag) {
        NodeList list = parent.getElementsByTagName(tag);
        return list.getLength() == 0 ? "" : list.item(0).getTextContent().trim();
    }
}