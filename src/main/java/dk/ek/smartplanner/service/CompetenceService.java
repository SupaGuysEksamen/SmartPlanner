package dk.ek.smartplanner.service;

import dk.ek.smartplanner.model.Competence;
import dk.ek.smartplanner.repository.CompetenceRepository;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class CompetenceService {

    private final CompetenceRepository competenceRepository;

    public CompetenceService(CompetenceRepository competenceRepository) {
        this.competenceRepository = competenceRepository;
    }

    public List<Competence> getAllCompetences() {
        return competenceRepository.findAll();
    }

    public void createCompetence(Competence competence) {
        String name = competence.getName();

        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("CUSTOM EXCEPTION");
        }
        if (nameExists(name)) {
            throw new IllegalArgumentException("CUSTOM EXCEPTION");
        }

        competenceRepository.create(competence);
    }

    private boolean nameExists(String name) {
        for (Competence existing : competenceRepository.findAll()) {
            if (existing.getName().equalsIgnoreCase(name)) {
                return true;
            }
        }
        return false;
    }
}