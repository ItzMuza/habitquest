package com.habitquest.repository;

import com.habitquest.model.AppUser;
import com.habitquest.model.StreakDuel;
import com.habitquest.model.StreakDuelStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;

public interface StreakDuelRepository extends JpaRepository<StreakDuel, Long> {

    @Query("select d from StreakDuel d where d.challenger = :user or d.opponent = :user order by d.id desc")
    List<StreakDuel> findAllFor(@Param("user") AppUser user);

    @Query("select count(d) from StreakDuel d where d.status in :statuses and "
            + "((d.challenger = :a and d.opponent = :b) or (d.challenger = :b and d.opponent = :a))")
    long countBetween(@Param("a") AppUser a, @Param("b") AppUser b,
                      @Param("statuses") Collection<StreakDuelStatus> statuses);
}
