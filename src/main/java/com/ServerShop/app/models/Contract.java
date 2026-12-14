package com.ServerShop.app.models;

import java.util.List;
import java.util.ArrayList;
import jakarta.persistence.*;

@Entity
@Table(name = "contracts")
public class Contract {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "idContract")
    private int id;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "idClient")
    private Client client;
    @Column(name = "signData")
    private String signDate;
    @Column(name = "dueData")
    private String dueDate;
    @Column(name = "status")
    private String status;
    @OneToMany(mappedBy = "contract", cascade = CascadeType.ALL, fetch = FetchType.LAZY)
    private List<ContractItem> items = new ArrayList<>();

    public Contract(){

    }
    public Contract(int id, Client client, String signDate, String dueDate){
        this.id = id;
        this.client = client;
        this.signDate = signDate;
        this.dueDate = dueDate;
        this.status = "Активен";
        this.items = new ArrayList<>();
    }

    public Client getClient(){
        return client;
    }

    public int getId() {
        return id;
    }

    public String getSignDate(){
        return signDate;
    }

    public String getDueDate(){
        return  dueDate;
    }

    public String getStatus(){
        return status;
    }


    public List<ContractItem> getItems(){ return items; }

    public void addItem( ContractItem item){
        this.items.add(item);
    }

    public double getTotalSum(){
        return 0;
    }

    public boolean isOverdue(){
        return false;
    }

    public void setStatus(String status){
        this.status = status;
    }

    public int getTotalQuantity(){
        return 0;
    }

    public void setClient(Client client) {
        this.client = client;
    }

    public void setId(int id) {
        this.id = id;
    }

    public void setDueDate(String dueDate) {
        this.dueDate = dueDate;
    }

    public void setSignDate(String signDate) {
        this.signDate = signDate;
    }

    public void setItems(List<ContractItem> items) {
        this.items = items;
    }
    public int getClientId() {
        return client != null ? client.getId() : 0;
    }
    @Override
    public String toString(){
        StringBuilder ct = new StringBuilder();
        ct.append("Статус контракта: ").append(status != null ? status : "Активен").append("\n");
        ct.append("Клиент: \n").append(client != null ? client.toString() : "не указан").append("\n");
        ct.append("Дата начала: ").append(signDate != null ? signDate : "не указана").append("\n");
        ct.append("Дата завершения: ").append(dueDate != null ? dueDate: "не устновлена").append("\n");
        if(items != null && !items.isEmpty()) {
            ct.append("\n--- Позиции контракта ---\n");
            for(ContractItem item : items){
               ct.append(" - ").append(item.toString()).append("\n");
            }
        }
        else{
            ct.append("\n--- Позиции отсутствуют ---\n");
        }
        return ct.toString();
    }
}
