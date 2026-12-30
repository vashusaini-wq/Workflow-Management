package ai.workflowmanagement.web;

import ai.workflowmanagement.dto.StatusDtos;
import ai.workflowmanagement.service.StatusLibraryService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/statuses")
public class StatusController {

    private final StatusLibraryService statusLibraryService;

    public StatusController(StatusLibraryService statusLibraryService) {
        this.statusLibraryService = statusLibraryService;
    }

    @GetMapping
    public List<StatusDtos.Response> list() {
        return statusLibraryService.list().stream().map(StatusDtos.Response::from).toList();
    }

    @GetMapping("/{id}")
    public StatusDtos.Response get(@PathVariable UUID id) {
        return StatusDtos.Response.from(statusLibraryService.get(id));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public StatusDtos.Response create(@Valid @RequestBody StatusDtos.CreateRequest request) {
        return StatusDtos.Response.from(
                statusLibraryService.create(request.key(), request.name(), request.category(), request.parksAgent()));
    }
}
