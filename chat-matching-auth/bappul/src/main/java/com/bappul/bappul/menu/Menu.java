package com.bappul.bappul.menu;

import com.bappul.bappul.store.Store;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

@Entity
@Getter
@Setter
@Table(name = "menu")
public class Menu {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String name;

    private int price;

    @Column(name = "is_soldout")
    private boolean isSoldout;

    @Column(name = "prep_time")
    private int prepTime;

    @Column(name = "img_url")
    private String imgUrl;

    @Column(name = "is_available")
    private boolean isAvailable;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "store_id", nullable = false)
    private Store store;
}