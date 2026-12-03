package com.b2bvista.backend;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class BackendApplicationTests {

	@Test
	void applicationClassIsLoadable() {
		assertThat(BackendApplication.class).isNotNull();
	}

}
