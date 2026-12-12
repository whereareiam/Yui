package me.whereareiam.yui.posts.repository;

import me.whereareiam.yui.posts.entity.PostMessageEntity;
import org.springframework.data.repository.Repository;

import java.util.List;
import java.util.Optional;

/**
 * The rows of {@code posts_messages}: the message each kept post stands in, found by the post or by the message.
 */
public interface PostMessageRepository extends Repository<PostMessageEntity, String> {
	Optional<PostMessageEntity> findById(String postId);

	Optional<PostMessageEntity> findByMessageId(long messageId);

	List<PostMessageEntity> findAll();

	PostMessageEntity save(PostMessageEntity message);

	void deleteById(String postId);
}
