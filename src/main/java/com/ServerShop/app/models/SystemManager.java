package com.ServerShop.app.models;
import java.util.List;
import java.util.ArrayList;

public class SystemManager {
    private List<Equipment> equipmentList;
    private List<Client> clientList;
    private List<Lead> leadList;
    private List<Contract> contractList;

    public SystemManager(){
        this.clientList = new ArrayList<>();
        this.contractList = new ArrayList<>();
        this.equipmentList = new ArrayList<>();
        this.leadList = new ArrayList<>();
    }

    public void addEquipment(Equipment equipment){
        this.equipmentList.add(equipment);
    }
    public void addClient(Client client){
        this.clientList.add(client);
    }
    public void addLead(Lead lead){
        this.leadList.add(lead);
    }
    public void addContract(Contract contarct){
        this.contractList.add(contarct);
    }

    public void ConvertLeadToClient(int leadId){}

    public List<Equipment> getTopSalesByQuantity(){return null;}
    public List<Equipment> getTopSalesBySum(){return null;}
    public List<Contract> getTopOverdueContract(){return null;}
    public List<Client> getTopClients(){return null;}
    public double getTopDateSum(String startDate, String endDate){
        return 0.0;
    }
}