package com.company.template.adapter.out.persistence;

import static org.assertj.core.api.Assertions.assertThat;

import com.company.template.domain.model.Product;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * Covers the default (zero-infra) persistence adapter: save/find round-trip, unknown ids,
 * and ordering + pagination (skip/limit) across pages.
 */
class InMemoryProductRepositoryTest {

	private final InMemoryProductRepository repository = new InMemoryProductRepository();

	@Test
	void saveFindAndPagedList() {
		repository.save(new Product("b", "Banana", null, 200, Instant.EPOCH));
		repository.save(new Product("a", "Apple", null, 100, Instant.EPOCH));
		repository.save(new Product("c", "Cherry", null, 300, Instant.EPOCH));

		assertThat(repository.findById("a")).isPresent();
		assertThat(repository.findById("missing")).isEmpty();
		assertThat(repository.findAll(0, 2)).extracting(Product::name).containsExactly("Apple", "Banana");
		assertThat(repository.findAll(1, 2)).extracting(Product::name).containsExactly("Cherry");
		assertThat(repository.findAll(5, 2)).isEmpty();
	}

	@Test
	void saveReturnsTheProductAndFindByIdRoundTripsIt() {
		Product product = new Product("p1", "Kettle", "steel", 1999, Instant.EPOCH);

		assertThat(repository.save(product)).isEqualTo(product);
		assertThat(repository.findById("p1")).contains(product);
	}

	@Test
	void findByIdOfUnknownIdIsEmpty() {
		assertThat(repository.findById("does-not-exist")).isEmpty();
	}

	/**
	 * Five items seeded out of order: a page size of 2 cannot hold them all, so an
	 * adapter that ignored {@code skip}/{@code limit} would return 5 names here.
	 */
	@Test
	void findAllPagesSortedByNameAcrossMoreThanOnePage() {
		repository.save(new Product("d", "Durian", null, 400, Instant.EPOCH));
		repository.save(new Product("b", "Banana", null, 200, Instant.EPOCH));
		repository.save(new Product("e", "Elderberry", null, 500, Instant.EPOCH));
		repository.save(new Product("a", "Apple", null, 100, Instant.EPOCH));
		repository.save(new Product("c", "Cherry", null, 300, Instant.EPOCH));

		assertThat(namesOnPage(0, 2)).containsExactly("Apple", "Banana");
		assertThat(namesOnPage(1, 2)).containsExactly("Cherry", "Durian");
		assertThat(namesOnPage(2, 2)).containsExactly("Elderberry");
		assertThat(repository.findAll(3, 2)).isEmpty();
	}

	private List<String> namesOnPage(int page, int size) {
		return repository.findAll(page, size).stream().map(Product::name).toList();
	}

}
