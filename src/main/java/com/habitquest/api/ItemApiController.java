package com.habitquest.api;

import com.habitquest.api.dto.ItemDtos.InventoryDto;
import com.habitquest.api.dto.ItemDtos.ItemDto;
import com.habitquest.model.AppUser;
import com.habitquest.service.ItemService;
import com.habitquest.service.PenaltyService;
import com.habitquest.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;

/** Inventory, "Activate Sword" and "Use Armor". */
@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class ItemApiController {

    private final ItemService itemService;
    private final PenaltyService penaltyService;
    private final UserService userService;

    @GetMapping("/items")
    public InventoryDto inventory(Principal principal) {
        AppUser user = userService.getByUsername(principal.getName());
        return new InventoryDto(itemService.inventory(user).stream().map(ItemDto::of).toList(), itemService.summary(user));
    }

    /** The next completed habit gives double XP. */
    @PostMapping("/items/sword/activate")
    public InventoryDto activateSword(Principal principal) {
        AppUser user = userService.getByUsername(principal.getName());
        itemService.armSword(user);
        return inventory(principal);
    }

    /** Armor protects one missed habit: the XP comes back and the day counts for the streak. */
    @PostMapping("/habits/missed/{id}/armor")
    public InventoryDto useArmor(@PathVariable Long id, Principal principal) {
        AppUser user = userService.getByUsername(principal.getName());
        penaltyService.useArmor(user, id);
        return inventory(principal);
    }
}
