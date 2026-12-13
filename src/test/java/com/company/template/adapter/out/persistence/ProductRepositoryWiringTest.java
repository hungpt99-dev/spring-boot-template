package com.company.template.adapter.out.persistence;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

import com.company.template.app.port.out.ProductRepository;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;

/**
 * Pins repository-adapter selection, so a broken {@code app.modules.persistence.enabled}
 * switch (two adapters active, or none) fails here instead of a full-context boot.
 * Imports only the two adapters (their {@code @ConditionalOnProperty} still applies), so
 * no datasource or Boot auto-configuration is involved.
 */
class ProductRepositoryWiringTest {

	private final ApplicationContextRunner runner = new ApplicationContextRunner()
		.withUserConfiguration(PersistenceAdapters.class);

	@Test
	void inMemoryAdapterIsTheSingleRepositoryBeanByDefault() {
		runner.run(context -> {
			assertThat(context).hasSingleBean(ProductRepository.class);
			assertThat(context).getBean(ProductRepository.class).isInstanceOf(InMemoryProductRepository.class);
			assertThat(context).doesNotHaveBean(ProductPersistenceAdapter.class);
		});
	}

	@Test
	void inMemoryAdapterStaysActiveWhenPersistenceIsExplicitlyDisabled() {
		runner.withPropertyValues("app.modules.persistence.enabled=false").run(context -> {
			assertThat(context).hasSingleBean(ProductRepository.class);
			assertThat(context).getBean(ProductRepository.class).isInstanceOf(InMemoryProductRepository.class);
			assertThat(context).doesNotHaveBean(ProductPersistenceAdapter.class);
		});
	}

	/**
	 * Control case: proves the property really drives selection, so the two tests above
	 * are not vacuous. The JPA adapter's Spring Data dependency is stubbed (only the
	 * adapter's own condition is under test; its behaviour is covered elsewhere).
	 */
	@Test
	void jpaAdapterReplacesTheInMemoryOneWhenPersistenceIsEnabled() {
		runner.withPropertyValues("app.modules.persistence.enabled=true")
			.withUserConfiguration(JpaStub.class)
			.run(context -> {
				assertThat(context).doesNotHaveBean(InMemoryProductRepository.class);
				assertThat(context).hasSingleBean(ProductRepository.class);
				assertThat(context).getBean(ProductRepository.class).isInstanceOf(ProductPersistenceAdapter.class);
			});
	}

	@Configuration
	@Import({ InMemoryProductRepository.class, ProductPersistenceAdapter.class })
	static class PersistenceAdapters {

	}

	@Configuration
	@Import({ InMemoryProductRepository.class, ProductPersistenceAdapter.class })
	static class JpaStub {

		@Bean
		SpringDataProductRepository springDataProductRepository() {
			return mock(SpringDataProductRepository.class);
		}

	}

}
