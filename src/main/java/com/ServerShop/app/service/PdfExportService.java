package com.ServerShop.app.service;

import com.ServerShop.app.models.Client;
import com.ServerShop.app.models.Contract;
import com.ServerShop.app.models.ContractItem;
import com.ServerShop.app.models.Equipment;
import com.ServerShop.app.models.Lead;
import com.ServerShop.app.util.JpaSession;
import com.ServerShop.app.util.Validator;
import jakarta.persistence.EntityManager;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDFont;
import org.apache.pdfbox.pdmodel.font.PDType0Font;

import java.io.File;
import java.io.IOException;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class PdfExportService {
    private static final float PAGE_WIDTH = PDRectangle.A4.getWidth();
    private static final float PAGE_HEIGHT = PDRectangle.A4.getHeight();
    private static final float MARGIN = 40;
    private static final float TABLE_WIDTH = PAGE_WIDTH - 2 * MARGIN;
    private static final float HEADER_SIZE = 9f;
    private static final float FONT_SIZE = 8.5f;
    private static final float ROW_HEIGHT = 18f;
    private static final float PAD_X = 4f;
    private static final float PAD_Y = 3f;
    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("dd.MM.yyyy");

    public enum Selection { ALL, CLIENTS, EQUIPMENT, LEADS, CONTRACTS }

    public record PdfTable(String title, List<String> headers, List<List<String>> rows) {}

    public static int export(EntityManager em, Selection selection, File destination) throws IOException {
        List<PdfTable> tables = new ArrayList<>();
        int total = 0;
        if (selection == Selection.ALL || selection == Selection.CLIENTS) {
            List<Client> clients = em.createQuery("SELECT c FROM Client c", Client.class).getResultList();
            List<List<String>> rows = new ArrayList<>();
            for (Client c : clients) {
                rows.add(List.of(String.valueOf(c.getId()), c.getNameCompany(), c.getContactName(), c.getPhone()));
            }
            tables.add(new PdfTable("Клиенты", List.of("ID", "Компания", "Контактное лицо", "Телефон"), rows));
            total += clients.size();
        }
        if (selection == Selection.ALL || selection == Selection.EQUIPMENT) {
            List<Equipment> equipment = em.createQuery("SELECT e FROM Equipment e", Equipment.class).getResultList();
            List<List<String>> rows = new ArrayList<>();
            for (Equipment e : equipment) {
                rows.add(List.of(String.valueOf(e.getId()), e.getName(), e.getCategory(), String.format("%.2f", e.getBasePrice())));
            }
            tables.add(new PdfTable("Оборудование", List.of("ID", "Название", "Категория", "Цена"), rows));
            total += equipment.size();
        }
        if (selection == Selection.ALL || selection == Selection.LEADS) {
            List<Lead> leads = em.createQuery("SELECT l FROM Lead l", Lead.class).getResultList();
            List<List<String>> rows = new ArrayList<>();
            for (Lead l : leads) {
                rows.add(List.of(String.valueOf(l.getId()), l.getNameCompany(), l.getContactName(), l.getPhone(), l.getStatus()));
            }
            tables.add(new PdfTable("Лиды", List.of("ID", "Компания", "Контакт", "Телефон", "Статус"), rows));
            total += leads.size();
        }
        if (selection == Selection.ALL || selection == Selection.CONTRACTS) {
            List<Contract> contracts = em.createQuery("SELECT c FROM Contract c", Contract.class).getResultList();
            List<List<String>> rows = new ArrayList<>();
            List<PdfTable> itemTables = new ArrayList<>();
            for (Contract c : contracts) {
                String clientName = c.getClient() != null ? c.getClient().getNameCompany() : "Не указан";
                String due = c.getDueDate() != null && !c.getDueDate().isEmpty() ? c.getDueDate() : "Бессрочно";
                rows.add(List.of(String.valueOf(c.getId()), clientName, c.getSignDate(), due, c.getStatus(),
                        String.valueOf(c.getItems() != null ? c.getItems().size() : 0)));

                List<List<String>> itemRows = new ArrayList<>();
                double contractTotal = 0;
                if (c.getItems() != null) {
                    for (ContractItem item : c.getItems()) {
                        String eqName = item.getEquipment() != null ? item.getEquipment().getName() : "-";
                        double sum = itemSum(item);
                        contractTotal += sum;
                        itemRows.add(List.of(eqName, String.valueOf(item.getQuantity()),
                                String.format("%.1f", item.getDiscount()), String.format("%.2f", sum)));
                    }
                }
                itemRows.add(List.of("Итого", "", "", String.format("%.2f", contractTotal)));
                itemTables.add(new PdfTable("Позиции контракта #" + c.getId() + " — " + clientName,
                        List.of("Оборудование", "Кол-во", "Скидка, %", "Сумма"), itemRows));
            }
            tables.add(new PdfTable("Контракты", List.of("ID", "Клиент", "Дата подписания", "Дата окончания", "Статус", "Позиций"), rows));
            tables.addAll(itemTables);
            total += contracts.size();
        }
        writePdf("ServerShop — отчёт", tables, destination.toPath());
        return total;
    }

    public static void exportAll(File file) {
        EntityManager em = JpaSession.createEntityManager();
        try {
            export(em, Selection.ALL, file);
        } catch (IOException e) {
            throw new RuntimeException("Ошибка экспорта PDF", e);
        } finally {
            em.close();
        }
    }

    public static void exportClients(File file) {
        EntityManager em = JpaSession.createEntityManager();
        try {
            export(em, Selection.CLIENTS, file);
        } catch (IOException e) {
            throw new RuntimeException("Ошибка экспорта клиентов в PDF", e);
        } finally {
            em.close();
        }
    }

    public static void exportLeads(File file) {
        EntityManager em = JpaSession.createEntityManager();
        try {
            export(em, Selection.LEADS, file);
        } catch (IOException e) {
            throw new RuntimeException("Ошибка экспорта лидов в PDF", e);
        } finally {
            em.close();
        }
    }

    public static void exportContracts(File file) {
        EntityManager em = JpaSession.createEntityManager();
        try {
            export(em, Selection.CONTRACTS, file);
        } catch (IOException e) {
            throw new RuntimeException("Ошибка экспорта контрактов в PDF", e);
        } finally {
            em.close();
        }
    }

    public static void exportEquipment(File file) {
        EntityManager em = JpaSession.createEntityManager();
        try {
            export(em, Selection.EQUIPMENT, file);
        } catch (IOException e) {
            throw new RuntimeException("Ошибка экспорта оборудования в PDF", e);
        } finally {
            em.close();
        }
    }

    private static boolean isCompleted(Contract c) {
        return "ЗАВЕРШЕН".equals(Validator.normalizeStatus(c.getStatus()));
    }

    private static LocalDate parseDate(String s) {
        if (s == null || s.isBlank()) return null;
        try {
            return LocalDate.parse(s.trim(), DATE_FMT);
        } catch (Exception e) {
            return null;
        }
    }

    private static double itemSum(ContractItem item) {
        if (item.getEquipment() == null) return 0;
        return item.getEquipment().getBasePrice() * item.getQuantity() * (1 - item.getDiscount() / 100.0);
    }

    public static void exportFinancialSummary(File file) {
        exportFinancialSummary(file, LocalDate.now().minusMonths(1), LocalDate.now());
    }

    public static void exportFinancialSummary(File file, LocalDate from, LocalDate to) {
        EntityManager em = JpaSession.createEntityManager();
        try {
            AnalyticsService.FinancialSummary fs = AnalyticsService.getFinancialSummary(from, to);
            AnalyticsService.PeriodStats ps = AnalyticsService.getCompletedContractsCount(from, to);

            Map<String, Double> byCategory = new LinkedHashMap<>();
            for (Contract c : em.createQuery("SELECT c FROM Contract c", Contract.class).getResultList()) {
                if (!isCompleted(c)) continue;
                LocalDate sign = parseDate(c.getSignDate());
                if (sign == null || sign.isBefore(from) || sign.isAfter(to)) continue;
                if (c.getItems() == null) continue;
                for (ContractItem item : c.getItems()) {
                    if (item.getEquipment() == null) continue;
                    byCategory.merge(item.getEquipment().getCategory(), itemSum(item), Double::sum);
                }
            }

            List<PdfTable> tables = new ArrayList<>();
            tables.add(new PdfTable("Финансовая сводка",
                    List.of("Показатель", "Значение"),
                    List.of(
                            List.of("Период", from.format(DATE_FMT) + " — " + to.format(DATE_FMT)),
                            List.of("Выручка", String.format("%.2f ₽", fs.revenue())),
                            List.of("Количество контрактов", String.valueOf(ps.count())),
                            List.of("Средний чек", String.format("%.2f ₽", fs.average()))
                    )));
            List<List<String>> catRows = new ArrayList<>();
            for (Map.Entry<String, Double> entry : byCategory.entrySet()) {
                catRows.add(List.of(entry.getKey(), String.format("%.2f ₽", entry.getValue())));
            }
            tables.add(new PdfTable("По категориям", List.of("Категория", "Сумма"), catRows));
            writePdf("Финансовая сводка", tables, file.toPath());
        } catch (IOException e) {
            throw new RuntimeException("Ошибка экспорта финансовой сводки", e);
        } finally {
            em.close();
        }
    }

    public static void exportTopClients(File file, int limit) {
        try {
            List<List<String>> rows = new ArrayList<>();
            for (AnalyticsService.TopClient t : AnalyticsService.getTopClients(limit)) {
                rows.add(List.of(t.name(), String.format("%.2f ₽", t.sum())));
            }
            writePdf("Топ клиентов", List.of(new PdfTable("Топ клиентов", List.of("Клиент", "Сумма"), rows)), file.toPath());
        } catch (IOException e) {
            throw new RuntimeException("Ошибка экспорта топ клиентов", e);
        }
    }

    public static void exportTopEquipment(File file, int limit) {
        try {
            List<List<String>> rows = new ArrayList<>();
            for (AnalyticsService.TopItem t : AnalyticsService.getTopEquipmentBySum(limit)) {
                rows.add(List.of(t.name(), String.format("%.2f ₽", t.sum())));
            }
            writePdf("Топ оборудования", List.of(new PdfTable("Топ оборудования", List.of("Оборудование", "Сумма"), rows)), file.toPath());
        } catch (IOException e) {
            throw new RuntimeException("Ошибка экспорта топ оборудования", e);
        }
    }

    public static void exportPeriodStats(File file, LocalDate from, LocalDate to) {
        try {
            AnalyticsService.PeriodStats ps = AnalyticsService.getCompletedContractsCount(from, to);
            AnalyticsService.FinancialSummary fs = AnalyticsService.getFinancialSummary(from, to);
            List<PdfTable> tables = List.of(new PdfTable("Контракты за период",
                    List.of("Показатель", "Значение"),
                    List.of(
                            List.of("Период", from.format(DATE_FMT) + " — " + to.format(DATE_FMT)),
                            List.of("Количество выполненных контрактов", String.valueOf(ps.count())),
                            List.of("Общая сумма", String.format("%.2f ₽", fs.revenue())),
                            List.of("Средний чек", String.format("%.2f ₽", fs.average()))
                    )));
            writePdf("Статистика за период", tables, file.toPath());
        } catch (IOException e) {
            throw new RuntimeException("Ошибка экспорта статистики за период", e);
        }
    }

    public record ReportTable(String title, List<String> headers, List<List<String>> rows) {}

    public static void writeReport(String reportTitle, List<ReportTable> tables, File destination) throws IOException {
        List<PdfTable> pdfTables = new ArrayList<>();
        for (ReportTable t : tables) {
            List<Integer> keep = new ArrayList<>();
            for (int i = 0; i < t.headers().size(); i++) {
                if (t.headers().get(i) != null && !t.headers().get(i).isBlank()) keep.add(i);
            }
            List<String> headers = new ArrayList<>();
            for (int i : keep) headers.add(t.headers().get(i));
            List<List<String>> rows = new ArrayList<>();
            for (List<String> row : t.rows()) {
                List<String> clean = new ArrayList<>();
                for (int i : keep) clean.add(i < row.size() ? row.get(i) : "");
                rows.add(clean);
            }
            pdfTables.add(new PdfTable(t.title(), headers, rows));
        }
        writePdf(reportTitle, pdfTables, destination.toPath());
    }

    private static PDPageContentStream newPage(PDDocument doc) throws IOException {
        PDPage page = new PDPage(PDRectangle.A4);
        doc.addPage(page);
        return new PDPageContentStream(doc, page);
    }

    private static void writePdf(String reportTitle, List<PdfTable> tables, Path destination) throws IOException {
        try (PDDocument doc = new PDDocument()) {
            PDType0Font font = PDType0Font.load(doc, new File("C:/Windows/Fonts/arial.ttf"));
            PDPageContentStream cs = newPage(doc);
            float y = PAGE_HEIGHT - MARGIN;

            cs.setFont(font, 14f);
            cs.setNonStrokingColor(0f, 0f, 0f);
            cs.beginText();
            cs.newLineAtOffset(MARGIN, y);
            cs.showText(reportTitle);
            cs.endText();
            y -= 28;

            float hAscent = font.getFontDescriptor().getAscent() / 1000f * HEADER_SIZE;
            float hDescent = font.getFontDescriptor().getDescent() / 1000f * HEADER_SIZE;
            float rAscent = font.getFontDescriptor().getAscent() / 1000f * FONT_SIZE;
            float rDescent = font.getFontDescriptor().getDescent() / 1000f * FONT_SIZE;

            for (PdfTable table : tables) {
                if (y < MARGIN + 60) {
                    cs.close();
                    cs = newPage(doc);
                    y = PAGE_HEIGHT - MARGIN;
                }
                cs.setFont(font, 11f);
                cs.setNonStrokingColor(0f, 0f, 0f);
                cs.beginText();
                cs.newLineAtOffset(MARGIN, y);
                cs.showText(table.title());
                cs.endText();
                y -= 20;

                if (table.headers().isEmpty() || table.rows().isEmpty()) {
                    y -= 12;
                    continue;
                }

                float[] widths = columnWidths(table, font);
                float headerH = HEADER_SIZE + 2 * PAD_Y;
                float rectBottom = y - headerH;

                cs.setNonStrokingColor(0.2f, 0.1f, 0.4f);
                cs.addRect(MARGIN, rectBottom, TABLE_WIDTH, headerH);
                cs.fill();

                cs.setNonStrokingColor(1f, 1f, 1f);
                cs.setFont(font, HEADER_SIZE);
                float hGap = (headerH - (hAscent - hDescent)) / 2f;
                float headerBaseline = rectBottom + hGap - hDescent;
                float x = MARGIN;
                for (int i = 0; i < table.headers().size(); i++) {
                    cs.beginText();
                    cs.newLineAtOffset(x + PAD_X, headerBaseline);
                    cs.showText(truncate(table.headers().get(i), widths[i] - PAD_X * 2, font, HEADER_SIZE));
                    cs.endText();
                    x += widths[i];
                }
                cs.setNonStrokingColor(0f, 0f, 0f);
                y = rectBottom - 6;

                cs.setFont(font, FONT_SIZE);
                float rGap = (ROW_HEIGHT - (rAscent - rDescent)) / 2f;
                int rowIdx = 0;
                for (List<String> row : table.rows()) {
                    if (y - ROW_HEIGHT < MARGIN) {
                        cs.close();
                        cs = newPage(doc);
                        y = PAGE_HEIGHT - MARGIN;
                        cs.setFont(font, FONT_SIZE);
                        cs.setNonStrokingColor(0f, 0f, 0f);
                    }
                    if (rowIdx % 2 == 1) {
                        cs.setNonStrokingColor(0.96f, 0.96f, 0.98f);
                        cs.addRect(MARGIN, y - ROW_HEIGHT, TABLE_WIDTH, ROW_HEIGHT);
                        cs.fill();
                        cs.setNonStrokingColor(0f, 0f, 0f);
                    }
                    float baseline = (y - ROW_HEIGHT) + rGap - rDescent;
                    x = MARGIN;
                    for (int i = 0; i < table.headers().size(); i++) {
                        String cell = i < row.size() ? row.get(i) : "";
                        cs.beginText();
                        cs.newLineAtOffset(x + PAD_X, baseline);
                        cs.showText(truncate(cell, widths[i] - PAD_X * 2, font, FONT_SIZE));
                        cs.endText();
                        x += widths[i];
                    }
                    y -= ROW_HEIGHT;
                    rowIdx++;
                }
                y -= 16;
            }
            cs.close();
            doc.save(destination.toFile());
        }
    }

    private static float[] columnWidths(PdfTable table, PDFont font) throws IOException {
        int n = table.headers().size();
        float[] weights = new float[n];
        float sum = 0;
        for (int col = 0; col < n; col++) {
            float max = font.getStringWidth(table.headers().get(col)) / 1000f * HEADER_SIZE;
            for (List<String> row : table.rows()) {
                if (col < row.size()) {
                    float w = font.getStringWidth(row.get(col)) / 1000f * FONT_SIZE;
                    max = Math.max(max, w);
                }
            }
            weights[col] = max + PAD_X * 2 + 4;
            sum += weights[col];
        }
        float[] widths = new float[n];
        float used = 0;
        for (int col = 0; col < n; col++) {
            widths[col] = TABLE_WIDTH * weights[col] / sum;
            used += widths[col];
        }
        widths[n - 1] += TABLE_WIDTH - used;
        return widths;
    }

    private static String truncate(String text, float maxWidth, PDFont font, float fontSize) throws IOException {
        if (text == null) return "";
        float width = font.getStringWidth(text) / 1000f * fontSize;
        if (width <= maxWidth) return text;
        String result = text;
        while (result.length() > 1 && font.getStringWidth(result + "...") / 1000f * fontSize > maxWidth) {
            result = result.substring(0, result.length() - 1);
        }
        return result + "...";
    }
}