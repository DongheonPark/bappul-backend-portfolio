package com.bappul.bappul.menu;

import com.bappul.bappul.store.Store;
import org.springframework.data.repository.CrudRepository;

import java.util.List;

public interface MenuRepository extends CrudRepository<Menu, Long> {
    List<Menu> findByStoreAndIsAvailableTrue(Store store);
}