package com.ServerShop.app.util;

import com.ServerShop.app.exceptions.ValidationException;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

public final class Validator {

    private static final Pattern COMPANY_PATTERN =
            Pattern.compile("^[A-Za-zА-Яа-яЁё0-9\\s.,\\-—–\"'()«»№/+]{2,100}$");
    private static final Pattern PERSON_PATTERN =
            Pattern.compile("^[A-Za-zА-Яа-яЁё\\s.\\-—–']{2,100}$");
    private static final Pattern TECH_PATTERN =
            Pattern.compile("^[A-Za-zА-Яа-яЁё0-9\\s.\\-+/_()\"'№,]{2,100}$");
    private static final Pattern CATEGORY_PATTERN =
            Pattern.compile("^[A-Za-zА-Яа-яЁё0-9\\s.\\-—–\"'()«»/_]{2,100}$");
    private static final Pattern STATUS_PATTERN =
            Pattern.compile("^[A-Za-zА-Яа-яЁё0-9\\s.\\-_—]{2,50}$");

    private static final Pattern LETTER = Pattern.compile("[A-Za-zА-Яа-яЁё]");
    private static final Pattern DIGIT = Pattern.compile("\\d");
    private static final Pattern REPEATED_PUNCT = Pattern.compile("([-.,_—–])\\1+");
    private static final Pattern MULTI_SPACE = Pattern.compile("[\\s\\u00A0]{2,}");
    private static final Pattern DECIMAL = Pattern.compile("^[+-]?\\d+(\\.\\d+)?$");
    private static final Pattern INTEGER = Pattern.compile("^\\d{1,7}$");
    private static final Pattern DATE = Pattern.compile("^\\d{2}\\.\\d{2}\\.\\d{4}$");

    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("dd.MM.yyyy");
    private static final int MIN_YEAR = 1900;
    private static final int MAX_YEAR = 2100;

    private Validator() {
    }

    /**
     * Нормализует статус: «завершён»/«Завершен»/«ЗАВЕРШЁН» → «ЗАВЕРШЕН»,
     * «активен»/«В РАБОТЕ» → «АКТИВЕН». Произвольный статус возвращается как есть (trimmed).
     */
    public static String normalizeStatus(String raw) {
        if (raw == null) return "";
        String s = raw.trim().toUpperCase(Locale.ROOT).replace('Ё', 'Е').replaceAll("\\s+", " ");
        if (s.equals("ЗАВЕРШЕН") || s.equals("ЗАВЕРШЕНО") || s.equals("ЗАКРЫТ") || s.equals("ВЫПОЛНЕН")) {
            return "ЗАВЕРШЕН";
        }
        if (s.equals("АКТИВЕН") || s.equals("АКТИВНЫЙ") || s.equals("В РАБОТЕ") || s.equals("ОТКРЫТ")) {
            return "АКТИВЕН";
        }
        return raw.trim();
    }

    // ==================== ПУБЛИЧНЫЕ МЕТОДЫ ====================

    public static void validateClient(String nameCompany, String contactName, String phone) {
        List<String> errors = new ArrayList<>();
        checkCompany(nameCompany, "Название компании", errors);
        checkPerson(contactName, "Контактное лицо", errors);
        checkPhone(phone, errors);
        throwIfNeeded(errors);
    }

    public static void validateEquipment(String name, String price, String category) {
        List<String> errors = new ArrayList<>();
        checkTech(name, "Название оборудования", errors);
        checkPrice(price, errors);
        checkText(category, "Категория", CATEGORY_PATTERN, true, false, errors);
        throwIfNeeded(errors);
    }

    public static void validateLead(String nameCompany, String contactName, String phone,
                                    String status, boolean statusOptional) {
        List<String> errors = new ArrayList<>();
        checkCompany(nameCompany, "Название компании", errors);
        checkPerson(contactName, "Контактное лицо", errors);
        checkPhone(phone, errors);
        checkStatus(status, statusOptional, errors);
        throwIfNeeded(errors);
    }

    public static void validateContract(String signDate, String dueDate,
                                        String status, boolean statusOptional) {
        List<String> errors = new ArrayList<>();
        LocalDate sign = checkRequiredDate(signDate, "Дата подписания", errors);
        LocalDate due = checkOptionalDate(dueDate, "Дата окончания", errors);
        if (sign != null && sign.isAfter(LocalDate.now())) {
            errors.add("Дата подписания не может быть в будущем.");
        }
        if (sign != null && due != null && due.isBefore(sign)) {
            errors.add("Дата окончания не может быть раньше даты подписания.");
        }
        checkStatus(status, statusOptional, errors);
        throwIfNeeded(errors);
    }

    public static int validateId(String rawId) {
        if (rawId == null || rawId.isBlank()) {
            throw new ValidationException("Поле ID не может быть пустым.");
        }
        String s = rawId.trim();
        if (!INTEGER.matcher(s).matches()) {
            throw new ValidationException("ID должен быть целым числом без знаков и пробелов (получено: \"" + rawId + "\").");
        }
        int id = Integer.parseInt(s);
        if (id <= 0) {
            throw new ValidationException("ID должен быть положительным числом (получено: " + id + ").");
        }
        return id;
    }

