package com.polaris.delivery.repository;

import com.polaris.delivery.entity.Item;
import com.polaris.delivery.entity.Box;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * Repository for {@link Item} entities.
 */
@Repository
public interface ItemRepository extends JpaRepository<Item, Long> {

    List<Item> findByBox(Box box);

    void deleteByBox(Box box);
}
