package com.bappul.bappul.point;

import com.bappul.bappul.user.User;
import com.bappul.bappul.user.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class PointService {

    private final PointHistoryRepository pointHistoryRepository;
    private final UserRepository userRepository;

    @Transactional
    public void earnPoints(User user, int amount, String reason) {
        user.setPoints(user.getPoints() + amount);
        userRepository.save(user);
        pointHistoryRepository.save(new PointHistory(user, PointType.EARN, amount, reason));
    }

    @Transactional
    public void deductPoints(User user, int amount, String reason) {
        user.setPoints(user.getPoints() - amount);
        userRepository.save(user);
        pointHistoryRepository.save(new PointHistory(user, PointType.DEDUCT, amount, reason));
    }

    @Transactional(readOnly = true)
    public List<PointHistoryResponseDto> getHistory(User user) {
        return pointHistoryRepository.findAllByUserOrderByCreatedAtDesc(user)
                .stream()
                .map(PointHistoryResponseDto::new)
                .collect(Collectors.toList());
    }
}
