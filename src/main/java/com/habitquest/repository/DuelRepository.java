package com.habitquest.repository;

import com.habitquest.model.AppUser;
import com.habitquest.model.Duel;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface DuelRepository extends JpaRepository<Duel, Long> {

    @Query("select d from Duel d where d.challenger = :user or d.opponent = :user order by d.id desc")
    List<Duel> findAllFor(@Param("user") AppUser user);
}