    public static int validateQuantity(String raw) {
        if (raw == null || raw.isBlank()) {
            throw new ValidationException("Поле \"Количество\" не может быть пустым.");
        }
        String s = raw.replaceAll("[\\s\\u00A0]", "");
        if (s.contains(".") || s.contains(",")) {
            throw new ValidationException("Количество должно быть целым числом (получено: \"" + raw + "\").");
        }
        if (!INTEGER.matcher(s).matches()) {
            throw new ValidationException("Количество должно быть целым числом (получено: \"" + raw + "\").");
        }
        int quantity = Integer.parseInt(s);
        if (quantity <= 0) {
            throw new ValidationException("Количество должно быть больше нуля.");
        }
        if (quantity > 1_000_000) {
            throw new ValidationException("Количество слишком большое (максимум 1 000 000).");
        }
        return quantity;
    }

    public static double validateDiscount(String raw) {
        if (raw == null || raw.isBlank()) {
            return 0.0;
        }
        List<String> errors = new ArrayList<>();
        double value = parseDecimal(raw, "Скидка", 0, 100, 2, errors);
        throwIfNeeded(errors);
        return value;
    }

    // ==================== ТЕКСТ ====================

    private static void checkCompany(String value, String field, List<String> errors) {
        checkText(value, field, COMPANY_PATTERN, true, false, errors);
    }

    private static void checkPerson(String value, String field, List<String> errors) {
        checkText(value, field, PERSON_PATTERN, true, true, errors);
    }

    private static void checkTech(String value, String field, List<String> errors) {
        checkText(value, field, TECH_PATTERN, false, false, errors);
    }

    private static void checkText(String value, String field, Pattern allowed,
                                  boolean requireLetter, boolean forbidDigits, List<String> errors) {
        if (value == null || value.isBlank()) {
            errors.add("Поле \"" + field + "\" не может быть пустым.");
            return;
        }
        if (hasControlChars(value)) {
            errors.add("Поле \"" + field + "\" содержит невидимые или управляющие символы (проверьте копипаст).");
            return;
        }
        String trimmed = value.trim();
        if (trimmed.length() < 2) {
            errors.add("Поле \"" + field + "\" должно содержать минимум 2 символа.");
            return;
        }
        if (trimmed.length() > 100) {
            errors.add("Поле \"" + field + "\" не должно быть длиннее 100 символов.");
            return;
        }
        if (MULTI_SPACE.matcher(trimmed).find()) {
            errors.add("Поле \"" + field + "\" не должно содержать нескольких пробелов подряд.");
            return;
        }
        if (REPEATED_PUNCT.matcher(trimmed).find()) {
            errors.add("Поле \"" + field + "\" не должно содержать повторяющиеся знаки препинания подряд (--, .., ,, и т.п.).");
            return;
        }
        if (!allowed.matcher(trimmed).matches()) {
            errors.add("Поле \"" + field + "\" содержит недопустимые символы.");
            return;
        }
        boolean hasLetter = LETTER.matcher(trimmed).find();
        boolean hasDigit = DIGIT.matcher(trimmed).find();
        if (!hasLetter && !hasDigit) {
            errors.add("Поле \"" + field + "\" должно содержать хотя бы одну букву или цифру.");
            return;
        }
        if (requireLetter && !hasLetter) {
            errors.add("Поле \"" + field + "\" должно содержать хотя бы одну букву.");
            return;
        }
        if (forbidDigits && hasDigit) {
            errors.add("Поле \"" + field + "\" не должно содержать цифр.");
        }
    }

    private static void checkStatus(String status, boolean optional, List<String> errors) {
        if (status == null || status.isBlank()) {
            if (!optional) {
                errors.add("Поле \"Статус\" не может быть пустым.");
            }
            return;
        }
        checkText(status, "Статус", STATUS_PATTERN, true, false, errors);
    }

    private static boolean hasControlChars(String s) {
        return s.codePoints().anyMatch(cp ->
                Character.isISOControl(cp) || cp == 0xFEFF || (cp >= 0x200B && cp <= 0x200D));
    }

    // ==================== ТЕЛЕФОН ====================

