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

    ///vise alle oprettede kompetencer
    public List<Competence> getAllCompetences() {
        return competenceRepository.findAll();
    }
    ///opret en ny kompetence - kan ikke være et allerede eksisterende eller være blankt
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

    // privat(e) hjælpemetoder

    ///Tjekker om kompetencenavnet allerede eksistere
    private boolean nameExists(String name) {
        for (Competence existing : competenceRepository.findAll()) {
            if (existing.getName().equalsIgnoreCase(name)) {
                return true;
            }
        }
        return false;
    }
}