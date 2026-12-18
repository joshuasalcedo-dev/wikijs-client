package io.joshuasalcedo.spring.wikijs.test;

import io.joshuasalcedo.wikijs.api.PagesApi;
import io.joshuasalcedo.wikijs.api.WikiJsApi;
import io.joshuasalcedo.wikijs.client.WikiJsClient;
import io.joshuasalcedo.wikijs.client.WikiJsConflictException;
import io.joshuasalcedo.wikijs.client.WikiJsForbiddenException;
import io.joshuasalcedo.wikijs.client.WikiJsNotFoundException;
import io.joshuasalcedo.wikijs.test.TestWiki;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@Import(WikiJsTestConfiguration.class)
class WikiJsTestConfigurationIT {

    @Configuration(proxyBeanMethods = false)
    @EnableAutoConfiguration
    static class Application {
    }

    @Autowired
    private WikiJsApi api;

    @Autowired
    private TestWiki wiki;

    @Test
    void createsReadsAndDeletesAPage() {
        UUID site = api.sites().getSitesBySiteIdorHostname("current", null, null).join().id();
        var request = PagesApi.PostPagesRequest.builder()
                .path("test").title("Test").editor("markdown").content("Hello").locale("en").build();

        UUID page = api.pages().postPages(site, request, null).join().page().id();
        try {
            assertThat(api.pages().getPagesByPageIdOrHash(site, page.toString(), null, null).join().title())
                    .isEqualTo("Test");
            assertThatThrownBy(() -> api.pages().postPages(site, request, null).join())
                    .hasCauseInstanceOf(WikiJsConflictException.class);
        } finally {
            api.pages().deletePagesByPageId(site, page, null).join();
        }
        assertThatThrownBy(() -> api.pages().getPagesByPageIdOrHash(site, page.toString(), null, null).join())
                .hasCauseInstanceOf(WikiJsNotFoundException.class);
    }

    @Test
    void hasATokenForTheAdministrationArea() throws Exception {
        assertThatThrownBy(() -> api.system().getSystemInfo(null).join())
                .hasCauseInstanceOf(WikiJsForbiddenException.class);
        try (WikiJsClient administrator = WikiJsClient.create(wiki.asAdministrator())) {
            assertThat(new WikiJsApi(administrator).system().getSystemInfo(null).join()).isNotNull();
        }
    }
}
