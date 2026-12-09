package uk.gov.hmcts.reform.migration.reimpl.migrations.dtspb6221;

import org.json.JSONObject;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import uk.gov.hmcts.reform.migration.reimpl.service.ElasticSearchQueryUtils;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class Dtspb6221ElasticQueriesTest {

    private ElasticSearchQueryUtils elasticSearchQueryUtils;
    private Dtspb6221ElasticQueries elasticQueries;

    @BeforeEach
    void setUp() {
        elasticSearchQueryUtils = mock(ElasticSearchQueryUtils.class);

        elasticQueries = new Dtspb6221ElasticQueries(
            elasticSearchQueryUtils
        );

        when(elasticSearchQueryUtils.addSize(any(JSONObject.class), eq(100)))
            .thenAnswer(invocation -> invocation.getArgument(0));

        when(elasticSearchQueryUtils.addSearchAfter(
            any(JSONObject.class),
            eq(Optional.empty())
        )).thenAnswer(invocation -> invocation.getArgument(0));
    }

    @Test
    void shouldBuildMigrationQuery() {
        JSONObject query =
            elasticQueries.getMigrationQuery(
                100,
                Optional.empty()
            );

        String queryString = query.toString();

        assertThat(queryString)
            .contains("registryLocation.keyword")
            .contains("London")
            .contains("Manchester")
            .contains("Birmingham")
            .contains("Bristol")
            .contains("reference.keyword");
    }

    @Test
    void shouldBuildRollbackQuery() {
        JSONObject query =
            elasticQueries.getRollbackQuery(
                100,
                Optional.empty()
            );

        String queryString = query.toString();

        assertThat(queryString)
            .contains("registryLocation.keyword")
            .contains("ctsc")
            .contains("last_modified")
            .contains("now-1d")
            .contains("reference.keyword");

        // Verify the rollback query contains both filters
        JSONObject boolQuery = query
            .getJSONObject("query")
            .getJSONObject("bool");

        assertThat(boolQuery.getJSONArray("filter").length())
            .isEqualTo(2);

        // Verify the registry location filter
        JSONObject registryLocationFilter = boolQuery
            .getJSONArray("filter")
            .getJSONObject(0)
            .getJSONObject("term");

        assertThat(
            registryLocationFilter.getString(
                "data.registryLocation.keyword"
            )
        ).isEqualTo("ctsc");

        // Verify the last modified date filter
        JSONObject dateRangeFilter = boolQuery
            .getJSONArray("filter")
            .getJSONObject(1)
            .getJSONObject("range")
            .getJSONObject("last_modified");

        assertThat(dateRangeFilter.getString("gte"))
            .isEqualTo("now-1d");
    }
}
