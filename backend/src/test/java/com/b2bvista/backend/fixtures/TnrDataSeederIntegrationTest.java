package com.b2bvista.backend.fixtures;

import static org.assertj.core.api.Assertions.assertThat;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;

import com.b2bvista.backend.AbstractIntegrationTest;

class TnrDataSeederIntegrationTest extends AbstractIntegrationTest {

    @Autowired
    private TnrDataSeeder tnrDataSeeder;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void shouldSeedTnrBaselineDataSuccessfully() {
        // Execute seeder
        tnrDataSeeder.seedTnrBaseline();

        // 1. Verify organizations: 1 Flyway platform org + 2 seeded TNR orgs = 3 total
        Integer totalOrgCount = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM organizations", Integer.class);
        assertThat(totalOrgCount).isEqualTo(3);

        // Verify seeded TNR orgs exist specifically
        Integer tnrOrgCount = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM organizations WHERE slug IN ('acme-wholesale', 'global-retail')", 
                Integer.class
        );
        assertThat(tnrOrgCount).isEqualTo(2);

        // 2. Verify seeded category exists
        Integer testCategoryCount = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM categories WHERE slug = 'test-beverages'", 
                Integer.class
        );
        assertThat(testCategoryCount).isEqualTo(1);

        // 3. Verify seeded product exists
        Integer productCount = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM products", Integer.class);
        assertThat(productCount).isEqualTo(1);
    }
}