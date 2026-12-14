package com.ServerShop.app.service;

import com.ServerShop.app.models.Contract;
import com.ServerShop.app.models.ContractItem;
import com.ServerShop.app.util.JpaSession;
import com.ServerShop.app.util.Validator;
import jakarta.persistence.EntityManager;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Сервис аналитики: считает завершённые контракты, выручку, средний чек,
 * просрочку и топы. Статус «завершён» распознаётся после нормализации
 * (регистр и буква «ё» не важны).
 */
public final class AnalyticsService {

    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("dd.MM.yyyy");

    private AnalyticsService() { }

    public record PeriodStats(int count) { }
    public record FinancialSummary(double revenue, double average) { }
    public record OverdueContract(int id, String client, LocalDate dueDate, long daysOverdue, double sum) { }
    public record TopClient(String name, double sum) { }
    public record TopItem(String name, double sum) { }

    private static boolean isCompleted(Contract c) {
        return "ЗАВЕРШЕН".equals(Validator.normalizeStatus(c.getStatus()));
    }

    private static LocalDate parse(String date) {
        if (date == null || date.isBlank()) return null;
        try {
            return LocalDate.parse(date.trim(), DATE_FMT);
        } catch (Exception e) {
            return null;
        }
    }

    private static double contractSum(Contract c) {
        double sum = 0;
        if (c.getItems() != null) {
            for (ContractItem it : c.getItems()) {
                if (it.getEquipment() != null) {
                    sum += it.getEquipment().getBasePrice() * it.getQuantity() * (1 - it.getDiscount() / 100.0);
                }
            }
        }
        return sum;
    }

    private static List<Contract> allContracts(EntityManager em) {
        List<Contract> list = em.createQuery("SELECT c FROM Contract c", Contract.class).getResultList();
        for (Contract c : list) {
            if (c.getItems() != null) c.getItems().size();
        }
        return list;
    }

    private static boolean inPeriod(Contract c, LocalDate from, LocalDate to) {
        LocalDate sign = parse(c.getSignDate());
        return sign != null && !sign.isBefore(from) && !sign.isAfter(to);
    }

    public static PeriodStats getCompletedContractsCount(LocalDate from, LocalDate to) {
        EntityManager em = JpaSession.createEntityManager();
        try {
            int count = 0;
            for (Contract c : allContracts(em)) {
                if (isCompleted(c) && inPeriod(c, from, to)) count++;
            }
            return new PeriodStats(count);
        } finally {
            em.close();
        }
    }

    public static FinancialSummary getFinancialSummary(LocalDate from, LocalDate to) {
        EntityManager em = JpaSession.createEntityManager();
        try {
            double revenue = 0;
            int count = 0;
            for (Contract c : allContracts(em)) {
                if (isCompleted(c) && inPeriod(c, from, to)) {
                    revenue += contractSum(c);
                    count++;
                }
            }
            double average = count > 0 ? revenue / count : 0.0;
            return new FinancialSummary(revenue, average);
        } finally {
            em.close();
        }
    }

    public static List<OverdueContract> getOverdueContracts() {
        EntityManager em = JpaSession.createEntityManager();
        try {
            LocalDate today = LocalDate.now();
            List<OverdueContract> result = new ArrayList<>();
            for (Contract c : allContracts(em)) {
                if (isCompleted(c)) continue;
                LocalDate due = parse(c.getDueDate());
                if (due == null || !due.isBefore(today)) continue;
                String client = c.getClient() != null ? c.getClient().getNameCompany() : "Не указан";
                long days = ChronoUnit.DAYS.between(due, today);
                result.add(new OverdueContract(c.getId(), client, due, days, contractSum(c)));
            }
            result.sort(Comparator.comparingLong(OverdueContract::daysOverdue).reversed());
            return result;
        } finally {
            em.close();
        }
    }

    public static List<TopClient> getTopClients(int limit) {
        EntityManager em = JpaSession.createEntityManager();
        try {
            Map<String, Double> sums = new LinkedHashMap<>();
            for (Contract c : allContracts(em)) {
                if (!isCompleted(c)) continue;
                String name = c.getClient() != null ? c.getClient().getNameCompany() : "Не указан";
                sums.merge(name, contractSum(c), Double::sum);
            }
            List<TopClient> result = new ArrayList<>();
            sums.entrySet().stream()
                    .sorted(Map.Entry.<String, Double>comparingByValue().reversed())
                    .limit(limit)
                    .forEach(e -> result.add(new TopClient(e.getKey(), e.getValue())));
            return result;
        } finally {
            em.close();
        }
    }

    public static List<TopItem> getTopEquipmentBySum(int limit) {
        EntityManager em = JpaSession.createEntityManager();
        try {
            Map<String, Double> sums = new LinkedHashMap<>();
            for (Contract c : allContracts(em)) {
                if (!isCompleted(c) || c.getItems() == null) continue;
                for (ContractItem it : c.getItems()) {
                    if (it.getEquipment() == null) continue;
                    double s = it.getEquipment().getBasePrice() * it.getQuantity() * (1 - it.getDiscount() / 100.0);
                    sums.merge(it.getEquipment().getName(), s, Double::sum);
                }
            }
            List<TopItem> result = new ArrayList<>();
            sums.entrySet().stream()
                    .sorted(Map.Entry.<String, Double>comparingByValue().reversed())
                    .limit(limit)
                    .forEach(e -> result.add(new TopItem(e.getKey(), e.getValue())));
            return result;
        } finally {
            em.close();
        }
    }
}