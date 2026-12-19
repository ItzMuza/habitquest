package com.habitquest.service;

import com.habitquest.api.dto.ItemDtos.ItemsSummaryDto;
import com.habitquest.model.*;
import com.habitquest.repository.DropRuleRepository;
import com.habitquest.repository.UserItemRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.Random;

/**
 * Items: random drops, the inventory, and the two item effects.
 * Armor is spent by PenaltyService, a Sword is armed here and spent when the next habit is completed.
 */
@Service
@RequiredArgsConstructor
public class ItemService {

    private final UserItemRepository itemRepository;
    private final DropRuleRepository dropRuleRepository;
    private final Random random = new Random();

    @Transactional(readOnly = true)
    public List<UserItem> inventory(AppUser user) {
        return itemRepository.findByUserOrderByIdDesc(user);
    }

    @Transactional(readOnly = true)
    public ItemsSummaryDto summary(AppUser user) {
        int armor = 0, sword = 0, armed = 0, inBet = 0;
        for (UserItem i : itemRepository.findByUserOrderByIdDesc(user)) {
            if (i.getStatus() == ItemStatus.IN_BET) inBet++;
            else if (i.getStatus() == ItemStatus.ARMED) armed++;
            else if (i.getStatus() == ItemStatus.AVAILABLE) {
                if (i.getType() == ItemType.ARMOR) armor++;
                else sword++;
            }
        }
        return new ItemsSummaryDto(armor, sword, armed, inBet);
    }

    /** Rolls the drop chance of the source (stored in the database). Returns the new item, or empty if nothing dropped. */
    @Transactional
    public Optional<UserItem> rollDrop(AppUser user, DropSource source) {
        int chance = dropRuleRepository.findBySource(source).map(DropRule::getChancePercent).orElse(0);
        if (random.nextInt(100) >= chance) {
            return Optional.empty();
        }
        ItemType type = random.nextBoolean() ? ItemType.ARMOR : ItemType.SWORD;
        return Optional.of(grant(user, type, source.getLabel()));
    }

    @Transactional
    public UserItem grant(AppUser user, ItemType type, String sourceLabel) {
        UserItem item = new UserItem();
        item.setUser(user);
        item.setType(type);
        item.setSource(sourceLabel);
        return itemRepository.save(item);
    }

    /** The user presses "Activate Sword": one Sword becomes ready for the next completed habit. */
    @Transactional
    public void armSword(AppUser user) {
        if (itemRepository.findFirstByUserAndTypeAndStatusOrderByIdAsc(user, ItemType.SWORD, ItemStatus.ARMED).isPresent()) {
            throw new IllegalStateException("Your Sword is already ready. Complete a habit to use it.");
        }
        UserItem sword = itemRepository.findFirstByUserAndTypeAndStatusOrderByIdAsc(user, ItemType.SWORD, ItemStatus.AVAILABLE)
                .orElseThrow(() -> new IllegalStateException("You have no Sword to activate"));
        sword.setStatus(ItemStatus.ARMED);
        itemRepository.save(sword);
    }

    /** Called when a habit is completed. Returns true if a ready Sword was spent (the XP is doubled). */
    @Transactional
    public boolean consumeArmedSword(AppUser user) {
        Optional<UserItem> armed = itemRepository.findFirstByUserAndTypeAndStatusOrderByIdAsc(
                user, ItemType.SWORD, ItemStatus.ARMED);
        armed.ifPresent(s -> {
            s.setStatus(ItemStatus.USED);
            itemRepository.save(s);
        });
        return armed.isPresent();
    }

    /** Spends one Armor. */
    @Transactional
    public void consumeArmor(AppUser user) {
        UserItem armor = itemRepository.findFirstByUserAndTypeAndStatusOrderByIdAsc(user, ItemType.ARMOR, ItemStatus.AVAILABLE)
                .orElseThrow(() -> new IllegalStateException("You have no Armor. Break a bottle or win a duel to find one."));
        armor.setStatus(ItemStatus.USED);
        itemRepository.save(armor);
    }
}
