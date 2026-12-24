package me.whereareiam.yui.identica.login;

import lombok.RequiredArgsConstructor;
import me.whereareiam.yui.identica.entity.LoginQuestionEntity;
import me.whereareiam.yui.identica.protocol.model.LoginQuestion;
import me.whereareiam.yui.identica.repository.LoginQuestionRepository;
import org.jetbrains.annotations.NotNull;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * The logins that wait for an answer, kept over a restart. A question can end while its direct message is still being
 * sent, or while its answer is on its way, so each change is one step here.
 */
@Component
@RequiredArgsConstructor
class WaitingQuestions {
	private final @NotNull LoginQuestionRepository repository;
	private final @NotNull Set<String> answering = new HashSet<>();

	/**
	 * @param network  the network
	 * @param instance the instance that asked
	 * @param question what it asked
	 * @return the question to send, or empty when Yui has it already
	 */
	synchronized @NotNull Optional<LoginQuestionEntity> add(
			@NotNull String network,
			@NotNull String instance,
			@NotNull LoginQuestion question
	) {
		if (repository.findByNetworkAndQuestion(network, question.getQuestion()).isPresent()) return Optional.empty();

		return Optional.of(repository.save(new LoginQuestionEntity(network, instance, question)));
	}

	/**
	 * Keeps which direct message asks.
	 *
	 * @return whether the question still waits
	 */
	synchronized boolean sent(@NotNull String id, long message) {
		LoginQuestionEntity question = repository.findById(id).orElse(null);
		if (question == null) return false;

		question.setMessageId(message);
		repository.save(question);

		return true;
	}

	/**
	 * Takes a question to answer it, which only one press of its buttons can.
	 *
	 * @param id     the question's id
	 * @param member who presses
	 * @return the question, or empty when it no longer waits for them
	 */
	synchronized @NotNull Optional<LoginQuestionEntity> answer(@NotNull String id, long member) {
		return repository.findById(id).filter(question -> question.getUserId() == member && answering.add(id));
	}

	/**
	 * Gives a question back whose answer reached nobody.
	 */
	synchronized void release(@NotNull String id) {
		answering.remove(id);
	}

	synchronized boolean isAnswering(@NotNull String id) {
		return answering.contains(id);
	}

	/**
	 * Ends a question.
	 */
	synchronized void remove(@NotNull String id) {
		repository.deleteById(id);
		answering.remove(id);
	}

	/**
	 * Ends the question a network closed.
	 *
	 * @return the question, or empty when Yui has none
	 */
	synchronized @NotNull Optional<LoginQuestionEntity> close(@NotNull String network, @NotNull String question) {
		Optional<LoginQuestionEntity> closed = repository.findByNetworkAndQuestion(network, question);
		closed.map(LoginQuestionEntity::getId).ifPresent(this::remove);

		return closed;
	}

	/**
	 * Ends the questions that expired without their network saying so.
	 *
	 * @param time a time
	 * @return those that expired before it
	 */
	synchronized @NotNull List<LoginQuestionEntity> expire(@NotNull Instant time) {
		List<LoginQuestionEntity> expired = repository.findByExpiresAtBefore(time);
		expired.stream().map(LoginQuestionEntity::getId).forEach(this::remove);

		return expired;
	}
}
