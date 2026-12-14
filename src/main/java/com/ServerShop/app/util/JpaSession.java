package com.ServerShop.app.util;

import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import jakarta.persistence.Persistence;

public final class JpaSession {

    private static final EntityManagerFactory EMF = Persistence.createEntityManagerFactory("kurs_persistence_h2");

    private JpaSession() {}

    public static EntityManager createEntityManager() {
        return EMF.createEntityManager();
    }

    public static void close() {
        if (EMF != null && EMF.isOpen()) {
            EMF.close();
        }
    }
}