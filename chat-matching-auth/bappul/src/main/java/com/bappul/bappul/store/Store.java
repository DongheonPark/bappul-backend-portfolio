package com.bappul.bappul.store;

import com.bappul.bappul.menu.Menu;
import com.bappul.bappul.store.notice.StoreNotice;
import com.bappul.bappul.store.schedule.StoreSchedule;
import com.bappul.bappul.user.User;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;
import java.util.List;

@Entity
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Table(name = "store")
public class Store {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String name;

    private String address;

    @Column(name = "is_open")
    private boolean isOpen; // 현재 영업 중 여부 (스케줄 기반)

    @Column(name = "is_available")
    private boolean isAvailable = true; // 상점 운영 상태 (true=운영 중, false=폐업)

    @Column(name = "manual_closed", nullable = false)
    private boolean manualClosed = false; // 사장님이 수동으로 영업 종료한 경우 true

    @Column(name = "manual_closed_date")
    private LocalDate manualClosedDate; // 수동 종료한 날짜 (오늘과 다르면 스케줄러가 플래그 초기화)

    @Column(name = "manual_open", nullable = false)
    private boolean manualOpen = false; // 사장님이 수동으로 영업 시작한 경우 true

    @Column(name = "manual_open_date")
    private LocalDate manualOpenDate; // 수동 열기한 날짜 (오늘과 다르면 스케줄러가 플래그 초기화)

    private String phone;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User owner;

    @OneToMany(mappedBy = "store", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<Menu> menus;

    @OneToMany(mappedBy = "store", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<StoreSchedule> schedules;

    @OneToMany(mappedBy = "store", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<StoreNotice> notices;
}
