package de.berlin.htw.entity.dao;

import java.util.List;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.transaction.Transactional;

import de.berlin.htw.entity.dto.OrderEntity;
import de.berlin.htw.entity.dto.UserEntity;

@ApplicationScoped
public class OrderRepository {

    @PersistenceContext
    EntityManager entityManager;

    @Transactional
    public void persistOrder(OrderEntity order) {
        entityManager.persist(order);
    }

    public List<OrderEntity> findOrdersByUser(UserEntity user) {
        return entityManager
                .createQuery("SELECT o FROM OrderEntity o WHERE o.user = :user",
                        OrderEntity.class)
                .setParameter("user", user)
                .getResultList();
    }
}