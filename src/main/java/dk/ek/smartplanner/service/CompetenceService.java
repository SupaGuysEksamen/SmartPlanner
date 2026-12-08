package dk.ek.smartplanner.service;

import dk.ek.smartplanner.exception.AlreadyExistsException;
import dk.ek.smartplanner.exception.InvalidInputException;
import dk.ek.smartplanner.model.Competence;
import dk.ek.smartplanner.repository.CompetenceRepository;
import org.springframework.stereotype.Service;

import java.util.List;

// Service for kompetencer: har reglerne, før noget gemmes i databasen
@Service
public class CompetenceService {

    // Repositoryet er serviceklassens adgang til databasen

    private final CompetenceRepository competenceRepository;

        public CompetenceService(CompetenceRepository competenceRepository){
            this.competenceRepository = competenceRepository;
        }

    // viser alle oprettede kompetencer
    public List<Competence> getAllCompetence(){
            return competenceRepository.findAll();
    }
    // metode til at oprette en ny kompetence.
    public void createCompetence(Competence competence){
            String name = competence.getName();


        // Smider en fejlbesked hvis man ikke udfylder navnet
        if (name == null || name.isBlank()){
            throw new InvalidInputException("Name cannot be empty");
        }

        // Smider en fejlbesked hvis man opretter et allerede eksisterende kompetence
        if (nameExists(name)){
            throw new AlreadyExistsException("Competence " + name + " already exists");
        }


        // Hvis begge tjek er gyldige, oprettes kompetencen
        competenceRepository.create(competence);
    }

    // privat hjælpemetoder


    /// Tjekker om kompetencenavnet allerede eksistere
    // Går alle kompetencer igennem og tjekker, om navnet findes

    private boolean nameExists(String name) {
        for (Competence existing : competenceRepository.findAll()) {

            // udligner brugen af store og små bogstaver så "Java" er det samme som "java" el.
            if (existing.getName().equalsIgnoreCase(name)) {
                return true;
            }
        }
        return false;
    }
}