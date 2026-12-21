package com.bappul.bappul.point;

import com.bappul.bappul.user.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface PointHistoryRepository extends JpaRepository<PointHistory, Long> {
    List<PointHistory> findAllByUserOrderByCreatedAtDesc(User user);
}
