package com.ServerShop.app.models;

import jakarta.persistence.*;


@Entity
@Table(name = "equipments")

public class Equipment{
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private int id;
    @Column(name = "name")
    private String name;
    @Column(name = "basePrice")
    private double basePrice;
    @Column(name = "category")
    private String category;

    public Equipment(){

    }

    public Equipment(int id, String name, double basePrice, String category){
        this.id = id;
        this.name = name;
        this.basePrice = basePrice;
        this.category = category;
    }
    public int getId(){
        return id;
    }

    public String getName(){
        return name;
    }

    public double getBasePrice(){
        return basePrice;
    }

    public String getCategory(){
        return category;
    }

    public void setId(int id) {
        this.id = id;
    }

    public void setBasePrice(double basePrice) {
        this.basePrice = basePrice;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public void setName(String name) {
        this.name = name;
    }


    
    @Override
    public String toString(){
        return "id: " + id + "\n" + "Наименование: " + name + "\n" + "Базовая цена: " + basePrice + "\n" + "Категория: " + category;
    }
}
