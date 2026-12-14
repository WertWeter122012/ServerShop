package com.ServerShop.app.models;

import jakarta.persistence.*;


import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "clients")
public class Client{
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "idClients")
    private int id;
    @Column(name = "ClNameComp")
    private String nameCompany;
    @Column(name = "ClContName")
    private String contactName;
    @Column(name = "ClPhone")
    private String phone;

    @OneToMany(mappedBy = "client", cascade = CascadeType.ALL, fetch = FetchType.LAZY)
    private List<Contract> contracts;

    public Client(){

    }

    public Client(int id, String nameCompany, String contactName, String phone){
        this.id = id;
        this.nameCompany = nameCompany;
        this.contactName = contactName;
        this.phone = phone;
        this.contracts = new ArrayList<>();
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

    public void setId(int id){
        this.id = id;
    }
    public void setNameCompany(String nameCompany){ this.nameCompany = nameCompany;}

    public void setContactName(String contactName) {
        this.contactName = contactName;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    @Override
    public String toString(){
        return "Название компании: " + nameCompany + "\n" + "Контактное имя: " + contactName + "\n" + "Телефон: "+ phone + "\n" + "id: " + id;
    }
}
