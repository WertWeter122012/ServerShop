package com.ServerShop.app;

import com.ServerShop.app.models.*;
import jakarta.persistence.*;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Scanner;

public class appWert{

    public void delLead(EntityManager em, Scanner scanner){
        int id;
        Lead lead;
        System.out.println("Введите id лида: ");
        id = Integer.parseInt(scanner.nextLine());
        lead = em.find(Lead.class, id);
        if(lead == null){
            System.out.println("Лид не найдено");
            return;
        }
        em.getTransaction().begin();
        em.remove(lead);
        em.getTransaction().commit();
    }

    public void delContr(EntityManager em, Scanner scanner){
        int id;
        Contract contract;
        System.out.println("Введите id контракта: ");
        id = Integer.parseInt(scanner.nextLine());
        contract = em.find(Contract.class, id);
        if(contract == null){
            System.out.println("Контракт не найдено");
            return;
        }
        em.getTransaction().begin();
        em.remove(contract);
        em.getTransaction().commit();
    }
    public void delEq(EntityManager em, Scanner scanner){
        int id;
        Equipment eq;
        System.out.println("Введите id оборудования: ");
        id = Integer.parseInt(scanner.nextLine());
        eq = em.find(Equipment.class, id);
        if(eq == null){
            System.out.println("Оборудование не найдено");
            return;
        }
        em.getTransaction().begin();
        em.remove(eq);
        em.getTransaction().commit();
    }
    public void delClient(EntityManager em, Scanner scanner){
        int id;
        Client client;
        System.out.println("Введите id клиента: ");
        id = Integer.parseInt(scanner.nextLine());
        client = em.find(Client.class, id);
        if(client == null){
            System.out.println("Клиент не найден");
            return;
        }
        em.getTransaction().begin();
        em.remove(client);
        em.getTransaction().commit();

    }

    public void changeLead(EntityManager em, Scanner scanner){
        int id;
        String newComp;
        String newCont;
        String newPhone;
        String status;
        Lead client;
        String answer;
        Client newCl;
        System.out.println("Обонавление данных Лида");
        System.out.println("Введите id Лида");
        id = Integer.parseInt(scanner.nextLine().trim());
        client = em.find(Lead.class, id);
        if(client == null){
            System.out.println("Клиент с таким id не найдет");
            return;
        }
        System.out.println("Лид найден");
        System.out.println("id: " + client.getId());
        System.out.println("Компания: " + client.getNameCompany());
        System.out.println("Контактное лицо: " + client.getContactName());
        System.out.println("Телефон: " + client.getPhone());

        System.out.println("Новое название компании: ");
        newComp = scanner.nextLine().trim();
        if(!newComp.isEmpty()){
            client.setNameCompany(newComp);
        }
        System.out.println("Новое контактное лицо: ");
        newCont = scanner.nextLine().trim();
        if(!newCont.isEmpty()){
            client.setContactName(newCont);
        }
        System.out.println("Новый телефон: ");
        newPhone = scanner.nextLine().trim();
        if(!newPhone.isEmpty()){
            client.setPhone(newPhone);
        }
        System.out.println("Новый статус: ");
        status = scanner.nextLine().trim();
        if(!status.isEmpty()){
            client.setStatus(status);
        }
        System.out.println("Обновление данных...");
        em.getTransaction().begin();
        System.out.println("Данные клиенты изменены");
        System.out.println("Переквалифицировать Лида в клиента(да/нет)");
        answer = scanner.nextLine().trim();
        if(answer.equalsIgnoreCase("да") || answer.equalsIgnoreCase("yes")){
            newCl = new Client();
            newCl.setPhone(client.getPhone());
            newCl.setContactName(client.getContactName());
            newCl.setNameCompany(client.getNameCompany());

            em.persist(newCl);
            em.remove(client);
            System.out.println("Лид переквалифицирован в клиента. ID клиента: " + newCl.getId());
        }
        else{
        em.merge(client);
        System.out.println("Данные Лида обновлены");
        }
        em.getTransaction().commit();

    }


public void changeContr(EntityManager em, Scanner scanner) {
    System.out.println("--- Изменение контракта ---");

    System.out.print("Введите ID контракта: ");
    int id = Integer.parseInt(scanner.nextLine().trim());

    Contract contract = em.find(Contract.class, id);
    if (contract == null) {
        System.out.println("Контракт не найден");
        return;
    }

    System.out.println("Контракт найден:");
    System.out.println("ID: " + contract.getId());
    System.out.println("Клиент: " + contract.getClient().getNameCompany());
    System.out.println("Дата подписания: " + contract.getSignDate());
    System.out.println("Дата окончания: " + contract.getDueDate());
    System.out.println("Статус: " + contract.getStatus());
    System.out.println("Количество позиций: " + contract.getItems().size());

    System.out.println("\n--- Изменение основных данных ---");
    System.out.println("(Чтобы оставить старое значение, нажмите Enter)\n");

    System.out.print("Новая дата подписания: ");
    String newSignDate = scanner.nextLine().trim();
    if (!newSignDate.isEmpty()) {
        contract.setSignDate(newSignDate);
    }

    System.out.print("Новая дата окончания: ");
    String newDueDate = scanner.nextLine().trim();
    if (!newDueDate.isEmpty()) {
        contract.setDueDate(newDueDate);
    }

    System.out.print("Новый статус: ");
    String newStatus = scanner.nextLine().trim();
    if (!newStatus.isEmpty()) {
        contract.setStatus(newStatus);
    }

    System.out.println("\n--- Работа с позициями контракта ---");
    boolean continueWork = true;

    while (continueWork) {
        System.out.println("\n1 — Показать все позиции");
        System.out.println("2 — Добавить новую позицию");
        System.out.println("3 — Изменить существующую позицию");
        System.out.println("4 — Удалить позицию");
        System.out.println("5 — Завершить редактирование");
        System.out.print("Ваш выбор: ");

        int vyb = Integer.parseInt(scanner.nextLine().trim());

        switch (vyb) {
            case 1:
                showAllItems(contract);
                break;
            case 2:
                addItemToContract(contract, em, scanner);
                break;
            case 3:
                changeItemInContract(contract, em, scanner);
                break;
            case 4:
                removeItemFromContract(contract, scanner);
                break;
            case 5:
                continueWork = false;
                break;
            default:
                System.out.println("Неверный выбор");
        }
    }

    System.out.println("\nСохранение изменений...");
    em.getTransaction().begin();
    em.merge(contract);
    em.getTransaction().commit();

    System.out.println("Контракт успешно обновлён!");
}

