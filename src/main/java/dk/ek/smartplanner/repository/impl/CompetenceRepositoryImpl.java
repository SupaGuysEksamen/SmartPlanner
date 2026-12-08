package dk.ek.smartplanner.repository.impl;

import dk.ek.smartplanner.model.Competence;
import dk.ek.smartplanner.repository.CompetenceRepository;
import org.springframework.jdbc.core.BeanPropertyRowMapper;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public class CompetenceRepositoryImpl implements CompetenceRepository {

    private final JdbcTemplate jdbcTemplate;

    public CompetenceRepositoryImpl (JdbcTemplate jdbcTemplate) {this.jdbcTemplate = jdbcTemplate;}


    public List<Competence> findByEmployeeId(int employeeId) {

        String sql = "SELECT * FROM competence WHERE id IN" + "(SELECT competence_id FROM employee_competence WHERE employee_id = ?)";

        return jdbcTemplate.query(sql, new BeanPropertyRowMapper<>(Competence.class), employeeId);
    }

    public List<Competence> findAll() {

        String sql = "SELECT * FROM competence";

        return jdbcTemplate.query(sql, new BeanPropertyRowMapper<>(Competence.class));
    }

    public void create(Competence competence) {
        String sql = "INSERT INTO competence(id, name) VALUES (?, ?)";

        jdbcTemplate.update(sql, competence.getId(), competence.getName());
    }
}
