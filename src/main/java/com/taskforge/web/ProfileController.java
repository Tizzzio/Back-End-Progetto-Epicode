package com.taskforge.web;

import com.taskforge.domain.User;
import com.taskforge.repository.UserRepository;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import java.util.Map;

@RestController
@RequestMapping("/api/profile")
@RequiredArgsConstructor
public class ProfileController {
    private final UserRepository users;

    public record ImageRequest(
            @NotBlank @Size(max = 2048) @Pattern(regexp = "(?i)^https?://.+") String url) {}

    @GetMapping
    public Map<String, Object> me(Authentication auth) {
        return view(users.findByEmailIgnoreCase(auth.getName()).orElseThrow());
    }

    @PatchMapping("/image")
    public Map<String, Object> image(@Valid @RequestBody ImageRequest request, Authentication auth) {
        User user = users.findByEmailIgnoreCase(auth.getName()).orElseThrow();
        user.setProfileImageUrl(request.url());
        return view(users.save(user));
    }

    private Map<String, Object> view(User user) {
        return Map.of(
                "id", user.getId(),
                "email", user.getEmail(),
                "firstName", user.getFirstName(),
                "lastName", user.getLastName(),
                "profileImageUrl", user.getProfileImageUrl() == null ? "" : user.getProfileImageUrl(),
                "registeredAt", user.getRegisteredAt(),
                "role", user.getRole());
    }
}