    private void showAllItems(Contract contract) {
        System.out.println("\n--- Позиции контракта ---");
        if (contract.getItems().isEmpty()) {
            System.out.println("Позиций нет");
            return;
        }

        for (ContractItem item : contract.getItems()) {
            System.out.println("ID позиции: " + item.getId());
            System.out.println("  Оборудование: " + item.getEquipment().getName());
            System.out.println("  Количество: " + item.getQuantity());
            System.out.println("  Скидка: " + item.getDiscount() + "%");
            System.out.println("  Цена за единицу: " + item.getEquipment().getBasePrice());
            System.out.println("  Итого: " + (item.getQuantity() * item.getEquipment().getBasePrice() * (1 - item.getDiscount() / 100)));
            System.out.println();
        }
    }

    private void addItemToContract(Contract contract, EntityManager em, Scanner scanner) {
        System.out.println("\n--- Добавление новой позиции ---");

        System.out.print("Введите ID оборудования: ");
        int eqId = Integer.parseInt(scanner.nextLine().trim());

        Equipment equipment = em.find(Equipment.class, eqId);
        if (equipment == null) {
            System.out.println("Оборудование не найдено");
            return;
        }

        System.out.println("Оборудование найдено: " + equipment.getName());

        System.out.print("Введите количество: ");
        int quantity = Integer.parseInt(scanner.nextLine().trim());

        System.out.print("Введите скидку в % (или Enter для 0): ");
        String discountInput = scanner.nextLine().trim();
        double discount = discountInput.isEmpty() ? 0.0 : Double.parseDouble(discountInput.replace(',', '.'));

        ContractItem newItem = new ContractItem();
        newItem.setContract(contract);
        newItem.setEquipment(equipment);
        newItem.setQuantity(quantity);
        newItem.setDiscount(discount);

        contract.getItems().add(newItem);

        System.out.println("Позиция добавлена в контракт");
    }

