package com.ServerShop.app.models;

import jakarta.persistence.*;
@Entity
@Table(name = "contractitems")
public class ContractItem {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "idContractItem")
    private int id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "idEquipment")
    private Equipment equipment;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "idContract")
    private Contract contract;

    @Column(name = "quantity")
    private int quantity;
    @Column(name = "discount")
    private double discount;

    public ContractItem(){

    }

    public ContractItem(int id, Equipment equipment, Contract contract, int quantity, double discount){
        this.id = id;
        this.equipment = equipment;
        this.contract = contract;
        this.quantity = quantity;
        this.discount = discount;
    }
    public int getId(){return id;}

    public Equipment getEquipment(){
        return equipment;
    }

    public Contract getContract() {
        return contract;
    }

    public int getQuantity(){
        return quantity;
    }

    public double getDiscount(){
        return discount;
    }
    public double getItemTotal(){
        return 0;
    }

    public void setId(int id) {
        this.id = id;
    }

    public void setDiscount(double discount) {
        this.discount = discount;
    }

    public void setEquipment(Equipment equipment) {
        this.equipment = equipment;
    }

    public void setContract(Contract contract) {
        this.contract = contract;
    }

    public void setQuantity(int quantity) {
        this.quantity = quantity;
    }

    public int getEquipmentId() {
        return equipment != null ? equipment.getId() : 0;
    }
    @Override
    public String toString(){
        return "Товар: " + "\n" + equipment.toString() + "\n" + "Количество: " + quantity + "\n" + "скидка: " + discount;
    }
}
