package dk.ek.smartplanner.service;

import dk.ek.smartplanner.exception.AlreadyExistsException;
import dk.ek.smartplanner.exception.InvalidInputException;
import dk.ek.smartplanner.model.Competence;
import dk.ek.smartplanner.repository.CompetenceRepository;
import org.springframework.stereotype.Service;

import java.util.List;

// Serviceklasse for kompetencer: holder forretningslogikken her,før noget gemmes i databasen
@Service
public class CompetenceService {

    // Giver serviceklassens adgang til databasen via repository.

    private final CompetenceRepository competenceRepository;

        public CompetenceService(CompetenceRepository competenceRepository){
            this.competenceRepository = competenceRepository;
        }

    // viser alle eksisterende kompetencer
    public List<Competence> getAllCompetence(){
            return competenceRepository.findAll();
    }


    /* ikke implementeret metode indtil videre - pga tid - kan implementeres senere og er med i overvejelserne

    // metode til at oprette en ny kompetence hvis navn er gydligt og ikke taget
    public void createCompetence(Competence competence){
            String name = competence.getName();


        // kaster en fejlbesked hvis man ikke udfylder navnet (enten intet eller af mellemrum)
        if (name == null || name.isBlank()){
            throw new InvalidInputException("Name cannot be empty");
        }

        // kaster en fejlbesked hvis man opretter en allerede eksisterende kompetence
        if (nameExists(name)){
            throw new AlreadyExistsException("Competence " + name + " already exists");
        }


        // Hvis begge tjek af navnet er gyldigt, oprettes kompetencen
        competenceRepository.create(competence);
    }
*/
    // privat hjælpemetoder

    /* hjælpe metode til createCompetence:
    // går alle kompetencer igennem og tjekker, om navnet findes

    private boolean nameExists(String name) {
        for (Competence existing : competenceRepository.findAll()) {

            // fjerner betydning af store og små bogstaver så "Java" er det samme som "java" el.
            if (existing.getName().equalsIgnoreCase(name)) {
                return true;
            }
        }
        return false;
    }*/
}