    private void changeItemInContract(Contract contract, EntityManager em, Scanner scanner) {
        System.out.println("\n--- Изменение позиции ---");

        System.out.print("Введите ID позиции для изменения: ");
        int itemId = Integer.parseInt(scanner.nextLine().trim());

        ContractItem itemToChange = null;
        for (ContractItem item : contract.getItems()) {
            if (item.getId() == itemId) {
                itemToChange = item;
                break;
            }
        }

        if (itemToChange == null) {
            System.out.println("Позиция с таким ID не найдена в этом контракте");
            return;
        }

        System.out.println("Позиция найдена:");
        System.out.println("  Оборудование: " + itemToChange.getEquipment().getName());
        System.out.println("  Текущее количество: " + itemToChange.getQuantity());
        System.out.println("  Текущая скидка: " + itemToChange.getDiscount() + "%");
        System.out.println("(Чтобы оставить старое значение, нажмите Enter)\n");

        System.out.print("Новое количество: ");
        String newQty = scanner.nextLine().trim();
        if (!newQty.isEmpty()) {
            itemToChange.setQuantity(Integer.parseInt(newQty));
        }

        System.out.print("Новая скидка в %: ");
        String newDiscount = scanner.nextLine().trim();
        if (!newDiscount.isEmpty()) {
            itemToChange.setDiscount(Double.parseDouble(newDiscount.replace(',', '.')));
        }

        System.out.print("Заменить оборудование? (да/нет): ");
        String changeEq = scanner.nextLine().trim();
        if (changeEq.equalsIgnoreCase("да") || changeEq.equalsIgnoreCase("yes")) {
            System.out.print("Введите ID нового оборудования: ");
            int newEqId = Integer.parseInt(scanner.nextLine().trim());
            Equipment newEquipment = em.find(Equipment.class, newEqId);
            if (newEquipment != null) {
                itemToChange.setEquipment(newEquipment);
                System.out.println("Оборудование заменено на: " + newEquipment.getName());
            } else {
                System.out.println("Новое оборудование не найдено");
            }
        }

        System.out.println("Позиция изменена");
    }