    private static void checkPhone(String phone, List<String> errors) {
        if (phone == null || phone.isBlank()) {
            errors.add("Поле \"Телефон\" не может быть пустым.");
            return;
        }
        String trimmed = phone.trim();
        if (trimmed.length() > 25) {
            errors.add("Телефон слишком длинный (максимум 25 символов).");
            return;
        }
        for (char c : trimmed.toCharArray()) {
            boolean allowed = Character.isDigit(c) || c == '+' || c == '(' || c == ')'
                    || c == '-' || c == ' ' || c == '—' || c == '–' || c == '\u00A0';
            if (!allowed) {
                errors.add("Телефон может содержать только цифры, пробелы, скобки, дефисы и \"+\" "
                        + "(недопустимый символ: \"" + c + "\").");
                return;
            }
        }
        if (trimmed.indexOf('+') > 0) {
            errors.add("Знак \"+\" может стоять только в начале номера.");
            return;
        }
        String digits = digitsOnly(trimmed);
        if (digits.length() < 10 || digits.length() > 15) {
            errors.add("Телефон должен содержать от 10 до 15 цифр (получено цифр: " + digits.length() + ").");
            return;
        }
        boolean plus = trimmed.startsWith("+");
        boolean ru = digits.startsWith("7") || digits.startsWith("8");
        if (ru) {
            if (digits.length() != 11) {
                errors.add("Российский номер должен содержать 11 цифр (" + (plus ? "+7" : "8") + " и 10 цифр номера).");
                return;
            }
            char code = digits.charAt(1);
            if (code < '3' || code > '9') {
                errors.add("Код региона/оператора не может начинаться с " + code + " (допустимы 3–9).");
                return;
            }
            if (allSame(digits.substring(1))) {
                errors.add("Номер не может состоять из одинаковых цифр.");
            }
        } else if (!plus) {
            errors.add("Номер должен начинаться с +7, 8 или +<код страны> (получено: \"" + trimmed + "\").");
        }
    }

    // ==================== ЧИСЛА ====================

    private static void checkPrice(String price, List<String> errors) {
        if (price == null || price.isBlank()) {
            errors.add("Поле \"Цена\" не может быть пустым.");
            return;
        }
        parseDecimal(price, "Цена", Double.MIN_VALUE, 1_000_000_000d, 2, errors);
        if (errors.isEmpty()) {
            double v = normalizeToDouble(price);
            if (v <= 0) {
                errors.add("Цена должна быть больше нуля.");
            }
        }
    }

    private static double parseDecimal(String raw, String field, double min, double max,
                                       int maxDecimals, List<String> errors) {
        String s = raw.replaceAll("[\\s\\u00A0]", "").replace(',', '.');
        if (!DECIMAL.matcher(s).matches()) {
            errors.add("Поле \"" + field + "\" должно быть числом (получено: \"" + raw + "\").");
            return 0;
        }
        double value;
        try {
            value = Double.parseDouble(s);
        } catch (NumberFormatException e) {
            errors.add("Поле \"" + field + "\" должно быть числом (получено: \"" + raw + "\").");
            return 0;
        }
        if (!Double.isFinite(value)) {
            errors.add("Поле \"" + field + "\" должно быть конечным числом.");
            return 0;
        }
        int dot = s.indexOf('.');
        if (dot >= 0 && s.length() - dot - 1 > maxDecimals) {
            errors.add("Поле \"" + field + "\" должно содержать не более " + maxDecimals + " знаков после запятой.");
            return value;
        }
        if (value < min || value > max) {
            errors.add("Поле \"" + field + "\" должно быть в диапазоне от " + fmt(min) + " до " + fmt(max) + ".");
        }
        return value;
    }

    private static double normalizeToDouble(String raw) {
        return Double.parseDouble(raw.replaceAll("[\\s\\u00A0]", "").replace(',', '.'));
    }

    private static String fmt(double v) {
        return v == Double.MIN_VALUE ? "0" : String.format("%.0f", v);
    }

    // ==================== ДАТЫ ====================

    private static LocalDate checkRequiredDate(String date, String field, List<String> errors) {
        if (date == null || date.isBlank()) {
            errors.add("Поле \"" + field + "\" не может быть пустым.");
            return null;
        }
        return parseStrict(date, field, errors);
    }

    private static LocalDate checkOptionalDate(String date, String field, List<String> errors) {
        if (date == null || date.isBlank()) {
            return null;
        }
        return parseStrict(date, field, errors);
    }

    private static LocalDate parseStrict(String date, String field, List<String> errors) {
        String s = date.trim();
        if (!DATE.matcher(s).matches()) {
            errors.add("Поле \"" + field + "\" должно быть в формате дд.мм.гггг, например 01.02.2024 (получено: \"" + date + "\").");
            return null;
        }
        try {
            LocalDate parsed = LocalDate.parse(s, DATE_FORMAT);
            if (parsed.getYear() < MIN_YEAR || parsed.getYear() > MAX_YEAR) {
                errors.add("Поле \"" + field + "\": год должен быть в диапазоне " + MIN_YEAR + "–" + MAX_YEAR + ".");
                return null;
            }
            return parsed;
        } catch (DateTimeParseException e) {
            errors.add("Поле \"" + field + "\" содержит несуществующую дату (получено: \"" + date + "\").");
            return null;
        }
    }

    // ==================== УТИЛИТЫ ====================

    private static String digitsOnly(String s) {
        StringBuilder sb = new StringBuilder();
        for (char c : s.toCharArray()) {
            if (Character.isDigit(c)) sb.append(c);
        }
        return sb.toString();
    }

    private static boolean allSame(String s) {
        if (s.isEmpty()) return false;
        char first = s.charAt(0);
        for (char c : s.toCharArray()) {
            if (c != first) return false;
        }
        return true;
    }

    private static void throwIfNeeded(List<String> errors) {
        if (!errors.isEmpty()) {
            throw new ValidationException(errors);
        }
    }
}