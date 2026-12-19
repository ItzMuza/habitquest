package com.habitquest.repository;

import com.habitquest.model.*;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface UserItemRepository extends JpaRepository<UserItem, Long> {

    List<UserItem> findByUserOrderByIdDesc(AppUser user);

    Optional<UserItem> findFirstByUserAndTypeAndStatusOrderByIdAsc(AppUser user, ItemType type, ItemStatus status);

    List<UserItem> findByIdInAndUser(Collection<Long> ids, AppUser user);

    List<UserItem> findByDuel(Duel duel);

    long countByTypeAndStatus(ItemType type, ItemStatus status);
}
