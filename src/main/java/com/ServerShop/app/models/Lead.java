package com.ServerShop.app.models;

import jakarta.persistence.*;

@Entity
@Table(name = "leads")
public class Lead {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "idLead")
    private int id;
    @Column(name = "LeadnameComp")
    private String nameCompany;
    @Column(name = "LeadnameCont")
    private String contactName;
    @Column(name = "LeadPhone")
    private String phone;
    @Column(name = "LeadStatus")
    private String status;

    public Lead(){

    }

    public Lead(int id, String nameCompany, String contactName, String phone, String status){
        this.id = id;
        this.nameCompany = nameCompany;
        this.contactName = contactName;
        this.phone = phone;
        this.status = status;
    }
    public int getId(){
        return id;
    }

    public String getNameCompany(){
        return nameCompany;
    }

    public String getContactName() {
        return contactName;
    }

    public String getPhone() {
        return phone;
    }
    public String getStatus(){
        return status;
    }
    public Client convertToClient(){
        return null;
    }

    public void setId(int id) {
        this.id = id;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    public void setContactName(String contactName) {
        this.contactName = contactName;
    }

    public void setNameCompany(String nameCompany) {
        this.nameCompany = nameCompany;
    }

    public void setStatus(String status) {
        this.status = status;
    }
    @Override
    public String toString(){
        String stDisplay;
        if(status != null){stDisplay = "Не указан";}
        else{stDisplay = this.status;}
        return "Название компании: " + nameCompany + "\n" + "Контактное имя: " + contactName + "\n" + "Телефон: "+ phone + "\n" + "Статус: "
                + stDisplay + "\n" + "id: " + id;
    }
}
