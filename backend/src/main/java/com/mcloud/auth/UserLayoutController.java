package com.mcloud.auth;

import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/users/me/layouts")
public class UserLayoutController {

    private final UserPanelLayoutRepository repository;

    public UserLayoutController(UserPanelLayoutRepository repository) {
        this.repository = repository;
    }

    @GetMapping("/{screenKey}")
    public Map<String, Object> getLayout(@PathVariable String screenKey) {
        var user = SecurityUtils.currentUser();
        return repository.findByUserIdAndScreenKey(user.userId(), screenKey)
                .map(UserPanelLayout::getLayoutJson)
                .orElse(Map.of());
    }

    @PutMapping("/{screenKey}")
    @Transactional
    public Map<String, Object> saveLayout(@PathVariable String screenKey, @RequestBody Map<String, Object> layout) {
        var user = SecurityUtils.currentUser();
        UserPanelLayout entity = repository.findByUserIdAndScreenKey(user.userId(), screenKey)
                .orElseGet(() -> {
                    UserPanelLayout l = new UserPanelLayout();
                    l.setUserId(user.userId());
                    l.setScreenKey(screenKey);
                    return l;
                });
        entity.setLayoutJson(layout);
        entity.setUpdatedAt(Instant.now());
        repository.save(entity);
        return entity.getLayoutJson();
    }

    @DeleteMapping("/{screenKey}")
    @Transactional
    public Map<String, String> resetLayout(@PathVariable String screenKey) {
        var user = SecurityUtils.currentUser();
        repository.deleteByUserIdAndScreenKey(user.userId(), screenKey);
        return Map.of("status", "reset");
    }
}
