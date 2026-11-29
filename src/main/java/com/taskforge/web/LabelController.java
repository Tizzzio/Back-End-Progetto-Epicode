package com.taskforge.web;

import com.taskforge.domain.Label;
import com.taskforge.repository.LabelRepository;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.HttpStatus;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;

@RestController
@RequestMapping("/api/labels")
@RequiredArgsConstructor
@Transactional
public class LabelController {
    private final LabelRepository labels;

    public record LabelRequest(@NotBlank @Size(max = 40) String name,
                               @Pattern(regexp = "^#[0-9a-fA-F]{6}$") String color) {}

    @GetMapping
    public List<Map<String, Object>> list() {
        return labels.findAll().stream().map(this::view).toList();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('ADMIN','MANAGER')")
    public Map<String, Object> create(@Valid @RequestBody LabelRequest request) {
        if (labels.findByNameIgnoreCase(request.name()).isPresent()) {
            throw new IllegalArgumentException("A label with this name already exists");
        }
        Label label = new Label();
        label.setName(request.name());
        label.setColor(request.color());
        return view(labels.save(label));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public void delete(@PathVariable Long id) {
        labels.delete(labels.findById(id).orElseThrow(() -> new NoSuchElementException("Label not found")));
    }

    private Map<String, Object> view(Label label) {
        return Map.of("id", label.getId(), "name", label.getName(),
                "color", label.getColor() == null ? "" : label.getColor());
    }
}
