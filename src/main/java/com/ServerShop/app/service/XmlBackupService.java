package com.ServerShop.app.service;

import com.ServerShop.app.exceptions.ValidationException;
import com.ServerShop.app.models.Client;
import com.ServerShop.app.models.Contract;
import com.ServerShop.app.models.ContractItem;
import com.ServerShop.app.models.Equipment;
import com.ServerShop.app.models.Lead;
import com.ServerShop.app.util.JpaSession;
import com.ServerShop.app.util.Validator;
import jakarta.persistence.EntityManager;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.transform.OutputKeys;
import javax.xml.transform.Transformer;
import javax.xml.transform.TransformerFactory;
import javax.xml.transform.dom.DOMSource;
import javax.xml.transform.stream.StreamResult;
import java.io.File;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public final class XmlBackupService {
    private static final Logger LOG = LogManager.getLogger(XmlBackupService.class);

    private static final Set<String> ALLOWED_ROOTS =
            Set.of("serverShopData", "clients", "equipment", "leads", "contracts");

    public record ExportCounts(int clients, int equipment, int leads, int contracts, int contractItems) {}
    public record ImportCounts(int clients, int equipment, int leads, int contracts, int contractItems) {}

    public static ExportCounts exportToXml(EntityManager em, File file) throws Exception {
        DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
        factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
        Document document = factory.newDocumentBuilder().newDocument();
        Element root = document.createElement("serverShopData");
        root.setAttribute("version", "1");
        document.appendChild(root);

        Element clientsEl = document.createElement("clients");
        List<Client> clients = em.createQuery("SELECT c FROM Client c", Client.class).getResultList();
        for (Client c : clients) {
            Element el = document.createElement("client");
            el.setAttribute("id", String.valueOf(c.getId()));
            appendChild(document, el, "nameCompany", c.getNameCompany());
            appendChild(document, el, "contactName", c.getContactName());
            appendChild(document, el, "phone", c.getPhone());
            clientsEl.appendChild(el);
        }
        root.appendChild(clientsEl);

        Element equipmentEl = document.createElement("equipment");
        List<Equipment> equipment = em.createQuery("SELECT e FROM Equipment e", Equipment.class).getResultList();
        for (Equipment e : equipment) {
            Element el = document.createElement("item");
            el.setAttribute("id", String.valueOf(e.getId()));
            appendChild(document, el, "name", e.getName());
            appendChild(document, el, "basePrice", String.valueOf(e.getBasePrice()));
            appendChild(document, el, "category", e.getCategory());
            equipmentEl.appendChild(el);
        }
        root.appendChild(equipmentEl);

        Element leadsEl = document.createElement("leads");
        List<Lead> leads = em.createQuery("SELECT l FROM Lead l", Lead.class).getResultList();
        for (Lead l : leads) {
            Element el = document.createElement("lead");
            el.setAttribute("id", String.valueOf(l.getId()));
            appendChild(document, el, "nameCompany", l.getNameCompany());
            appendChild(document, el, "contactName", l.getContactName());
            appendChild(document, el, "phone", l.getPhone());
            appendChild(document, el, "status", l.getStatus());
            leadsEl.appendChild(el);
        }
        root.appendChild(leadsEl);

        Element contractsEl = document.createElement("contracts");
        List<Contract> contracts = em.createQuery("SELECT c FROM Contract c", Contract.class).getResultList();
        int itemCount = 0;
        for (Contract c : contracts) {
            Element el = document.createElement("contract");
            el.setAttribute("id", String.valueOf(c.getId()));
            appendChild(document, el, "clientId", c.getClient() != null ? String.valueOf(c.getClient().getId()) : "");
            appendChild(document, el, "signDate", c.getSignDate());
            appendChild(document, el, "dueDate", c.getDueDate() != null ? c.getDueDate() : "");
            appendChild(document, el, "status", c.getStatus());
            Element itemsEl = document.createElement("items");
            if (c.getItems() != null) {
                for (ContractItem item : c.getItems()) {
                    Element itemEl = document.createElement("contractItem");
                    itemEl.setAttribute("id", String.valueOf(item.getId()));
                    appendChild(document, itemEl, "equipmentId",
                            item.getEquipment() != null ? String.valueOf(item.getEquipment().getId()) : "");
                    appendChild(document, itemEl, "quantity", String.valueOf(item.getQuantity()));
                    appendChild(document, itemEl, "discount", String.valueOf(item.getDiscount()));
                    itemsEl.appendChild(itemEl);
                    itemCount++;
                }
            }
            el.appendChild(itemsEl);
            contractsEl.appendChild(el);
        }
        root.appendChild(contractsEl);

        writeXml(document, file);
        LOG.info("Экспорт XML завершён: клиентов={}, оборудования={}, лидов={}, контрактов={}, позиций={}",
                clients.size(), equipment.size(), leads.size(), contracts.size(), itemCount);
        return new ExportCounts(clients.size(), equipment.size(), leads.size(), contracts.size(), itemCount);
    }

    /**
     * Импорт принимает полный файл <serverShopData> и выборочные секции
     * <clients>, <equipment>, <leads>, <contracts>. Записи с существующим id
     * обновляются (upsert), новые создаются; ссылки clientId/equipmentId
     * резолвятся сначала внутри файла, затем в БД.
     */
    public static ImportCounts importFromXml(EntityManager em, File file) throws Exception {
        DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
        factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
        Document document = factory.newDocumentBuilder().parse(file);
        Element root = document.getDocumentElement();
        if (!ALLOWED_ROOTS.contains(root.getTagName())) {
            throw new ValidationException("Ожидается файл <serverShopData> или секция <clients>/<equipment>/<leads>/<contracts>.");
        }

        Map<Integer, Client> fileClients = new HashMap<>();
        Map<Integer, Equipment> fileEquipment = new HashMap<>();

        int clientsCount = 0;
        NodeList clients = root.getElementsByTagName("client");
        for (int i = 0; i < clients.getLength(); i++) {
            Element el = (Element) clients.item(i);
            Validator.validateClient(
                    childText(el, "nameCompany"),
                    childText(el, "contactName"),
                    childText(el, "phone"));
            int xmlId = idAttribute(el);
            Client c = xmlId > 0 ? em.find(Client.class, xmlId) : null;
            boolean isNew = c == null;
            if (isNew) c = new Client();
            c.setNameCompany(childText(el, "nameCompany"));
            c.setContactName(childText(el, "contactName"));
            c.setPhone(childText(el, "phone"));
            if (isNew) em.persist(c);
            if (xmlId > 0) fileClients.put(xmlId, c);
            clientsCount++;
        }

        int equipmentCount = 0;
        NodeList equipment = root.getElementsByTagName("item");
        for (int i = 0; i < equipment.getLength(); i++) {
            Element el = (Element) equipment.item(i);
            Validator.validateEquipment(
                    childText(el, "name"),
                    childText(el, "basePrice"),
                    childText(el, "category"));
            int xmlId = idAttribute(el);
            Equipment e = xmlId > 0 ? em.find(Equipment.class, xmlId) : null;
            boolean isNew = e == null;
            if (isNew) e = new Equipment();
            e.setName(childText(el, "name"));
            e.setBasePrice(Double.parseDouble(childText(el, "basePrice")));
            e.setCategory(childText(el, "category"));
            if (isNew) em.persist(e);
            if (xmlId > 0) fileEquipment.put(xmlId, e);
            equipmentCount++;
        }

        int leadsCount = 0;
        NodeList leads = root.getElementsByTagName("lead");
        for (int i = 0; i < leads.getLength(); i++) {
            Element el = (Element) leads.item(i);
            Validator.validateLead(
                    childText(el, "nameCompany"),
                    childText(el, "contactName"),
                    childText(el, "phone"),
                    childText(el, "status"),
                    true);
            int xmlId = idAttribute(el);
            Lead l = xmlId > 0 ? em.find(Lead.class, xmlId) : null;
            boolean isNew = l == null;
            if (isNew) l = new Lead();
            l.setNameCompany(childText(el, "nameCompany"));
            l.setContactName(childText(el, "contactName"));
            l.setPhone(childText(el, "phone"));
            l.setStatus(childText(el, "status").isBlank() ? "ЗАИНТЕРЕСОВАН" : Validator.normalizeStatus(childText(el, "status")));
            if (isNew) em.persist(l);
            leadsCount++;
        }

        int contractsCount = 0;
        int itemsCount = 0;
        NodeList contracts = root.getElementsByTagName("contract");
        for (int i = 0; i < contracts.getLength(); i++) {
            Element el = (Element) contracts.item(i);
            String signDate = childText(el, "signDate");
            String dueDate = childText(el, "dueDate");
            Validator.validateContract(signDate, dueDate, childText(el, "status"), true);
            int clientId = Integer.parseInt(childText(el, "clientId"));
            Client client = fileClients.get(clientId);
            if (client == null) client = em.find(Client.class, clientId);
            if (client == null) {
                throw new ValidationException("Клиент с ID " + clientId + " не найден.");
            }
            int xmlId = idAttribute(el);
            Contract c = xmlId > 0 ? em.find(Contract.class, xmlId) : null;
            boolean isNew = c == null;
            if (isNew) c = new Contract();
            c.setClient(client);
            c.setSignDate(signDate);
            c.setDueDate(dueDate.isBlank() ? null : dueDate);
            c.setStatus(childText(el, "status").isBlank() ? "АКТИВЕН" : Validator.normalizeStatus(childText(el, "status")));
            if (isNew) em.persist(c);
            contractsCount++;

            NodeList items = el.getElementsByTagName("contractItem");
            for (int j = 0; j < items.getLength(); j++) {
                Element itemEl = (Element) items.item(j);
                Validator.validateId(childText(itemEl, "equipmentId"));
                Validator.validateQuantity(childText(itemEl, "quantity"));
                Validator.validateDiscount(childText(itemEl, "discount"));
                int eqId = Integer.parseInt(childText(itemEl, "equipmentId"));
                Equipment eq = fileEquipment.get(eqId);
                if (eq == null) eq = em.find(Equipment.class, eqId);
                if (eq == null) {
                    throw new ValidationException("Оборудование с ID " + eqId + " не найдено.");
                }
                int itemXmlId = idAttribute(itemEl);
                ContractItem item = itemXmlId > 0 ? em.find(ContractItem.class, itemXmlId) : null;
                boolean itemNew = item == null;
                if (itemNew) item = new ContractItem();
                item.setContract(c);
                item.setEquipment(eq);
                item.setQuantity(Integer.parseInt(childText(itemEl, "quantity")));
                item.setDiscount(childText(itemEl, "discount").isBlank() ? 0.0 : Double.parseDouble(childText(itemEl, "discount")));
                if (itemNew) em.persist(item);
                itemsCount++;
            }
        }

        LOG.info("Импорт XML завершён: клиентов={}, оборудования={}, лидов={}, контрактов={}, позиций={}",
                clientsCount, equipmentCount, leadsCount, contractsCount, itemsCount);
        return new ImportCounts(clientsCount, equipmentCount, leadsCount, contractsCount, itemsCount);
    }

    public static void exportAll(File file) {
        EntityManager em = JpaSession.createEntityManager();
        try {
            exportToXml(em, file);
        } catch (Exception e) {
            throw new RuntimeException("Ошибка экспорта всех данных", e);
        } finally {
            em.close();
        }
    }

    public static void exportClients(File file) {
        EntityManager em = JpaSession.createEntityManager();
        try {
            Document document = newDocument();
            Element root = document.createElement("clients");
            document.appendChild(root);
            for (Client c : em.createQuery("SELECT c FROM Client c", Client.class).getResultList()) {
                Element el = document.createElement("client");
                el.setAttribute("id", String.valueOf(c.getId()));
                appendChild(document, el, "nameCompany", c.getNameCompany());
                appendChild(document, el, "contactName", c.getContactName());
                appendChild(document, el, "phone", c.getPhone());
                root.appendChild(el);
            }
            writeXml(document, file);
        } catch (Exception e) {
            throw new RuntimeException("Ошибка экспорта клиентов", e);
        } finally {
            em.close();
        }
    }

    public static void exportLeads(File file) {
        EntityManager em = JpaSession.createEntityManager();
        try {
            Document document = newDocument();
            Element root = document.createElement("leads");
            document.appendChild(root);
            for (Lead l : em.createQuery("SELECT l FROM Lead l", Lead.class).getResultList()) {
                Element el = document.createElement("lead");
                el.setAttribute("id", String.valueOf(l.getId()));
                appendChild(document, el, "nameCompany", l.getNameCompany());
                appendChild(document, el, "contactName", l.getContactName());
                appendChild(document, el, "phone", l.getPhone());
                appendChild(document, el, "status", l.getStatus());
                root.appendChild(el);
            }
            writeXml(document, file);
        } catch (Exception e) {
            throw new RuntimeException("Ошибка экспорта лидов", e);
        } finally {
            em.close();
        }
    }

    public static void exportContracts(File file) {
        EntityManager em = JpaSession.createEntityManager();
        try {
            Document document = newDocument();
            Element root = document.createElement("contracts");
            document.appendChild(root);
            for (Contract c : em.createQuery("SELECT c FROM Contract c", Contract.class).getResultList()) {
                Element el = document.createElement("contract");
                el.setAttribute("id", String.valueOf(c.getId()));
                appendChild(document, el, "clientId", c.getClient() != null ? String.valueOf(c.getClient().getId()) : "");
                appendChild(document, el, "signDate", c.getSignDate());
                appendChild(document, el, "dueDate", c.getDueDate() != null ? c.getDueDate() : "");
                appendChild(document, el, "status", c.getStatus());
                Element itemsEl = document.createElement("items");
                if (c.getItems() != null) {
                    for (ContractItem item : c.getItems()) {
                        Element itemEl = document.createElement("contractItem");
                        itemEl.setAttribute("id", String.valueOf(item.getId()));
                        appendChild(document, itemEl, "equipmentId",
                                item.getEquipment() != null ? String.valueOf(item.getEquipment().getId()) : "");
                        appendChild(document, itemEl, "quantity", String.valueOf(item.getQuantity()));
                        appendChild(document, itemEl, "discount", String.valueOf(item.getDiscount()));
                        itemsEl.appendChild(itemEl);
                    }
                }
                el.appendChild(itemsEl);
                root.appendChild(el);
            }
            writeXml(document, file);
        } catch (Exception e) {
            throw new RuntimeException("Ошибка экспорта контрактов", e);
        } finally {
            em.close();
        }
    }

    public static void exportEquipment(File file) {
        EntityManager em = JpaSession.createEntityManager();
        try {
            Document document = newDocument();
            Element root = document.createElement("equipment");
            document.appendChild(root);
            for (Equipment e : em.createQuery("SELECT e FROM Equipment e", Equipment.class).getResultList()) {
                Element el = document.createElement("item");
                el.setAttribute("id", String.valueOf(e.getId()));
                appendChild(document, el, "name", e.getName());
                appendChild(document, el, "basePrice", String.valueOf(e.getBasePrice()));
                appendChild(document, el, "category", e.getCategory());
                root.appendChild(el);
            }
            writeXml(document, file);
        } catch (Exception e) {
            throw new RuntimeException("Ошибка экспорта оборудования", e);
        } finally {
            em.close();
        }
    }

    private static Document newDocument() throws Exception {
        DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
        factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
        return factory.newDocumentBuilder().newDocument();
    }

    private static void appendChild(Document doc, Element parent, String tag, String value) {
        Element el = doc.createElement(tag);
        el.setTextContent(value != null ? value : "");
        parent.appendChild(el);
    }

    private static String childText(Element parent, String tag) {
        NodeList list = parent.getElementsByTagName(tag);
        return list.getLength() == 0 ? "" : list.item(0).getTextContent().trim();
    }

    private static int idAttribute(Element el) {
        if (!el.hasAttribute("id")) return -1;
        try {
            return Integer.parseInt(el.getAttribute("id").trim());
        } catch (NumberFormatException e) {
            return -1;
        }
    }

    private static void writeXml(Document document, File file) throws Exception {
        TransformerFactory tf = TransformerFactory.newInstance();
        tf.setFeature(javax.xml.XMLConstants.FEATURE_SECURE_PROCESSING, true);
        Transformer transformer = tf.newTransformer();
        transformer.setOutputProperty(OutputKeys.INDENT, "yes");
        transformer.setOutputProperty(OutputKeys.ENCODING, "UTF-8");
        transformer.transform(new DOMSource(document), new StreamResult(file));
    }
}