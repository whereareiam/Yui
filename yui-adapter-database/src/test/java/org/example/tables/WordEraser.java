package org.example.tables;

import lombok.RequiredArgsConstructor;
import org.example.tables.repository.WordRepository;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.function.Consumer;

/**
 * A plugin's transactional bean, found by its class although it has an interface.
 */
@Component
@RequiredArgsConstructor
public class WordEraser implements Consumer<String> {
	private final WordRepository words;

	@Override
	@Transactional
	public void accept(String word) {
		words.deleteByWord(word);
	}
}
