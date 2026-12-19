package com.habitquest.api.dto;

import com.habitquest.model.UserItem;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/** JSON shapes for items, inventory and missed habits. */
public final class ItemDtos {

    private ItemDtos() {}

    public record ItemDto(Long id, String type, String label, String status, String source, LocalDateTime createdAt) {
        public static ItemDto of(UserItem i) {
            return new ItemDto(i.getId(), i.getType().name(), i.getType().getLabel(), i.getStatus().name(),
                    i.getSource(), i.getCreatedAt());
        }
    }

    /** Counts shown on the dashboard: Armor and Swords that can be used, a Sword that is ready, items locked in duels. */
    public record ItemsSummaryDto(int armor, int sword, int swordArmed, int inBet) {}

    public record InventoryDto(List<ItemDto> items, ItemsSummaryDto summary) {}

    /** A random item that dropped (from a broken bottle or a duel win). */
    public record ItemDropDto(String type, String label) {
        public static ItemDropDto of(UserItem i) {
            return new ItemDropDto(i.getType().name(), i.getType().getLabel());
        }
    }

    /** A missed habit that Armor can still protect. */
    public record MissedDto(Long id, Long habitId, String habitName, String icon, LocalDate date, int penalty) {}
}
