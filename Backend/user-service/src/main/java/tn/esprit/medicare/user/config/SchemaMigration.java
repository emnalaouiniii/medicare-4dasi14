package tn.esprit.medicare.user.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

/**
 * Migration au démarrage : avant Keycloak, la table users avait une colonne "password" (BCrypt, NOT NULL).
 * Les mots de passe sont maintenant dans Keycloak : on supprime cette colonne si elle existe encore,
 * sinon MySQL refuserait les nouvelles inscriptions.
 */
@Component
public class SchemaMigration implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(SchemaMigration.class);
    private final JdbcTemplate jdbc;

    public SchemaMigration(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public void run(ApplicationArguments args) {
        Integer n = jdbc.queryForObject(
                "SELECT COUNT(*) FROM information_schema.COLUMNS "
                        + "WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'users' AND COLUMN_NAME = 'password'",
                Integer.class);
        if (n != null && n > 0) {
            jdbc.execute("ALTER TABLE users DROP COLUMN password");
            log.info("Ancienne colonne users.password supprimée (mots de passe gérés par Keycloak)");
        }
    }
}
