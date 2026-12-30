package ai.workflowmanagement.service;

import ai.workflowmanagement.domain.IssueStatus;
import ai.workflowmanagement.domain.StatusCategory;
import ai.workflowmanagement.repository.IssueStatusRepository;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.NoSuchElementException;
import java.util.UUID;

@Service
public class StatusLibraryService {

    private final IssueStatusRepository issueStatusRepository;

    public StatusLibraryService(IssueStatusRepository issueStatusRepository) {
        this.issueStatusRepository = issueStatusRepository;
    }

    public List<IssueStatus> list() {
        return issueStatusRepository.findAll();
    }

    public IssueStatus get(UUID id) {
        return issueStatusRepository.findById(id)
                .orElseThrow(() -> new NoSuchElementException("status not found: " + id));
    }

    public IssueStatus create(String key, String name, StatusCategory category, boolean parksAgent) {
        IssueStatus status = new IssueStatus();
        status.setKey(key);
        status.setName(name);
        status.setCategory(category);
        status.setParksAgent(parksAgent);
        status.setSystem(false);
        return issueStatusRepository.save(status);
    }
}
