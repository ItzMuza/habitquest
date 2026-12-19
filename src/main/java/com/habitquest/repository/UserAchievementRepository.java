package com.habitquest.repository;

import com.habitquest.model.Achievement;
import com.habitquest.model.AppUser;
import com.habitquest.model.UserAchievement;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface UserAchievementRepository extends JpaRepository<UserAchievement, Long> {

    List<UserAchievement> findByUserOrderByUnlockedAtDesc(AppUser user);

    void deleteByAchievement(Achievement achievement);
}