    private void removeItemFromContract(Contract contract, Scanner scanner) {
        System.out.println("\n--- Удаление позиции ---");

        System.out.print("Введите ID позиции для удаления: ");
        int itemId = Integer.parseInt(scanner.nextLine().trim());

        boolean removed = contract.getItems().removeIf(item -> item.getId() == itemId);

        if (removed) {
            System.out.println("Позиция удалена из контракта");
        } else {
            System.out.println("Позиция с таким ID не найдена");
        }
    }
    public void changeEq(EntityManager em, Scanner scanner){
        int id;
        String newName;
        double newBasePrice;
        String newBP;
        String newCategory;
        Equipment eq;
        System.out.println("Введите id оборудования: ");
        id = Integer.parseInt(scanner.nextLine().trim());
        eq = em.find(Equipment.class, id);
        if(eq == null){
            System.out.println("Оборудование не найдено");
            return;
        }
        System.out.println("Позиция найдена");
        System.out.println("id: " + eq.getId());
        System.out.println("Название: " + eq.getName());
        System.out.println("Катаегория: " + eq.getCategory());
        System.out.println("Базовая цена: " + eq.getBasePrice());
        System.out.println("Изменение данных...");
        System.out.println("Введите новое название: ");
        newName = scanner.nextLine().trim();
        if(!newName.isEmpty()){
            eq.setName(newName);
        }
        System.out.println("Введите новую категорию: ");
        newCategory = scanner.nextLine().trim();
        if(!newCategory.isEmpty()){
            eq.setCategory(newCategory);
        }
        System.out.println("Введите новую базовую цену: ");
        newBP = scanner.nextLine().trim();
        if(!newBP.isEmpty()){
            newBasePrice = Double.parseDouble(newBP);
            eq.setBasePrice(newBasePrice);
        }
        System.out.println("Обновляем данные...");
        em.getTransaction().begin();
        em.merge(eq);
        em.getTransaction().commit();


    }
    public void chageClient(EntityManager em, Scanner scanner){
        int id;
        String newComp;
        String newCont;
        String newPhone;
        Client client;
        System.out.println("Обонавление данных клиента");
        System.out.println("Введите id клиента");
        id = Integer.parseInt(scanner.nextLine().trim());
        client = em.find(Client.class, id);
        if(client == null){
            System.out.println("Клиент с таким id не найдет");
            return;
        }
        System.out.println("Клиент найден");
        System.out.println("id: " + client.getId());
        System.out.println("Компания: " + client.getNameCompany());
        System.out.println("Контактное лицо: " + client.getContactName());
        System.out.println("Телефон: " + client.getPhone());

        System.out.println("Новое название компании: ");
        newComp = scanner.nextLine().trim();
        if(!newComp.isEmpty()){
            client.setNameCompany(newComp);
        }
        System.out.println("Новое контактное лицо: ");
        newCont = scanner.nextLine().trim();
        if(!newCont.isEmpty()){
            client.setContactName(newCont);
        }
        System.out.println("Новый телефон: ");
        newPhone = scanner.nextLine().trim();
        if(!newComp.isEmpty()){
            client.setPhone(newPhone);
        }
        System.out.println("Обновление данных...");
        em.getTransaction().begin();
        em.merge(client);
        em.getTransaction().commit();
        System.out.println("Данные клиенты изменены");



    }
    public void addLead(EntityManager em, Scanner scanner){
        Lead lead;
        String leadNameComp;
        String leadNameCont;
        String leadPhone;
        String leadStatus;
        lead = new Lead();
        System.out.println("Введите название компании: ");
        leadNameComp = scanner.nextLine();
        System.out.println("Введите контакное лицо: ");
        leadNameCont = scanner.nextLine();
        System.out.println("Введите номер телефона лида: ");
        leadPhone = scanner.nextLine();
        System.out.println("Введите статус лида: ");
        leadStatus = scanner.nextLine().trim();
        if(leadStatus.isEmpty()){
            System.out.println("Вы не ввели статус, статус по умолочинию ЗАИНТЕРЕСОВАН" );
            lead.setStatus("ЗАИНТЕРЕСОВАН");
        }
        else{
            lead.setStatus(leadStatus);
        }
        lead.setNameCompany(leadNameComp);
        lead.setContactName(leadNameCont);
        lead.setPhone(leadPhone);
        em.getTransaction().begin();
        em.persist(lead);
        em.getTransaction().commit();
        System.out.println("Лид успешно сохраненё, id Лида: " + lead.getId());

    }

    public void addContr(EntityManager em, Scanner scanner){
        int idСlient;
        int idEq;
        int quantity;
        double discount;
        String signData;
        String dueData;
        String status;
        String answer;
        Client client;
        Contract contract;
        Equipment equipment;
        ContractItem contractItem;
        boolean wert = true;

        System.out.println("Введите id клиента: ");
        idСlient = Integer.parseInt(scanner.nextLine());
        client = em.find(Client.class, idСlient);
        if(client == null){
            System.out.println("Клиент с таким id не найден");
            return;
        }
        System.out.println("Клиент найден: " + client.getNameCompany());
        contract = new Contract();
        contract.setClient(client);
        System.out.println("Введите дату подписания (например, 2026-10-01): ");
        signData = scanner.nextLine();
        contract.setSignDate(signData);
        System.out.println("Введите дату окончания, если её нет, оставьте поле пустым (например, 2026-12-02): ");
        dueData = scanner.nextLine().trim();
        if(!dueData.isEmpty()) {
            contract.setDueDate(dueData);
        }
        System.out.println("Введите статус контаркта: ");
        status = scanner.nextLine().trim();
        if(status.isEmpty()){
            System.out.println("Вы не ввели статус, статус по умалчанию АКТИВЕН");
            contract.setStatus("АКТИВЕН");
        }
        else{
            contract.setStatus(status);
        }

        while (wert){
            System.out.println("------Добавление позиции--------");
            System.out.println("Введите id оборудования: ");
            idEq = Integer.parseInt(scanner.nextLine());
            equipment = em.find(Equipment.class, idEq);
            if(equipment == null){
                System.out.println("Оборудование не найдено");
                continue;
            }
            System.out.println("Оборудование найдено "+ equipment.getName());
            System.out.println("Введите количество: ");
            quantity = Integer.parseInt(scanner.nextLine());
            System.out.println("Введите скидку в %: ");
            discount = Double.parseDouble(scanner.nextLine());
            contractItem = new ContractItem();
            contractItem.setContract(contract);
            contractItem.setDiscount(discount);
            contractItem.setEquipment(equipment);
            contractItem.setQuantity(quantity);
            contract.addItem(contractItem);

            System.out.println("Добавить ещё одну позицю(да/нет)");
            answer = scanner.nextLine();
            if(!answer.equalsIgnoreCase("да") && !answer.equalsIgnoreCase("yes")){
                wert = false;
            }
            System.out.println("Сохранение контраката...");
            em.getTransaction().begin();
            em.persist(contract);
            em.getTransaction().commit();

            System.out.println("Контракт успешно создан!! id контракта: " + contract.getId());
        }


    }
    public void addCl(EntityManager em, Scanner scanner){
        scanner = new Scanner(System.in);
        String nameCompany;
        String contactName;
        String phone;
        System.out.println("Company: ");
        nameCompany = scanner.nextLine();
        System.out.println("contactName: ");
        contactName = scanner.nextLine();
        System.out.println("phone: ");
        phone = scanner.nextLine();
        em.getTransaction().begin();
        Client cl = new Client();
        cl.setContactName(contactName);
        cl.setNameCompany(nameCompany);
        cl.setPhone(phone);
        em.persist(cl);
        em.getTransaction().commit();
        System.out.println("New client id " + cl.getId());


    }
    public void addEq(EntityManager em, Scanner scanner){
        scanner = new Scanner(System.in);
        String name;
        String category;

        System.out.println("name: ");
        name = scanner.nextLine();
        System.out.println("Base price: ");
        double basePrice = Double.parseDouble(scanner.nextLine());
        System.out.println("category: ");
        category = scanner.nextLine();

        em.getTransaction().begin();

        Equipment eq = new Equipment();
        eq.setName(name);
        eq.setBasePrice(basePrice);
        eq.setCategory(category);

        em.persist(eq);
        em.getTransaction().commit();
        System.out.println("New equipment id " + eq.getId());
    }

public void displayUse(EntityManager em, Scanner scanner) {
    int vyb;

    while (true) {
        System.out.println("\n========== МЕНЮ ==========");
        System.out.println("1 — Добавить клиента");
        System.out.println("2 — Добавить оборудование");
        System.out.println("3 — Сформировать контракт");
        System.out.println("4 — Добавить Лида");
        System.out.println("5 — Изменить клиента");
        System.out.println("6 — Изменить оборудование");
        System.out.println("7 — Изменить контракт");
        System.out.println("8 — Изменить Лида");
        System.out.println("9 — Удалить клиента");
        System.out.println("10 — Удалить оборудование");
        System.out.println("11 — Удалить контракт");
        System.out.println("12 — Удалить Лида");
        System.out.println("0 — Выход");
        System.out.println("==========================");
        System.out.print("Ваш выбор: ");

        String input = scanner.nextLine().trim();

        try {
            vyb = Integer.parseInt(input);
        } catch (NumberFormatException e) {
            System.out.println("Ошибка: введите число от 0 до 12");
            continue;
        }

        if (vyb == 0) {
            System.out.println("Выход из программы...");
            break;
        }

        switch (vyb) {
            case 1:
                addCl(em, scanner);
                break;
            case 2:
                addEq(em, scanner);
                break;
            case 3:
                addContr(em, scanner);
                break;
            case 4:
                addLead(em, scanner);
                break;
            case 5:
                chageClient(em, scanner);
                break;
            case 6:
                changeEq(em, scanner);
                break;
            case 7:
                changeContr(em, scanner);
                break;
            case 8:
                changeLead(em, scanner);
                break;
            case 9:
                delClient(em, scanner);
                break;
            case 10:
                delEq(em, scanner);
                break;
            case 11:
                delContr(em, scanner);
                break;
            case 12:
                delLead(em, scanner);
                break;
            default:
                System.out.println("Неверный выбор. Попробуйте снова.");
                break;
        }
    }
}
    public static void main(String[] args) {
        EntityManagerFactory emf = Persistence.createEntityManagerFactory("kurs_persistence");
        EntityManager em = emf.createEntityManager();
        appWert myApp = new appWert();
        Scanner scanner = new Scanner(System.in);
        myApp.displayUse(em, scanner);
        scanner.close();
        em.close();
        emf.close();

    }
}